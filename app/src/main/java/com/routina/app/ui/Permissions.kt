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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.routina.app.engine.AutomationService
import com.routina.app.engine.Scheduler

data class Permission(val title: String, val why: String, val granted: Boolean, val intent: Intent?)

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
    return listOfNotNull(
        Permission("الإشعارات", "لإعلامك بحالة الروتين", notifications, null),
        Permission("الظهور فوق التطبيقات", "ليفتح التطبيقات وهو في الخلفية",
            Settings.canDrawOverlays(c), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, self)),
        Permission("إمكانية الوصول", "لضغط «تثبيت» والأزرار، ومشغّلات الشاحن",
            accessibilityEnabled(c), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
        Permission("تعديل إعدادات النظام", "للتحكم بالسطوع",
            Settings.System.canWrite(c), Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, self)),
        Permission("عدم الإزعاج", "لتشغيل وإيقاف وضع عدم الإزعاج",
            c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted,
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)),
        if (Build.VERSION.SDK_INT >= 31) Permission("المنبهات الدقيقة", "لتنفيذ الروتين بوقته تماماً",
            Scheduler.canScheduleExact(c),
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, self)) else null
    )
}

/** Re-checked every time the user comes back from a settings page. */
@Composable
fun rememberPermissions(): List<Permission> {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var list by remember { mutableStateOf(permissions(context)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) list = permissions(context)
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
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun open(intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
    val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"))

    Column(Modifier.fillMaxSize()) {
        TopBar("الصلاحيات", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("فعّل ما تحتاجه روتيناتك فقط.", color = Muted)
            list.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, fontWeight = FontWeight.Bold)
                        Text(item.why, color = Muted, fontSize = 13.sp)
                    }
                    if (item.granted) Icon(Icons.Rounded.CheckCircle, "مفعّلة", tint = Color(0xFF35D69B))
                    else Button({
                        if (item.intent != null) open(item.intent)
                        else if (Build.VERSION.SDK_INT >= 33) {
                            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }) { Text("تفعيل") }
                }
            }
            Text(
                "إذا ظهرت رسالة «إعداد مقيّد» (أندرويد 13+): افتح معلومات التطبيق ← ⋮ ← السماح بالإعدادات المقيّدة. " +
                    "وعلى سامسونج اجعل البطارية «غير مقيّدة» حتى لا يوقف النظام الروتينات.",
                color = Muted, fontSize = 13.sp
            )
            OutlinedButton({ open(appDetails) }, Modifier.fillMaxWidth()) { Text("معلومات التطبيق") }
        }
    }
}
