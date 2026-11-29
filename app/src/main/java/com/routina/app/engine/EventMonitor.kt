package com.routina.app.engine

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.routina.app.core.Rules
import com.routina.app.core.TriggerType

/** Watches system events while the accessibility service keeps the process alive. */
class EventMonitor(private val context: Context) {
    private var battery: Int? = null
    private var ringer: Int? = null
    private val wifiNetworks = mutableSetOf<Network>()
    private var startedAt = 0L

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> fire(TriggerType.CHARGER_ON)
                Intent.ACTION_POWER_DISCONNECTED -> fire(TriggerType.CHARGER_OFF)
                Intent.ACTION_BATTERY_CHANGED -> onBattery(intent)
                Intent.ACTION_SCREEN_ON -> fire(TriggerType.SCREEN_ON)
                Intent.ACTION_SCREEN_OFF -> fire(TriggerType.SCREEN_OFF)
                Intent.ACTION_USER_PRESENT -> fire(TriggerType.UNLOCKED)
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> fire(
                    if (c.getSystemService(PowerManager::class.java).isPowerSaveMode)
                        TriggerType.POWER_SAVE_ON else TriggerType.POWER_SAVE_OFF
                )
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> fire(
                    if (intent.getBooleanExtra("state", false))
                        TriggerType.AIRPLANE_ON else TriggerType.AIRPLANE_OFF
                )
                AudioManager.RINGER_MODE_CHANGED_ACTION -> onRinger(intent)
                // Registration replays the current value, which is not a new event.
                Intent.ACTION_HEADSET_PLUG -> if (!isInitialStickyBroadcast) fire(
                    if (intent.getIntExtra("state", 0) == 1)
                        TriggerType.HEADPHONES_PLUGGED else TriggerType.HEADPHONES_UNPLUGGED
                )
                BluetoothDevice.ACTION_ACL_CONNECTED -> onBluetooth(TriggerType.BLUETOOTH_CONNECTED, intent)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> onBluetooth(TriggerType.BLUETOOTH_DISCONNECTED, intent)
            }
        }
    }

    private val packages = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return // An update.
            val pkg = intent.data?.schemeSpecificPart ?: return
            Events.fire(context, TriggerType.APP_INSTALLED) {
                it.triggerValue.isBlank() || com.routina.app.core.Schedule.parsePackage(it.triggerValue) == pkg
            }
        }
    }

    private val wifi = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val wasEmpty = wifiNetworks.isEmpty()
            wifiNetworks.add(network)
            // Existing networks are reported right after registering.
            if (wasEmpty && SystemClock.elapsedRealtime() - startedAt > 3000) {
                fire(TriggerType.WIFI_CONNECTED)
            }
        }

        override fun onLost(network: Network) {
            if (wifiNetworks.remove(network) && wifiNetworks.isEmpty()) fire(TriggerType.WIFI_DISCONNECTED)
        }
    }

    fun start() {
        startedAt = SystemClock.elapsedRealtime()
        val filter = IntentFilter().apply {
            listOf(
                Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED,
                Intent.ACTION_BATTERY_CHANGED, Intent.ACTION_SCREEN_ON, Intent.ACTION_SCREEN_OFF,
                Intent.ACTION_USER_PRESENT, PowerManager.ACTION_POWER_SAVE_MODE_CHANGED,
                Intent.ACTION_AIRPLANE_MODE_CHANGED, AudioManager.RINGER_MODE_CHANGED_ACTION,
                Intent.ACTION_HEADSET_PLUG, BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED
            ).forEach { addAction(it) }
        }
        // All are protected system broadcasts. Bluetooth sends from its own process,
        // so the receiver has to be exported to hear it.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        val added = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply { addDataScheme("package") }
        ContextCompat.registerReceiver(context, packages, added, ContextCompat.RECEIVER_EXPORTED)
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        context.getSystemService(ConnectivityManager::class.java)
            .registerNetworkCallback(request, wifi, Handler(Looper.getMainLooper()))
    }

    fun stop() {
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { context.unregisterReceiver(packages) }
        runCatching {
            context.getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(wifi)
        }
        wifiNetworks.clear()
    }

    private fun fire(type: TriggerType) = Events.fire(context, type)

    private fun onBattery(intent: Intent) {
        val current = Device.batteryPercent(intent) ?: return
        val previous = battery
        battery = current
        if (previous == null || previous == current) return
        listOf(TriggerType.BATTERY_BELOW, TriggerType.BATTERY_ABOVE).forEach { type ->
            Events.fire(context, type) {
                val limit = it.triggerValue.toIntOrNull() ?: return@fire false
                Rules.crossed(type, limit, previous, current)
            }
        }
    }

    private fun onRinger(intent: Intent) {
        val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
        val previous = ringer
        ringer = mode
        if (previous == null || previous == mode) return
        fire(
            when (mode) {
                AudioManager.RINGER_MODE_SILENT -> TriggerType.RINGER_SILENT
                AudioManager.RINGER_MODE_VIBRATE -> TriggerType.RINGER_VIBRATE
                else -> TriggerType.RINGER_NORMAL
            }
        )
    }

    @Suppress("DEPRECATION")
    private fun onBluetooth(type: TriggerType, intent: Intent) {
        val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        // Reading the name needs the "nearby devices" permission on Android 12+.
        val name = runCatching { device?.name }.getOrNull().orEmpty()
        Events.fire(context, type) { Rules.textMatches(it.triggerValue, name) }
    }
}
