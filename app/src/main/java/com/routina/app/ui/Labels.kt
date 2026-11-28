package com.routina.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.routina.app.core.ActionType
import com.routina.app.core.Routine
import com.routina.app.core.Step
import com.routina.app.core.TriggerType
import java.util.Locale

val ActionType.title: String
    get() = when (this) {
        ActionType.OPEN_APP -> "فتح تطبيق"
        ActionType.INSTALL_APP -> "تنزيل من المتجر"
        ActionType.STORE_SEARCH -> "بحث في المتجر"
        ActionType.OPEN_URL -> "فتح رابط"
        ActionType.TAP_TEXT -> "ضغط زر"
        ActionType.GO_HOME -> "الشاشة الرئيسية"
        ActionType.WAIT -> "انتظار"
        ActionType.MEDIA_VOLUME -> "صوت الوسائط"
        ActionType.BRIGHTNESS -> "سطوع الشاشة"
        ActionType.DND -> "عدم الإزعاج"
        ActionType.FLASHLIGHT -> "الفلاش"
        ActionType.NOTIFY -> "إشعار تذكير"
    }

val ActionType.icon: ImageVector
    get() = when (this) {
        ActionType.OPEN_APP -> Icons.Rounded.Apps
        ActionType.INSTALL_APP -> Icons.Rounded.Download
        ActionType.STORE_SEARCH -> Icons.Rounded.Search
        ActionType.OPEN_URL -> Icons.Rounded.Link
        ActionType.TAP_TEXT -> Icons.Rounded.TouchApp
        ActionType.GO_HOME -> Icons.Rounded.Home
        ActionType.WAIT -> Icons.Rounded.HourglassBottom
        ActionType.MEDIA_VOLUME -> Icons.Rounded.VolumeUp
        ActionType.BRIGHTNESS -> Icons.Rounded.LightMode
        ActionType.DND -> Icons.Rounded.DoNotDisturbOn
        ActionType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        ActionType.NOTIFY -> Icons.Rounded.NotificationsActive
    }

val Step.summary: String
    get() = when (type) {
        ActionType.GO_HOME -> ""
        ActionType.WAIT -> "$value ثانية"
        ActionType.MEDIA_VOLUME, ActionType.BRIGHTNESS -> "$value%"
        ActionType.DND, ActionType.FLASHLIGHT -> if (value == "on") "تشغيل" else "إيقاف"
        else -> label.ifBlank { value }
    }

val TriggerType.title: String
    get() = when (this) {
        TriggerType.TIME -> "وقت محدد"
        TriggerType.CHARGER_ON -> "وصل الشاحن"
        TriggerType.CHARGER_OFF -> "فصل الشاحن"
        TriggerType.MANUAL -> "يدوي"
    }

/** Saturday first, using ISO numbers. */
val weekDays = listOf(
    6 to "سبت", 7 to "أحد", 1 to "اثنين", 2 to "ثلاثاء", 3 to "أربعاء", 4 to "خميس", 5 to "جمعة"
)

fun clock(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    return String.format(Locale.US, "%d:%02d %s", h, minute, if (hour < 12) "ص" else "م")
}

val Routine.whenText: String
    get() = when {
        trigger != TriggerType.TIME -> trigger.title
        days.isEmpty() -> "${clock(hour, minute)} • مرة واحدة"
        days.size == 7 -> "${clock(hour, minute)} • كل يوم"
        else -> clock(hour, minute) + " • " +
            weekDays.filter { it.first in days }.joinToString("، ") { it.second }
    }
