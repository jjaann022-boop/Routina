package com.routina.app.engine

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import com.routina.app.core.ActionType
import com.routina.app.core.Routine
import com.routina.app.core.Schedule
import com.routina.app.core.Step
import com.routina.app.core.tr
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

class StepFailed(message: String) : Exception(message)

class Executor(private val context: Context) {
    private val store = "com.android.vending"
    /** The app the previous step opened; TAP_TEXT is limited to it. */
    private var openedPackage: String? = null

    suspend fun run(routine: Routine, progress: (String) -> Unit) {
        openedPackage = null
        routine.steps.forEachIndexed { index, step ->
            progress("${routine.name}: ${index + 1}/${routine.steps.size}")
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
        Notifications.alert(context, routine.name, tr("Unlock your phone to continue", "افتح قفل الجهاز ليكمل الروتين"))
        repeat(30 * 60) {
            delay(1000)
            if (isReady()) {
                delay(800)
                return
            }
        }
        throw StepFailed(tr("The phone stayed locked for over 30 minutes", "بقي الجهاز مقفلاً أكثر من 30 دقيقة"))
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
                    ?: throw StepFailed(tr("App not installed: ", "التطبيق غير مثبّت: ") + step.label)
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
                    throw StepFailed(tr("Button not found: ", "لم أجد الزر: ") + step.value)
                }
            }
            ActionType.GO_HOME -> {
                service().performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                openedPackage = null
            }
            ActionType.WAIT -> delay((step.value.toLongOrNull() ?: 5L).coerceIn(1, 3600) * 1000)
            ActionType.MEDIA_VOLUME -> setVolume(AudioManager.STREAM_MUSIC, step.value)
            ActionType.BRIGHTNESS -> {
                requireWriteSettings()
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
                if (!manager.isNotificationPolicyAccessGranted) throw StepFailed(dndMessage())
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
                } ?: throw StepFailed(tr("No flashlight", "لا يوجد فلاش"))
                camera.setTorchMode(id, step.value == "on")
            }
            ActionType.NOTIFY -> Notifications.alert(context, tr("Reminder", "تذكير"), step.value)

            ActionType.OPEN_SETTINGS -> {
                launch(Intent(settingsAction(step.value)))
                openedPackage = null
            }
            ActionType.NAVIGATE -> {
                launch(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(step.value)}")))
                openedPackage = null
            }
            ActionType.WAIT_TEXT -> {
                val service = service()
                if (!poll(60) { service.hasText(step.value, openedPackage) }) {
                    throw StepFailed(tr("Text did not appear: ", "لم يظهر النص: ") + step.value)
                }
            }
            ActionType.TYPE_TEXT -> {
                val service = service()
                if (!poll(15) { service.type(step.value, openedPackage) }) {
                    throw StepFailed(tr("No text field found", "لم أجد حقل كتابة"))
                }
            }
            ActionType.SWIPE -> if (!service().swipe(step.value)) {
                throw StepFailed(tr("Swipe failed", "تعذّر السحب"))
            }
            ActionType.GO_BACK -> global(AccessibilityService.GLOBAL_ACTION_BACK)
            ActionType.RECENTS -> global(AccessibilityService.GLOBAL_ACTION_RECENTS)
            ActionType.NOTIFICATION_PANEL -> global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            ActionType.QUICK_SETTINGS -> global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            ActionType.POWER_MENU -> global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            ActionType.SCREENSHOT -> {
                if (Build.VERSION.SDK_INT < 28) throw StepFailed(needsAndroid9())
                global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            }
            ActionType.LOCK_SCREEN -> {
                if (Build.VERSION.SDK_INT < 28) throw StepFailed(needsAndroid9())
                global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            }
            ActionType.RING_VOLUME -> setVolume(AudioManager.STREAM_RING, step.value)
            ActionType.ALARM_VOLUME -> setVolume(AudioManager.STREAM_ALARM, step.value)
            ActionType.RINGER_MODE -> {
                val mode = when (step.value) {
                    "silent" -> AudioManager.RINGER_MODE_SILENT
                    "vibrate" -> AudioManager.RINGER_MODE_VIBRATE
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                try {
                    context.getSystemService(AudioManager::class.java).ringerMode = mode
                } catch (e: SecurityException) {
                    throw StepFailed(dndMessage())
                }
            }
            ActionType.MEDIA_CONTROL -> {
                val key = when (step.value) {
                    "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
                    "pause" -> KeyEvent.KEYCODE_MEDIA_PAUSE
                    "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
                    "previous" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                }
                val audio = context.getSystemService(AudioManager::class.java)
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
            }
            ActionType.SPEAK -> speak(step.value)
            ActionType.SCREEN_TIMEOUT -> {
                requireWriteSettings()
                val seconds = step.value.toIntOrNull() ?: 60
                Settings.System.putInt(
                    context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, seconds * 1000
                )
            }
            ActionType.AUTO_ROTATE -> {
                requireWriteSettings()
                Settings.System.putInt(
                    context.contentResolver, Settings.System.ACCELEROMETER_ROTATION,
                    if (step.value == "on") 1 else 0
                )
            }
            ActionType.VIBRATE -> {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Vibrator::class.java)
                vibrator.vibrate(VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE))
            }
            ActionType.COPY_TEXT -> context.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("Routina", step.value))
            ActionType.DIAL -> {
                launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(step.value)}")))
                openedPackage = null
            }
            ActionType.SMS_DRAFT -> {
                // Only prepares the message; sending stays in the user's hands.
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(step.value)}"))
                launch(intent.putExtra("sms_body", step.label))
                openedPackage = null
            }
            ActionType.SET_TIMER -> {
                val minutes = (step.value.toIntOrNull() ?: 1).coerceIn(1, 1440)
                launch(
                    Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                )
                openedPackage = null
            }
        }
    }

    private fun settingsAction(key: String) = when (key) {
        "wifi" -> Settings.ACTION_WIFI_SETTINGS
        "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
        "data" -> Settings.ACTION_DATA_ROAMING_SETTINGS
        "airplane" -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
        "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
        "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
        "display" -> Settings.ACTION_DISPLAY_SETTINGS
        "sound" -> Settings.ACTION_SOUND_SETTINGS
        else -> Settings.ACTION_SETTINGS
    }

    private fun global(action: Int) {
        if (!service().performGlobalAction(action)) {
            throw StepFailed(tr("The system refused this action", "رفض النظام هذا الإجراء"))
        }
        openedPackage = null
    }

    private fun setVolume(stream: Int, value: String) {
        val audio = context.getSystemService(AudioManager::class.java)
        val max = audio.getStreamMaxVolume(stream)
        val percent = (value.toIntOrNull() ?: 50).coerceIn(0, 100)
        try {
            audio.setStreamVolume(stream, Math.round(max * percent / 100f), 0)
        } catch (e: SecurityException) {
            throw StepFailed(dndMessage())
        }
    }

    private suspend fun speak(text: String) {
        val ready = CompletableDeferred<Boolean>()
        val engine = TextToSpeech(context) { ready.complete(it == TextToSpeech.SUCCESS) }
        try {
            if (withTimeoutOrNull(8000) { ready.await() } != true) {
                throw StepFailed(tr("Text to speech is unavailable", "خدمة نطق النص غير متوفرة"))
            }
            val arabic = text.any { it in '\u0600'..'\u06FF' }
            engine.language = if (arabic) Locale("ar") else Locale.US
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "routina") != TextToSpeech.SUCCESS) {
                throw StepFailed(tr("Could not speak the text", "تعذّر نطق النص"))
            }
            delay(500)
            poll(60) { !engine.isSpeaking }
        } finally {
            engine.shutdown()
        }
    }

    private suspend fun poll(seconds: Int, check: () -> Boolean): Boolean {
        repeat(seconds * 2) {
            if (check()) return true
            delay(500)
        }
        return false
    }

    private fun requireWriteSettings() {
        if (!Settings.System.canWrite(context)) throw StepFailed(writeSettingsMessage())
    }

    private fun writeSettingsMessage() =
        tr("Allow \"modify system settings\"", "فعّل صلاحية تعديل إعدادات النظام")

    private fun dndMessage() = tr("Allow Do Not Disturb access", "فعّل صلاحية عدم الإزعاج")

    private fun needsAndroid9() = tr("Needs Android 9 or newer", "يتطلب أندرويد 9 أو أحدث")

    private suspend fun install(step: Step) {
        val pkg = Schedule.parsePackage(step.value) ?: throw StepFailed(tr("Invalid store link", "رابط المتجر غير صالح"))
        if (isInstalled(pkg)) {
            Notifications.alert(
                context, "Routina",
                step.label.ifBlank { pkg } + tr(" is already installed", " مثبّت مسبقاً")
            )
            return
        }
        service() // Fail early with a clear message if the tap cannot happen.
        launch(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).setPackage(store))
        openedPackage = store
        delay(2500)
        // Paid apps show a price instead of these labels, so nothing is ever bought.
        if (!tapWithin(listOf("Install", "تثبيت"), store, 30)) {
            throw StepFailed(tr(
                "Install button not found (the app may be paid or unsupported)",
                "لم أجد زر التثبيت (قد تكون اللعبة مدفوعة أو غير متوافقة)"
            ))
        }
    }

    /** Only apps with a launcher icon are visible to us, which covers games. */
    private fun isInstalled(pkg: String) =
        context.packageManager.getLaunchIntentForPackage(pkg) != null

    private fun service() = AutomationService.instance
        ?: throw StepFailed(tr("Turn on Routina in Accessibility settings", "فعّل خدمة روتينا من إعدادات إمكانية الوصول"))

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
            Notifications.alert(context, "Routina", tr("Tap to continue", "اضغط هنا للمتابعة"), intent)
            throw StepFailed(tr("Allow \"display over other apps\" to open automatically", "فعّل صلاحية الظهور فوق التطبيقات ليفتح تلقائياً"))
        }
        try {
            from.startActivity(intent)
        } catch (e: android.content.ActivityNotFoundException) {
            throw StepFailed(tr("No app can open this", "لا يوجد تطبيق يستطيع فتح هذا"))
        }
    }
}
