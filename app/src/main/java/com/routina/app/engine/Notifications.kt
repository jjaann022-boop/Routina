package com.routina.app.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.routina.app.MainActivity
import com.routina.app.R
import com.routina.app.core.tr

object Notifications {
    private const val RUNNING = "running"
    private const val ALERTS = "alerts"

    private fun manager(c: Context) = c.getSystemService(NotificationManager::class.java)

    private fun channels(c: Context) {
        manager(c).createNotificationChannel(
            NotificationChannel(RUNNING, tr("Running routines", "تنفيذ الروتينات"), NotificationManager.IMPORTANCE_LOW)
        )
        manager(c).createNotificationChannel(
            NotificationChannel(ALERTS, tr("Alerts", "التنبيهات"), NotificationManager.IMPORTANCE_HIGH)
        )
    }

    private fun open(c: Context, intent: Intent, code: Int) = PendingIntent.getActivity(
        c, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun running(c: Context, text: String): Notification {
        channels(c)
        val stop = PendingIntent.getService(
            c, 1, Intent(c, RunnerService::class.java).setAction(RunnerService.STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(c, RUNNING)
            .setSmallIcon(R.drawable.ic_bolt)
            .setContentTitle(tr("Routina", "روتينا"))
            .setContentText(text)
            .setOngoing(true)
            .addAction(0, tr("Stop", "إيقاف"), stop)
            .build()
    }

    fun update(c: Context, text: String) = manager(c).notify(RunnerService.ID, running(c, text))

    fun alert(c: Context, title: String, text: String, tapIntent: Intent? = null) {
        channels(c)
        val id = (title + text).hashCode()
        val intent = tapIntent ?: Intent(c, MainActivity::class.java)
        manager(c).notify(
            id,
            NotificationCompat.Builder(c, ALERTS)
                .setSmallIcon(R.drawable.ic_bolt)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open(c, intent, id))
                .setAutoCancel(true)
                .build()
        )
    }
}
