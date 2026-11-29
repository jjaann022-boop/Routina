package com.routina.app.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.routina.app.core.Prefs
import com.routina.app.core.tr
import com.routina.app.engine.AutomationService
import com.routina.app.engine.Scheduler

data class Permission(
    val title: String,
    val why: String,
    val granted: Boolean,
    val intent: Intent?,
    /** Set for permissions Android grants through a dialog. */
    val runtime: String? = null,
    /** Optional ones are not counted in the home screen warning. */
    val optional: Boolean = false
)

private fun accessibilityEnabled(c: Context): Boolean {
    val enabled = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        ?: return false
    val mine = ComponentName(c, AutomationService::class.java)
    return enabled.split(':').any { ComponentName.unflattenFromString(it) == mine }
}

private fun permissions(c: Context): List<Permission> {
    val self = Uri.parse("package:${c.packageName}")
    val notifications = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
        c, Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
    val listener = c.packageName in NotificationManagerCompat.getEnabledListenerPackages(c)
    val nearby = Build.VERSION.SDK_INT < 31 || ContextCompat.checkSelfPermission(
        c, Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED
    return listOfNotNull(
        Permission(tr("Notifications", "الإشعارات"), tr("To report routine status", "لإعلامك بحالة الروتين"),
            notifications, null, if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null),
        Permission(tr("Display over other apps", "الظهور فوق التطبيقات"),
            tr("To open apps from the background", "ليفتح التطبيقات وهو في الخلفية"),
            Settings.canDrawOverlays(c), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, self)),
        Permission(tr("Accessibility", "إمكانية الوصول"),
            tr("For screen steps and most event triggers", "لخطوات الشاشة ولأغلب مشغّلات الأحداث"),
            accessibilityEnabled(c), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
        Permission(tr("Notification access", "قراءة الإشعارات"),
            tr("Only for the notification trigger", "لمشغّل وصول الإشعارات فقط"),
            listener, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), optional = true),
        if (Build.VERSION.SDK_INT >= 31) Permission(tr("Nearby devices", "الأجهزة القريبة"),
            tr("For Bluetooth triggers", "لمشغّلات البلوتوث"),
            nearby, null, Manifest.permission.BLUETOOTH_CONNECT, optional = true) else null,
        Permission(tr("Modify system settings", "تعديل إعدادات النظام"),
            tr("Brightness, rotation and screen timeout", "للسطوع والتدوير ومدة الإطفاء"),
            Settings.System.canWrite(c), Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, self)),
        Permission(tr("Do Not Disturb access", "عدم الإزعاج"),
            tr("For Do Not Disturb and silent mode", "لوضع عدم الإزعاج والصامت"),
            c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted,
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)),
        if (Build.VERSION.SDK_INT >= 31) Permission(tr("Exact alarms", "المنبهات الدقيقة"),
            tr("To run at the exact time", "لتنفيذ الروتين بوقته تماماً"),
            Scheduler.canScheduleExact(c),
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, self)) else null
    )
}

/** Re-checked every time the user comes back from a settings page. */
@Composable
fun rememberPermissions(): List<Permission> {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var version by remember { mutableIntStateOf(0) }
    // Rebuilt on language changes too, since the titles are translated.
    val list = remember(version, Prefs.isArabic) { permissions(context) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) version++
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return list
}

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val list = rememberPermissions()
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun open(intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
    val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"))

    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Permissions", "الصلاحيات"), onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(tr("Turn on only what your routines need.", "فعّل ما تحتاجه روتيناتك فقط."), color = Muted)
            list.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, fontWeight = FontWeight.Bold)
                        Text(item.why, color = Muted, fontSize = 13.sp)
                    }
                    if (item.granted) Icon(Icons.Rounded.CheckCircle, tr("Granted", "مفعّلة"), tint = Success)
                    else Button({
                        if (item.intent != null) open(item.intent)
                        else item.runtime?.let { askPermission.launch(it) }
                    }) { Text(tr("Allow", "تفعيل")) }
                }
            }
            Text(
                tr(
                    "If you see \"Restricted setting\" (Android 13+): open App info, then the menu, then Allow restricted settings. On Samsung, set battery use to Unrestricted. If a dialog permission does not appear, allow it from App info.",
                    "إذا ظهرت رسالة «إعداد مقيّد» (أندرويد 13+): افتح معلومات التطبيق ← ⋮ ← السماح بالإعدادات المقيّدة. وعلى سامسونج اجعل البطارية «غير مقيّدة». وإذا لم تظهر نافذة إحدى الصلاحيات ففعّلها من معلومات التطبيق."
                ),
                color = Muted, fontSize = 13.sp
            )
            OutlinedButton({ open(appDetails) }, Modifier.fillMaxWidth()) { Text(tr("App info", "معلومات التطبيق")) }
        }
    }
}
