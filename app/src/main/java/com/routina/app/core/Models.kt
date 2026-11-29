package com.routina.app.core

enum class TriggerCategory { BASIC, POWER, DEVICE, CONNECTIVITY, APPS }

/** What kind of extra setting a trigger, condition or action needs. */
enum class Input { NONE, PERCENT, APP, OPTIONAL_TEXT, TEXT, NUMBER, TOGGLE, TIME_RANGE, DAYS, CHOICE, NOTIFICATION }

enum class TriggerType(val category: TriggerCategory, val input: Input = Input.NONE) {
    TIME(TriggerCategory.BASIC),
    MANUAL(TriggerCategory.BASIC),
    BOOT(TriggerCategory.BASIC),

    CHARGER_ON(TriggerCategory.POWER),
    CHARGER_OFF(TriggerCategory.POWER),
    BATTERY_BELOW(TriggerCategory.POWER, Input.PERCENT),
    BATTERY_ABOVE(TriggerCategory.POWER, Input.PERCENT),
    POWER_SAVE_ON(TriggerCategory.POWER),
    POWER_SAVE_OFF(TriggerCategory.POWER),

    SCREEN_ON(TriggerCategory.DEVICE),
    SCREEN_OFF(TriggerCategory.DEVICE),
    UNLOCKED(TriggerCategory.DEVICE),
    RINGER_SILENT(TriggerCategory.DEVICE),
    RINGER_VIBRATE(TriggerCategory.DEVICE),
    RINGER_NORMAL(TriggerCategory.DEVICE),

    WIFI_CONNECTED(TriggerCategory.CONNECTIVITY),
    WIFI_DISCONNECTED(TriggerCategory.CONNECTIVITY),
    BLUETOOTH_CONNECTED(TriggerCategory.CONNECTIVITY, Input.OPTIONAL_TEXT),
    BLUETOOTH_DISCONNECTED(TriggerCategory.CONNECTIVITY, Input.OPTIONAL_TEXT),
    HEADPHONES_PLUGGED(TriggerCategory.CONNECTIVITY),
    HEADPHONES_UNPLUGGED(TriggerCategory.CONNECTIVITY),
    AIRPLANE_ON(TriggerCategory.CONNECTIVITY),
    AIRPLANE_OFF(TriggerCategory.CONNECTIVITY),

    APP_OPENED(TriggerCategory.APPS, Input.APP),
    APP_CLOSED(TriggerCategory.APPS, Input.APP),
    APP_INSTALLED(TriggerCategory.APPS, Input.OPTIONAL_TEXT),
    NOTIFICATION(TriggerCategory.APPS, Input.NOTIFICATION)
}

enum class ConditionType(val input: Input = Input.NONE) {
    TIME_RANGE(Input.TIME_RANGE),
    DAYS(Input.DAYS),
    BATTERY_BELOW(Input.PERCENT),
    BATTERY_ABOVE(Input.PERCENT),
    CHARGING,
    NOT_CHARGING,
    WIFI_ON,
    WIFI_OFF,
    HEADPHONES_ON,
    HEADPHONES_OFF,
    SCREEN_ON,
    SCREEN_OFF,
    MUSIC_PLAYING,
    MUSIC_STOPPED,
    AIRPLANE_ON,
    AIRPLANE_OFF,
    POWER_SAVE_ON,
    POWER_SAVE_OFF
}

enum class ActionCategory { APPS, SCREEN, SOUND, DEVICE, COMMUNICATE, FLOW }

/** [needsScreen]: the step is only useful on an unlocked screen. */
enum class ActionType(
    val category: ActionCategory,
    val input: Input = Input.NONE,
    val needsScreen: Boolean = false
) {
    OPEN_APP(ActionCategory.APPS, Input.APP, true),
    INSTALL_APP(ActionCategory.APPS, Input.TEXT, true),
    STORE_SEARCH(ActionCategory.APPS, Input.TEXT, true),
    OPEN_URL(ActionCategory.APPS, Input.TEXT, true),
    OPEN_SETTINGS(ActionCategory.APPS, Input.CHOICE, true),
    NAVIGATE(ActionCategory.APPS, Input.TEXT, true),

    TAP_TEXT(ActionCategory.SCREEN, Input.TEXT, true),
    WAIT_TEXT(ActionCategory.SCREEN, Input.TEXT, true),
    TYPE_TEXT(ActionCategory.SCREEN, Input.TEXT, true),
    SWIPE(ActionCategory.SCREEN, Input.CHOICE, true),
    GO_HOME(ActionCategory.SCREEN, needsScreen = true),
    GO_BACK(ActionCategory.SCREEN, needsScreen = true),
    RECENTS(ActionCategory.SCREEN, needsScreen = true),
    NOTIFICATION_PANEL(ActionCategory.SCREEN, needsScreen = true),
    QUICK_SETTINGS(ActionCategory.SCREEN, needsScreen = true),
    SCREENSHOT(ActionCategory.SCREEN, needsScreen = true),
    LOCK_SCREEN(ActionCategory.SCREEN),
    POWER_MENU(ActionCategory.SCREEN, needsScreen = true),

    MEDIA_VOLUME(ActionCategory.SOUND, Input.PERCENT),
    RING_VOLUME(ActionCategory.SOUND, Input.PERCENT),
    ALARM_VOLUME(ActionCategory.SOUND, Input.PERCENT),
    RINGER_MODE(ActionCategory.SOUND, Input.CHOICE),
    DND(ActionCategory.SOUND, Input.TOGGLE),
    MEDIA_CONTROL(ActionCategory.SOUND, Input.CHOICE),
    SPEAK(ActionCategory.SOUND, Input.TEXT),

    BRIGHTNESS(ActionCategory.DEVICE, Input.PERCENT),
    SCREEN_TIMEOUT(ActionCategory.DEVICE, Input.CHOICE),
    AUTO_ROTATE(ActionCategory.DEVICE, Input.TOGGLE),
    FLASHLIGHT(ActionCategory.DEVICE, Input.TOGGLE),
    VIBRATE(ActionCategory.DEVICE),
    COPY_TEXT(ActionCategory.DEVICE, Input.TEXT),

    NOTIFY(ActionCategory.COMMUNICATE, Input.TEXT),
    DIAL(ActionCategory.COMMUNICATE, Input.TEXT, true),
    SMS_DRAFT(ActionCategory.COMMUNICATE, Input.TEXT, true),
    SET_TIMER(ActionCategory.COMMUNICATE, Input.NUMBER, true),

    WAIT(ActionCategory.FLOW, Input.NUMBER)
}

data class Step(
    val type: ActionType,
    /** Package name, URL, query, button text, message, number or choice key. */
    val value: String = "",
    /** Human readable name, the picked app's name, or the SMS body. */
    val label: String = ""
)

data class Condition(val type: ConditionType, val value: String = "")

data class Routine(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val trigger: TriggerType = TriggerType.TIME,
    /** Percent, package name or device name, depending on the trigger. */
    val triggerValue: String = "",
    /** App name, or the keyword a notification must contain. */
    val triggerLabel: String = "",
    val hour: Int = 8,
    val minute: Int = 0,
    /** ISO days, 1 = Monday .. 7 = Sunday. Empty means "once". */
    val days: Set<Int> = emptySet(),
    val color: Int = 0,
    val conditions: List<Condition> = emptyList(),
    val steps: List<Step> = emptyList()
)
