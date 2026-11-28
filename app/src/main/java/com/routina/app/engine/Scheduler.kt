package com.routina.app.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.routina.app.MainActivity
import com.routina.app.core.Routine
import com.routina.app.core.Schedule
import com.routina.app.core.Store
import com.routina.app.core.TriggerType
import java.time.ZonedDateTime

object Scheduler {
    private fun alarms(c: Context) = c.getSystemService(AlarmManager::class.java)

    /** The data URI keeps every routine's PendingIntent distinct. */
    private fun operation(c: Context, id: String): PendingIntent = PendingIntent.getBroadcast(
        c, 0,
        Intent(c, AlarmReceiver::class.java).setData(Uri.parse("routina://alarm/$id")),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun canScheduleExact(c: Context) =
        android.os.Build.VERSION.SDK_INT < 31 || alarms(c).canScheduleExactAlarms()

    fun schedule(c: Context, r: Routine) {
        cancel(c, r.id)
        if (!r.enabled || r.trigger != TriggerType.TIME) return
        val at = Schedule.next(r.hour, r.minute, r.days, ZonedDateTime.now()).toInstant().toEpochMilli()
        if (canScheduleExact(c)) {
            val show = PendingIntent.getActivity(
                c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            alarms(c).setAlarmClock(AlarmManager.AlarmClockInfo(at, show), operation(c, r.id))
        } else {
            alarms(c).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation(c, r.id))
        }
    }

    fun cancel(c: Context, id: String) = alarms(c).cancel(operation(c, id))

    fun rescheduleAll(c: Context) {
        Store.load(c)
        Store.routines.value.forEach { schedule(c, it) }
    }
}
