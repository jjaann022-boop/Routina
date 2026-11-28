package com.routina.app.engine

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.routina.app.core.Store
import com.routina.app.core.TriggerType

/**
 * Reads the screen only while a routine step asks it to tap a button.
 * It also listens for the charger, since it is a long lived component.
 */
class AutomationService : AccessibilityService() {
    private val power = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val type = when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> TriggerType.CHARGER_ON
                Intent.ACTION_POWER_DISCONNECTED -> TriggerType.CHARGER_OFF
                else -> return
            }
            Store.load(context)
            Store.routines.value
                .filter { it.enabled && it.trigger == type }
                .forEach { RunnerService.start(context, it.id) }
        }
    }

    override fun onServiceConnected() {
        instance = this
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, power, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) {
            instance = null
            runCatching { unregisterReceiver(power) }
        }
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    /**
     * Taps the first element whose text equals one of [labels], only inside [inPackage]
     * when given. Exact matching avoids hitting "Uninstall" while looking for "Install".
     */
    fun tap(labels: List<String>, inPackage: String?): Boolean {
        val root = rootInActiveWindow ?: return false
        val owner = root.packageName?.toString()
        if (inPackage != null && owner != inPackage) return false
        val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val texts = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
            if (node.isVisibleToUser && texts.any { t -> labels.any { it.equals(t.trim(), true) } }) {
                var target: AccessibilityNodeInfo? = node
                while (target != null && !target.isClickable) target = target.parent
                if (target != null && target.isEnabled &&
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                ) return true
            }
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        return false
    }

    companion object {
        @Volatile
        var instance: AutomationService? = null
            private set
    }
}
