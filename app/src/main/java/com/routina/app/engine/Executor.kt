package com.routina.app.engine

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.routina.app.core.ActionType
import com.routina.app.core.Routine
import com.routina.app.core.Schedule
import com.routina.app.core.Step
import kotlinx.coroutines.delay

class StepFailed(message: String) : Exception(message)

class Executor(private val context: Context) {
    private val store = "com.android.vending"
    /** The app the previous step opened; TAP_TEXT is limited to it. */
    private var openedPackage: String? = null

    suspend fun run(routine: Routine, progress: (String) -> Unit) {
        openedPackage = null
        routine.steps.forEachIndexed { index, step ->
            progress("${routine.name}: الخطوة ${index + 1} من ${routine.steps.size}")
            if (step.type.needsScreen) awaitUnlock(routine)
            execute(step)
            delay(900)
        }
    }

    private fun isReady(): Boolean {
        val power = context.getSystemService(PowerManager::class.java)
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        return power.isInteractive && !keyguard.isKeyguardLocked
    }

    /** A PIN, pattern or password can only be entered by the user, so then we wait. */
    private suspend fun awaitUnlock(routine: Routine) {
        if (isReady()) return
        wakeScreen()
        delay(1200)
        if (isReady()) return // No screen lock set.
        dismissSwipeLock()
        if (isReady()) return
        Notifications.alert(context, routine.name, "افتح قفل الجهاز ليكمل الروتين")
        repeat(30 * 60) {
            delay(1000)
            if (isReady()) {
                delay(800)
                return
            }
        }
        throw StepFailed("بقي الجهاز مقفلاً أكثر من 30 دقيقة")
    }

    private suspend fun dismissSwipeLock() {
        if (context.getSystemService(KeyguardManager::class.java).isKeyguardSecure) return
        // Starting it from the background needs the same grants as any other launch.
        if (AutomationService.instance == null && !Settings.canDrawOverlays(context)) return
        launch(Intent(context, UnlockActivity::class.java))
        repeat(10) {
            if (isReady()) return
            delay(300)
        }
    }

    /** Deprecated flags, but still the way to turn the screen on from a service. */
    @Suppress("DEPRECATION")
    private fun wakeScreen() {
        context.getSystemService(PowerManager::class.java).newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "routina:wake"
        ).acquire(15_000L)
    }

    private suspend fun execute(step: Step) {
        when (step.type) {
            ActionType.OPEN_APP -> {
                val intent = context.packageManager.getLaunchIntentForPackage(step.value)
                    ?: throw StepFailed("التطبيق غير مثبّت: ${step.label}")
                launch(intent)
                openedPackage = step.value
            }
            ActionType.INSTALL_APP -> install(step)
            ActionType.STORE_SEARCH -> {
                val uri = Uri.parse("market://search?q=${Uri.encode(step.value)}&c=apps")
                launch(Intent(Intent.ACTION_VIEW, uri).setPackage(store))
                openedPackage = store
            }
            ActionType.OPEN_URL -> {
                val url = if ("://" in step.value) step.value else "https://${step.value}"
                launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                openedPackage = null
            }
            ActionType.TAP_TEXT -> {
                if (!tapWithin(listOf(step.value), openedPackage, 20)) {
                    throw StepFailed("لم أجد الزر «${step.value}»")
                }
            }
            ActionType.GO_HOME -> {
                service().performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                openedPackage = null
            }
            ActionType.WAIT -> delay((step.value.toLongOrNull() ?: 5L).coerceIn(1, 3600) * 1000)
            ActionType.MEDIA_VOLUME -> {
                val audio = context.getSystemService(AudioManager::class.java)
                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val percent = (step.value.toIntOrNull() ?: 50).coerceIn(0, 100)
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(max * percent / 100f), 0)
            }
            ActionType.BRIGHTNESS -> {
                if (!Settings.System.canWrite(context)) throw StepFailed("فعّل صلاحية تعديل إعدادات النظام")
                val percent = (step.value.toIntOrNull() ?: 50).coerceIn(1, 100)
                val resolver = context.contentResolver
                Settings.System.putInt(
                    resolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                // The raw scale is 0..255 on most devices; some vendors differ.
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, percent * 255 / 100)
            }
            ActionType.DND -> {
                val manager = context.getSystemService(NotificationManager::class.java)
                if (!manager.isNotificationPolicyAccessGranted) throw StepFailed("فعّل صلاحية عدم الإزعاج")
                manager.setInterruptionFilter(
                    if (step.value == "on") NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL
                )
            }
            ActionType.FLASHLIGHT -> {
                val camera = context.getSystemService(CameraManager::class.java)
                val id = camera.cameraIdList.firstOrNull {
                    camera.getCameraCharacteristics(it)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                } ?: throw StepFailed("لا يوجد فلاش")
                camera.setTorchMode(id, step.value == "on")
            }
            ActionType.NOTIFY -> Notifications.alert(context, "تذكير", step.value)
        }
    }

    private suspend fun install(step: Step) {
        val pkg = Schedule.parsePackage(step.value) ?: throw StepFailed("رابط المتجر غير صالح")
        if (isInstalled(pkg)) {
            Notifications.alert(context, "روتينا", "${step.label.ifBlank { pkg }} مثبّت مسبقاً")
            return
        }
        service() // Fail early with a clear message if the tap cannot happen.
        launch(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).setPackage(store))
        openedPackage = store
        delay(2500)
        // Paid apps show a price instead of these labels, so nothing is ever bought.
        if (!tapWithin(listOf("Install", "تثبيت"), store, 30)) {
            throw StepFailed("لم أجد زر التثبيت (قد تكون اللعبة مدفوعة أو غير متوافقة)")
        }
    }

    /** Only apps with a launcher icon are visible to us, which covers games. */
    private fun isInstalled(pkg: String) =
        context.packageManager.getLaunchIntentForPackage(pkg) != null

    private fun service() = AutomationService.instance
        ?: throw StepFailed("فعّل خدمة روتينا من إعدادات إمكانية الوصول")

    private suspend fun tapWithin(labels: List<String>, pkg: String?, seconds: Int): Boolean {
        val service = service()
        repeat(seconds * 2) {
            if (isReady() && service.tap(labels, pkg)) return true
            delay(500)
        }
        return false
    }

    private fun launch(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Android 10+ blocks background launches unless one of these is granted.
        val from: Context? = AutomationService.instance
            ?: context.takeIf { Settings.canDrawOverlays(it) }
        if (from == null) {
            Notifications.alert(context, "روتينا", "اضغط هنا للمتابعة", intent)
            throw StepFailed("فعّل صلاحية الظهور فوق التطبيقات ليفتح تلقائياً")
        }
        try {
            from.startActivity(intent)
        } catch (e: android.content.ActivityNotFoundException) {
            throw StepFailed("لا يوجد تطبيق يستطيع فتح هذا")
        }
    }
}
