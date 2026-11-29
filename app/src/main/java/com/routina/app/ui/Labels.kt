package com.routina.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.routina.app.core.*
import java.util.Locale

val TriggerCategory.title: String
    get() = when (this) {
        TriggerCategory.BASIC -> tr("Basics", "أساسي")
        TriggerCategory.POWER -> tr("Power and battery", "الطاقة والبطارية")
        TriggerCategory.DEVICE -> tr("Device", "الجهاز")
        TriggerCategory.CONNECTIVITY -> tr("Connections", "الاتصالات")
        TriggerCategory.APPS -> tr("Apps and notifications", "التطبيقات والإشعارات")
    }

val TriggerType.title: String
    get() = when (this) {
        TriggerType.TIME -> tr("At a set time", "وقت محدد")
        TriggerType.MANUAL -> tr("Manual", "يدوي")
        TriggerType.BOOT -> tr("Phone started", "تشغيل الجهاز")
        TriggerType.CHARGER_ON -> tr("Charger connected", "وصل الشاحن")
        TriggerType.CHARGER_OFF -> tr("Charger disconnected", "فصل الشاحن")
        TriggerType.BATTERY_BELOW -> tr("Battery drops to", "البطارية تنزل إلى")
        TriggerType.BATTERY_ABOVE -> tr("Battery rises to", "البطارية تصل إلى")
        TriggerType.POWER_SAVE_ON -> tr("Power saving on", "تشغيل توفير الطاقة")
        TriggerType.POWER_SAVE_OFF -> tr("Power saving off", "إيقاف توفير الطاقة")
        TriggerType.SCREEN_ON -> tr("Screen turned on", "تشغيل الشاشة")
        TriggerType.SCREEN_OFF -> tr("Screen turned off", "إطفاء الشاشة")
        TriggerType.UNLOCKED -> tr("Phone unlocked", "فتح القفل")
        TriggerType.RINGER_SILENT -> tr("Switched to silent", "التحويل إلى صامت")
        TriggerType.RINGER_VIBRATE -> tr("Switched to vibrate", "التحويل إلى اهتزاز")
        TriggerType.RINGER_NORMAL -> tr("Switched to ring", "التحويل إلى رنين")
        TriggerType.WIFI_CONNECTED -> tr("Wi-Fi connected", "اتصال واي فاي")
        TriggerType.WIFI_DISCONNECTED -> tr("Wi-Fi disconnected", "انقطاع واي فاي")
        TriggerType.BLUETOOTH_CONNECTED -> tr("Bluetooth connected", "اتصال بلوتوث")
        TriggerType.BLUETOOTH_DISCONNECTED -> tr("Bluetooth disconnected", "فصل بلوتوث")
        TriggerType.HEADPHONES_PLUGGED -> tr("Wired headset plugged", "وصل سماعة سلكية")
        TriggerType.HEADPHONES_UNPLUGGED -> tr("Wired headset unplugged", "فصل سماعة سلكية")
        TriggerType.AIRPLANE_ON -> tr("Airplane mode on", "تشغيل وضع الطيران")
        TriggerType.AIRPLANE_OFF -> tr("Airplane mode off", "إيقاف وضع الطيران")
        TriggerType.APP_OPENED -> tr("App opened", "فتح تطبيق")
        TriggerType.APP_CLOSED -> tr("App closed", "الخروج من تطبيق")
        TriggerType.APP_INSTALLED -> tr("App installed", "تثبيت تطبيق")
        TriggerType.NOTIFICATION -> tr("Notification received", "وصول إشعار")
    }

val TriggerType.icon: ImageVector
    get() = when (category) {
        TriggerCategory.BASIC -> Icons.Rounded.Schedule
        TriggerCategory.POWER -> Icons.Rounded.BatteryChargingFull
        TriggerCategory.DEVICE -> Icons.Rounded.PhoneAndroid
        TriggerCategory.CONNECTIVITY -> Icons.Rounded.Wifi
        TriggerCategory.APPS -> Icons.Rounded.Notifications
    }

val ConditionType.title: String
    get() = when (this) {
        ConditionType.TIME_RANGE -> tr("Between two times", "بين ساعتين")
        ConditionType.DAYS -> tr("On certain days", "في أيام معينة")
        ConditionType.BATTERY_BELOW -> tr("Battery at most", "البطارية على الأكثر")
        ConditionType.BATTERY_ABOVE -> tr("Battery at least", "البطارية على الأقل")
        ConditionType.CHARGING -> tr("Charging", "قيد الشحن")
        ConditionType.NOT_CHARGING -> tr("Not charging", "ليس قيد الشحن")
        ConditionType.WIFI_ON -> tr("On Wi-Fi", "متصل بالواي فاي")
        ConditionType.WIFI_OFF -> tr("Not on Wi-Fi", "غير متصل بالواي فاي")
        ConditionType.HEADPHONES_ON -> tr("Headphones connected", "السماعة موصولة")
        ConditionType.HEADPHONES_OFF -> tr("No headphones", "بدون سماعة")
        ConditionType.SCREEN_ON -> tr("Screen is on", "الشاشة مضاءة")
        ConditionType.SCREEN_OFF -> tr("Screen is off", "الشاشة مطفأة")
        ConditionType.MUSIC_PLAYING -> tr("Media is playing", "يوجد تشغيل وسائط")
        ConditionType.MUSIC_STOPPED -> tr("No media playing", "لا يوجد تشغيل وسائط")
        ConditionType.AIRPLANE_ON -> tr("Airplane mode is on", "وضع الطيران مفعّل")
        ConditionType.AIRPLANE_OFF -> tr("Airplane mode is off", "وضع الطيران متوقف")
        ConditionType.POWER_SAVE_ON -> tr("Power saving is on", "توفير الطاقة مفعّل")
        ConditionType.POWER_SAVE_OFF -> tr("Power saving is off", "توفير الطاقة متوقف")
    }

val ActionCategory.title: String
    get() = when (this) {
        ActionCategory.APPS -> tr("Apps and links", "التطبيقات والروابط")
        ActionCategory.SCREEN -> tr("Screen control", "التحكم بالشاشة")
        ActionCategory.SOUND -> tr("Sound and media", "الصوت والوسائط")
        ActionCategory.DEVICE -> tr("Device", "الجهاز")
        ActionCategory.COMMUNICATE -> tr("Reminders and contact", "التذكير والتواصل")
        ActionCategory.FLOW -> tr("Flow", "التسلسل")
    }

val ActionType.title: String
    get() = when (this) {
        ActionType.OPEN_APP -> tr("Open app", "فتح تطبيق")
        ActionType.INSTALL_APP -> tr("Install from store", "تنزيل من المتجر")
        ActionType.STORE_SEARCH -> tr("Search the store", "بحث في المتجر")
        ActionType.OPEN_URL -> tr("Open link", "فتح رابط")
        ActionType.OPEN_SETTINGS -> tr("Open a settings page", "فتح صفحة إعدادات")
        ActionType.NAVIGATE -> tr("Show place on map", "عرض مكان على الخريطة")
        ActionType.TAP_TEXT -> tr("Tap a button", "ضغط زر")
        ActionType.WAIT_TEXT -> tr("Wait for text", "انتظار ظهور نص")
        ActionType.TYPE_TEXT -> tr("Type text", "كتابة نص")
        ActionType.SWIPE -> tr("Swipe", "سحب على الشاشة")
        ActionType.GO_HOME -> tr("Go home", "الشاشة الرئيسية")
        ActionType.GO_BACK -> tr("Go back", "رجوع")
        ActionType.RECENTS -> tr("Recent apps", "التطبيقات الأخيرة")
        ActionType.NOTIFICATION_PANEL -> tr("Open notifications", "فتح الإشعارات")
        ActionType.QUICK_SETTINGS -> tr("Open quick settings", "فتح الإعدادات السريعة")
        ActionType.SCREENSHOT -> tr("Take screenshot", "لقطة شاشة")
        ActionType.LOCK_SCREEN -> tr("Lock the screen", "قفل الشاشة")
        ActionType.POWER_MENU -> tr("Power menu", "قائمة الطاقة")
        ActionType.MEDIA_VOLUME -> tr("Media volume", "صوت الوسائط")
        ActionType.RING_VOLUME -> tr("Ring volume", "صوت الرنين")
        ActionType.ALARM_VOLUME -> tr("Alarm volume", "صوت المنبه")
        ActionType.RINGER_MODE -> tr("Ringer mode", "وضع الرنين")
        ActionType.DND -> tr("Do Not Disturb", "عدم الإزعاج")
        ActionType.MEDIA_CONTROL -> tr("Control media", "التحكم بالوسائط")
        ActionType.SPEAK -> tr("Speak text", "نطق نص")
        ActionType.BRIGHTNESS -> tr("Brightness", "سطوع الشاشة")
        ActionType.SCREEN_TIMEOUT -> tr("Screen timeout", "مدة إطفاء الشاشة")
        ActionType.AUTO_ROTATE -> tr("Auto rotate", "التدوير التلقائي")
        ActionType.FLASHLIGHT -> tr("Flashlight", "الفلاش")
        ActionType.VIBRATE -> tr("Vibrate", "اهتزاز")
        ActionType.COPY_TEXT -> tr("Copy text", "نسخ نص")
        ActionType.NOTIFY -> tr("Reminder notification", "إشعار تذكير")
        ActionType.DIAL -> tr("Prepare a call", "تجهيز مكالمة")
        ActionType.SMS_DRAFT -> tr("Prepare a message", "تجهيز رسالة SMS")
        ActionType.SET_TIMER -> tr("Start a timer", "تشغيل مؤقت")
        ActionType.WAIT -> tr("Wait", "انتظار")
    }

val ActionType.icon: ImageVector
    get() = when (this) {
        ActionType.OPEN_APP -> Icons.Rounded.Apps
        ActionType.INSTALL_APP -> Icons.Rounded.Download
        ActionType.STORE_SEARCH -> Icons.Rounded.Search
        ActionType.OPEN_URL -> Icons.Rounded.Link
        ActionType.OPEN_SETTINGS -> Icons.Rounded.Settings
        ActionType.NAVIGATE -> Icons.Rounded.Map
        ActionType.TAP_TEXT -> Icons.Rounded.TouchApp
        ActionType.WAIT_TEXT -> Icons.Rounded.Visibility
        ActionType.TYPE_TEXT -> Icons.Rounded.Keyboard
        ActionType.SWIPE -> Icons.Rounded.Swipe
        ActionType.GO_HOME -> Icons.Rounded.Home
        ActionType.GO_BACK -> Icons.Rounded.Undo
        ActionType.RECENTS -> Icons.Rounded.ViewCarousel
        ActionType.NOTIFICATION_PANEL -> Icons.Rounded.Notifications
        ActionType.QUICK_SETTINGS -> Icons.Rounded.Tune
        ActionType.SCREENSHOT -> Icons.Rounded.Screenshot
        ActionType.LOCK_SCREEN -> Icons.Rounded.Lock
        ActionType.POWER_MENU -> Icons.Rounded.PowerSettingsNew
        ActionType.MEDIA_VOLUME -> Icons.Rounded.VolumeUp
        ActionType.RING_VOLUME -> Icons.Rounded.RingVolume
        ActionType.ALARM_VOLUME -> Icons.Rounded.Alarm
        ActionType.RINGER_MODE -> Icons.Rounded.Vibration
        ActionType.DND -> Icons.Rounded.DoNotDisturbOn
        ActionType.MEDIA_CONTROL -> Icons.Rounded.PlayCircle
        ActionType.SPEAK -> Icons.Rounded.RecordVoiceOver
        ActionType.BRIGHTNESS -> Icons.Rounded.LightMode
        ActionType.SCREEN_TIMEOUT -> Icons.Rounded.Timelapse
        ActionType.AUTO_ROTATE -> Icons.Rounded.ScreenRotation
        ActionType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        ActionType.VIBRATE -> Icons.Rounded.Vibration
        ActionType.COPY_TEXT -> Icons.Rounded.ContentCopy
        ActionType.NOTIFY -> Icons.Rounded.NotificationsActive
        ActionType.DIAL -> Icons.Rounded.Call
        ActionType.SMS_DRAFT -> Icons.Rounded.Sms
        ActionType.SET_TIMER -> Icons.Rounded.Timer
        ActionType.WAIT -> Icons.Rounded.HourglassBottom
    }

/** Stored keys and their names for settings that pick from a fixed list. */
fun choices(type: ActionType): List<Pair<String, String>> = when (type) {
    ActionType.OPEN_SETTINGS -> listOf(
        "wifi" to tr("Wi-Fi", "واي فاي"), "bluetooth" to tr("Bluetooth", "بلوتوث"),
        "data" to tr("Mobile data", "بيانات الجوال"), "airplane" to tr("Airplane mode", "وضع الطيران"),
        "battery" to tr("Battery saver", "توفير الطاقة"), "location" to tr("Location", "الموقع"),
        "display" to tr("Display", "الشاشة"), "sound" to tr("Sound", "الصوت"),
        "main" to tr("All settings", "كل الإعدادات")
    )
    ActionType.SWIPE -> listOf(
        "up" to tr("Up", "للأعلى"), "down" to tr("Down", "للأسفل"),
        "left" to tr("Left", "لليسار"), "right" to tr("Right", "لليمين")
    )
    ActionType.RINGER_MODE -> listOf(
        "normal" to tr("Ring", "رنين"), "vibrate" to tr("Vibrate", "اهتزاز"),
        "silent" to tr("Silent", "صامت")
    )
    ActionType.MEDIA_CONTROL -> listOf(
        "play" to tr("Play", "تشغيل"), "pause" to tr("Pause", "إيقاف مؤقت"),
        "toggle" to tr("Play / pause", "تشغيل / إيقاف"),
        "next" to tr("Next", "التالي"), "previous" to tr("Previous", "السابق")
    )
    ActionType.SCREEN_TIMEOUT -> listOf(
        "15" to tr("15 sec", "15 ثانية"), "30" to tr("30 sec", "30 ثانية"),
        "60" to tr("1 min", "دقيقة"), "120" to tr("2 min", "دقيقتان"),
        "300" to tr("5 min", "5 دقائق"), "600" to tr("10 min", "10 دقائق")
    )
    else -> emptyList()
}

val toggles: List<Pair<String, String>>
    get() = listOf("on" to tr("On", "تشغيل"), "off" to tr("Off", "إيقاف"))

val Step.summary: String
    get() = when {
        type.input == Input.NONE -> ""
        type == ActionType.WAIT -> "$value ${tr("sec", "ثانية")}"
        type == ActionType.SET_TIMER -> "$value ${tr("min", "دقيقة")}"
        type.input == Input.PERCENT -> "$value%"
        type.input == Input.TOGGLE -> toggles.firstOrNull { it.first == value }?.second ?: value
        type.input == Input.CHOICE -> choices(type).firstOrNull { it.first == value }?.second ?: value
        type == ActionType.SMS_DRAFT -> "$value • $label"
        else -> label.ifBlank { value }
    }

/** Saturday first, using ISO numbers. */
val weekDays: List<Pair<Int, String>>
    get() = listOf(
        6 to tr("Sat", "سبت"), 7 to tr("Sun", "أحد"), 1 to tr("Mon", "اثنين"),
        2 to tr("Tue", "ثلاثاء"), 3 to tr("Wed", "أربعاء"), 4 to tr("Thu", "خميس"),
        5 to tr("Fri", "جمعة")
    )

fun daysText(days: Set<Int>) =
    weekDays.filter { it.first in days }.joinToString(tr(", ", "، ")) { it.second }

fun clock(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val half = if (hour < 12) tr("AM", "ص") else tr("PM", "م")
    return String.format(Locale.US, "%d:%02d %s", h, minute, half)
}

val Condition.summary: String
    get() = when (type.input) {
        Input.PERCENT -> "$value%"
        Input.DAYS -> daysText(Rules.parseDays(value))
        Input.TIME_RANGE -> Rules.parseRange(value)?.let { (a, b) ->
            "${clock(a / 60, a % 60)} - ${clock(b / 60, b % 60)}"
        } ?: ""
        else -> ""
    }

val Routine.whenText: String
    get() = when {
        trigger == TriggerType.TIME -> clock(hour, minute) + " • " + when {
            days.isEmpty() -> tr("once", "مرة واحدة")
            days.size == 7 -> tr("every day", "كل يوم")
            else -> daysText(days)
        }
        trigger.input == Input.PERCENT -> "${trigger.title} $triggerValue%"
        else -> listOf(trigger.title, triggerLabel.ifBlank { triggerValue })
            .filter { it.isNotBlank() }.joinToString(" • ")
    }

fun defaultValue(input: Input, type: ActionType? = null) = when {
    type == ActionType.WAIT -> "5"
    type == ActionType.SET_TIMER -> "10"
    input == Input.PERCENT -> "50"
    input == Input.TOGGLE -> "on"
    input == Input.CHOICE && type != null -> choices(type).first().first
    input == Input.TIME_RANGE -> "1320-420"
    input == Input.DAYS -> "1,2,3,4,5,6,7"
    else -> ""
}

fun isComplete(step: Step) = when {
    step.type.input == Input.NONE -> true
    step.type == ActionType.INSTALL_APP -> Schedule.parsePackage(step.value) != null
    step.type == ActionType.WAIT -> step.value.toIntOrNull() in 1..3600
    step.type == ActionType.SET_TIMER -> step.value.toIntOrNull() in 1..1440
    else -> step.value.isNotBlank()
}

fun isComplete(condition: Condition) = when (condition.type.input) {
    Input.DAYS -> Rules.parseDays(condition.value).isNotEmpty()
    Input.TIME_RANGE -> Rules.parseRange(condition.value)?.let { it.first != it.second } ?: false
    Input.PERCENT -> condition.value.toIntOrNull() in 0..100
    else -> true
}

fun triggerReady(r: Routine) = when (r.trigger.input) {
    Input.PERCENT -> r.triggerValue.toIntOrNull() in 1..100
    Input.APP -> r.triggerValue.isNotBlank()
    Input.NOTIFICATION -> r.triggerValue.isNotBlank() || r.triggerLabel.isNotBlank()
    else -> true
}
