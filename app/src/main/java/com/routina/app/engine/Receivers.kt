package com.routina.app.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.routina.app.core.Store
import com.routina.app.core.TriggerType

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.lastPathSegment ?: return
        val routine = Store.get(context, id) ?: return
        if (!routine.enabled) return
        // A routine with no days runs once, then switches itself off.
        if (routine.days.isEmpty()) Store.save(context, routine.copy(enabled = false))
        else Scheduler.schedule(context, routine)
        RunnerService.start(context, id, manual = false)
    }
}

/** Alarms are lost on reboot and shift when the clock or time zone changes. */
class SystemReceiver : BroadcastReceiver() {
    private val handled = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in handled) Scheduler.rescheduleAll(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Events.fire(context, TriggerType.BOOT)
    }
}
