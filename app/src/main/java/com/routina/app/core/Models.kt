package com.routina.app.core

enum class TriggerType { TIME, CHARGER_ON, CHARGER_OFF, MANUAL }

/** [needsScreen]: the step is only useful on an unlocked screen. */
enum class ActionType(val needsScreen: Boolean = false) {
    OPEN_APP(true),
    INSTALL_APP(true),
    STORE_SEARCH(true),
    OPEN_URL(true),
    TAP_TEXT(true),
    GO_HOME(true),
    WAIT,
    MEDIA_VOLUME,
    BRIGHTNESS,
    DND,
    FLASHLIGHT,
    NOTIFY
}

data class Step(
    val type: ActionType,
    /** Package name, URL, query, button text, message, number or "on"/"off". */
    val value: String = "",
    /** Human readable name, e.g. the picked app's name. */
    val label: String = ""
)

data class Routine(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val trigger: TriggerType = TriggerType.TIME,
    val hour: Int = 8,
    val minute: Int = 0,
    /** ISO days, 1 = Monday .. 7 = Sunday. Empty means "once". */
    val days: Set<Int> = emptySet(),
    val color: Int = 0,
    val steps: List<Step> = emptyList()
)
