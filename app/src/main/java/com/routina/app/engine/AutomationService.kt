package com.routina.app.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Reads the screen only while a routine step needs it. For triggers it also notes
 * which app is in front, and hosts the system event monitor.
 */
class AutomationService : AccessibilityService() {
    private var monitor: EventMonitor? = null
    private val tracker by lazy { ForegroundTracker(this) }

    override fun onServiceConnected() {
        instance = this
        monitor?.stop()
        monitor = EventMonitor(this).also { it.start() }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) {
            instance = null
            monitor?.stop()
            monitor = null
        }
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.packageName?.toString()?.let { tracker.onWindow(it) }
        }
    }

    override fun onInterrupt() = Unit

    /** True when any visible element contains [text]. */
    fun hasText(text: String, inPackage: String?): Boolean =
        find(inPackage) { node ->
            node.isVisibleToUser && listOfNotNull(node.text, node.contentDescription)
                .any { it.toString().contains(text, true) }
        } != null

    /** Writes into the focused input field, falling back to the first editable one. */
    fun type(text: String, inPackage: String?): Boolean {
        val field = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?.takeIf { it.isEditable && (inPackage == null || it.packageName?.toString() == inPackage) }
            ?: find(inPackage) { it.isEditable && it.isVisibleToUser }
            ?: return false
        val arguments = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    /** [direction] is the way the finger moves: up, down, left or right. */
    fun swipe(direction: String): Boolean {
        val screen = resources.displayMetrics
        val x = screen.widthPixels / 2f
        val y = screen.heightPixels / 2f
        val dx = screen.widthPixels * 0.35f
        val dy = screen.heightPixels * 0.25f
        val (from, to) = when (direction) {
            "down" -> (x to y - dy) to (x to y + dy)
            "left" -> (x + dx to y) to (x - dx to y)
            "right" -> (x - dx to y) to (x + dx to y)
            else -> (x to y + dy) to (x to y - dy)
        }
        val path = Path().apply {
            moveTo(from.first, from.second)
            lineTo(to.first, to.second)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 350))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun find(inPackage: String?, match: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        if (inPackage != null && root.packageName?.toString() != inPackage) return null
        val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (match(node)) return node
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        return null
    }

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
