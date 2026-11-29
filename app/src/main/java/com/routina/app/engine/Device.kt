package com.routina.app.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import com.routina.app.core.DeviceState
import java.time.LocalDateTime

object Device {
    fun batteryPercent(intent: Intent): Int? {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        return if (level >= 0 && scale > 0) level * 100 / scale else null
    }

    fun isWifi(c: Context): Boolean {
        val manager = c.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun state(c: Context): DeviceState {
        val battery = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val audio = c.getSystemService(AudioManager::class.java)
        val power = c.getSystemService(PowerManager::class.java)
        val headphoneTypes = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
        )
        val now = LocalDateTime.now()
        return DeviceState(
            minuteOfDay = now.hour * 60 + now.minute,
            isoDay = now.dayOfWeek.value,
            battery = battery?.let { batteryPercent(it) } ?: 0,
            charging = (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0,
            wifi = isWifi(c),
            headphones = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in headphoneTypes },
            screenOn = power.isInteractive,
            musicPlaying = audio.isMusicActive,
            airplane = Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1,
            powerSave = power.isPowerSaveMode
        )
    }
}
