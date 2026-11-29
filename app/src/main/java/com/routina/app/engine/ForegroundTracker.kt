package com.routina.app.engine

import android.content.Context
import android.content.Intent
import android.view.inputmethod.InputMethodManager
import com.routina.app.core.TriggerType

/** Turns window changes into "app opened" and "app closed" events. */
class ForegroundTracker(private val context: Context) {
    private var current: String? = null
    private val known = mutableMapOf<String, Boolean>()

    fun onWindow(pkg: String) {
        if (pkg == current || !isApp(pkg)) return
        val previous = current
        current = pkg
        if (previous == null) return
        Events.fire(context, TriggerType.APP_CLOSED) { it.triggerValue == previous }
        Events.fire(context, TriggerType.APP_OPENED) { it.triggerValue == pkg }
    }

    /** Ignores keyboards, system dialogs and the notification shade. */
    private fun isApp(pkg: String): Boolean {
        val keyboards = context.getSystemService(InputMethodManager::class.java)
            .enabledInputMethodList.map { it.packageName }
        if (pkg == "com.android.systemui" || pkg in keyboards) return false
        known[pkg]?.let { return it }
        val manager = context.packageManager
        val home = manager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
        )?.activityInfo?.packageName
        val result = pkg == home || manager.getLaunchIntentForPackage(pkg) != null
        // Only remember positives, since an app can be installed later.
        if (result) known[pkg] = true
        return result
    }
}
