package com.foss.batterysaver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_Start = "com.foss.batterysaver.ACTION_START"
        const val ACTION_Stop = "com.foss.batterysaver.ACTION_STOP"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("AlarmReceiver", "Received: ${intent.action}")
        val prefs = context.getSharedPreferences("BatterySaverPrefs", Context.MODE_PRIVATE)
        val controlWifi = prefs.getBoolean("wifi_enabled", false)

        when (intent.action) {
            ACTION_Start -> {
                val charging = isCharging(context)

                // 1. Always handle Airplane/WiFi (safe to do while charging)
                if (controlWifi) RootUtils.setWifi(false)
                if (prefs.getBoolean("airplane_enabled", false)) RootUtils.setAirplaneMode(true)

                // 2. Only handle Battery Saver if NOT charging to prevent system conflict/crash
                if (!charging) {
                    RootUtils.setBatterySaver(true)
                } else {
                    Log.w("AlarmReceiver", "Device is charging. Skipping Battery Saver to prevent crash.")
                }
            }
            ACTION_Stop -> {
                // Hora de fin: Ahorro OFF, WiFi ON
                RootUtils.setBatterySaver(false)
                if (controlWifi) RootUtils.setWifi(true)
                if (prefs.getBoolean("airplane_enabled", false)) RootUtils.setAirplaneMode(false)
            }
        }
    }

    private fun isCharging(context: Context): Boolean {
        val intent = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val plugged = intent?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        return plugged == android.os.BatteryManager.BATTERY_PLUGGED_AC || 
               plugged == android.os.BatteryManager.BATTERY_PLUGGED_USB || 
               plugged == android.os.BatteryManager.BATTERY_PLUGGED_WIRELESS
    }
}
