package com.routina.app.engine

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.routina.app.core.Rules
import com.routina.app.core.TriggerType

/** Compares incoming notifications with routine filters. Nothing is stored. */
class NotificationWatcher : NotificationListenerService() {
    private var connectedAt = 0L

    override fun onListenerConnected() {
        connectedAt = System.currentTimeMillis()
    }

    override fun onNotificationPosted(item: StatusBarNotification) {
        if (item.packageName == packageName || item.isOngoing) return
        if (item.postTime < connectedAt) return
        val notification = item.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = notification.extras
        val text = listOfNotNull(
            extras.getCharSequence(Notification.EXTRA_TITLE),
            extras.getCharSequence(Notification.EXTRA_TEXT),
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
        ).joinToString(" ")
        Events.fire(this, TriggerType.NOTIFICATION) {
            Rules.notificationMatches(it, item.packageName, text)
        }
    }
}
