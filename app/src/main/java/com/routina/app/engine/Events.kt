package com.routina.app.engine

import android.content.Context
import android.os.SystemClock
import com.routina.app.core.Cooldown
import com.routina.app.core.Routine
import com.routina.app.core.Store
import com.routina.app.core.TriggerType

/** The single path from "something happened" to running the matching routines. */
object Events {
    val cooldown = Cooldown(15_000)

    fun fire(context: Context, type: TriggerType, matches: (Routine) -> Boolean = { true }) {
        Store.load(context)
        Store.routines.value
            .filter { it.enabled && it.trigger == type && matches(it) }
            .forEach {
                if (cooldown.tryStart(it.id, SystemClock.elapsedRealtime())) {
                    RunnerService.start(context, it.id, manual = false)
                }
            }
    }
}
