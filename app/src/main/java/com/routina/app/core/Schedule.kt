package com.routina.app.core

import java.time.ZonedDateTime

object Schedule {
    /** The first moment strictly after [now] that matches the routine's time and days. */
    fun next(hour: Int, minute: Int, days: Set<Int>, now: ZonedDateTime): ZonedDateTime {
        for (offset in 0L..8L) {
            // Build from the date so a DST shift on one day does not leak into the next.
            val candidate = now.toLocalDate().plusDays(offset).atTime(hour, minute).atZone(now.zone)
            if (candidate.isAfter(now) && (days.isEmpty() || candidate.dayOfWeek.value in days)) {
                return candidate
            }
        }
        error("No matching day in $days")
    }

    /** Accepts a package id or any Play Store link; returns null if neither. */
    fun parsePackage(input: String): String? {
        val text = input.trim()
        val fromLink = Regex("[?&]id=([A-Za-z0-9_.]+)").find(text)?.groupValues?.get(1)
        val candidate = fromLink ?: text
        val valid = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
        return candidate.takeIf { valid.matches(it) }
    }
}
