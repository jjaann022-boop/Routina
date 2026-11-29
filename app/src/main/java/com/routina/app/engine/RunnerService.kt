package com.routina.app.engine

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.routina.app.core.Rules
import com.routina.app.core.Store
import com.routina.app.core.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Runs routines one at a time in the foreground, with a stop button. */
class RunnerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutex = Mutex()
    private var pending = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, ID, Notifications.running(this, tr("Running", "جارٍ التنفيذ")), type)
        val routine = intent?.getStringExtra(EXTRA_ID)?.let { Store.get(this, it) }
        if (routine == null) {
            if (pending == 0) stopSelf()
            return START_NOT_STICKY
        }
        val manual = intent.getBooleanExtra(EXTRA_MANUAL, true)
        pending++
        scope.launch {
            mutex.withLock {
                val lock = getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "routina:run")
                lock.acquire(60 * 60 * 1000L)
                try {
                    // "Run now" skips conditions; triggers have to satisfy all of them.
                    val unmet = if (manual) false else {
                        val state = Device.state(this@RunnerService)
                        !routine.conditions.all { Rules.holds(it, state) }
                    }
                    if (unmet) {
                        record("⏭ ${routine.name}: ${tr("conditions not met", "الشروط غير محققة")}")
                    } else {
                        Executor(this@RunnerService).run(routine) {
                            Notifications.update(this@RunnerService, it)
                        }
                        record("✅ ${routine.name}")
                    }
                } catch (e: CancellationException) {
                    record("⏹ ${routine.name}: ${tr("stopped", "تم الإيقاف")}")
                    throw e
                } catch (e: Exception) {
                    val reason = e.message ?: tr("Unknown error", "خطأ غير معروف")
                    record("⚠️ ${routine.name}: $reason")
                    Notifications.alert(this@RunnerService, tr("Could not finish ", "تعذّر إكمال ") + routine.name, reason)
                } finally {
                    if (lock.isHeld) lock.release()
                    Events.cooldown.finish(routine.id, SystemClock.elapsedRealtime())
                }
            }
            if (--pending == 0) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun record(text: String) {
        val time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
        Store.addLog(this, "$time  $text")
    }

    override fun onDestroy() {
        scope.cancel()
        // Queued routines that never started must not stay marked as busy.
        Events.cooldown.reset()
        super.onDestroy()
    }

    companion object {
        const val ID = 7
        const val STOP = "com.routina.app.STOP"
        private const val EXTRA_ID = "routine"

        private const val EXTRA_MANUAL = "manual"

        fun start(c: Context, routineId: String, manual: Boolean = true) {
            runCatching {
                ContextCompat.startForegroundService(
                    c, Intent(c, RunnerService::class.java)
                        .putExtra(EXTRA_ID, routineId)
                        .putExtra(EXTRA_MANUAL, manual)
                )
            }.onFailure {
                Events.cooldown.finish(routineId, SystemClock.elapsedRealtime())
                Store.addLog(c, "⚠️ " + tr("Android blocked the background start", "منع النظام تشغيل الروتين في الخلفية"))
            }
        }
    }
}
