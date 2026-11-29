package com.routina.app.core

/** The facts conditions are checked against. */
data class DeviceState(
    val minuteOfDay: Int,
    val isoDay: Int,
    val battery: Int,
    val charging: Boolean,
    val wifi: Boolean,
    val headphones: Boolean,
    val screenOn: Boolean,
    val musicPlaying: Boolean,
    val airplane: Boolean,
    val powerSave: Boolean
)

object Rules {
    /** "start-end" in minutes of the day. A range may wrap past midnight. */
    fun parseRange(value: String): Pair<Int, Int>? {
        val parts = value.split("-").mapNotNull { it.toIntOrNull() }
        if (parts.size != 2 || parts.any { it !in 0..1439 }) return null
        return parts[0] to parts[1]
    }

    fun parseDays(value: String): Set<Int> =
        value.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..7 }.toSet()

    fun holds(c: Condition, s: DeviceState): Boolean = when (c.type) {
        ConditionType.TIME_RANGE -> parseRange(c.value)?.let { (from, to) ->
            if (from <= to) s.minuteOfDay in from until to
            else s.minuteOfDay >= from || s.minuteOfDay < to
        } ?: false
        ConditionType.DAYS -> s.isoDay in parseDays(c.value)
        ConditionType.BATTERY_BELOW -> c.value.toIntOrNull()?.let { s.battery <= it } ?: false
        ConditionType.BATTERY_ABOVE -> c.value.toIntOrNull()?.let { s.battery >= it } ?: false
        ConditionType.CHARGING -> s.charging
        ConditionType.NOT_CHARGING -> !s.charging
        ConditionType.WIFI_ON -> s.wifi
        ConditionType.WIFI_OFF -> !s.wifi
        ConditionType.HEADPHONES_ON -> s.headphones
        ConditionType.HEADPHONES_OFF -> !s.headphones
        ConditionType.SCREEN_ON -> s.screenOn
        ConditionType.SCREEN_OFF -> !s.screenOn
        ConditionType.MUSIC_PLAYING -> s.musicPlaying
        ConditionType.MUSIC_STOPPED -> !s.musicPlaying
        ConditionType.AIRPLANE_ON -> s.airplane
        ConditionType.AIRPLANE_OFF -> !s.airplane
        ConditionType.POWER_SAVE_ON -> s.powerSave
        ConditionType.POWER_SAVE_OFF -> !s.powerSave
    }

    /** Battery triggers fire only when the level crosses the limit, not on every reading. */
    fun crossed(type: TriggerType, limit: Int, previous: Int, current: Int): Boolean = when (type) {
        TriggerType.BATTERY_BELOW -> previous > limit && current <= limit
        TriggerType.BATTERY_ABOVE -> previous < limit && current >= limit
        else -> false
    }

    /** An empty filter matches anything. */
    fun textMatches(filter: String, text: String) =
        filter.isBlank() || text.contains(filter.trim(), ignoreCase = true)

    fun notificationMatches(r: Routine, pkg: String, text: String): Boolean {
        // At least one filter is required, otherwise every notification would fire it.
        if (r.triggerValue.isBlank() && r.triggerLabel.isBlank()) return false
        return (r.triggerValue.isBlank() || r.triggerValue == pkg) && textMatches(r.triggerLabel, text)
    }
}

/**
 * Stops event routines from re-triggering themselves, for example a routine that
 * changes the ringer while being triggered by ringer changes.
 */
class Cooldown(private val millis: Long) {
    private val busy = mutableSetOf<String>()
    private val finishedAt = mutableMapOf<String, Long>()

    @Synchronized
    fun tryStart(id: String, now: Long): Boolean {
        if (id in busy) return false
        val last = finishedAt[id]
        if (last != null && now - last < millis) return false
        busy.add(id)
        return true
    }

    @Synchronized
    fun finish(id: String, now: Long) {
        if (busy.remove(id)) finishedAt[id] = now
    }

    @Synchronized
    fun reset() {
        busy.clear()
    }
}
