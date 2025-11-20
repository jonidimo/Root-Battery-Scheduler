package com.foss.batterysaver

import android.util.Log

object RootUtils {
    private const val TAG = "RootUtils"

    fun executeRootCommand(command: String): Boolean {
        return try {
            Log.d(TAG, "Executing: $command")
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "Root execution error", e)
            false
        }
    }

    fun setBatterySaver(enable: Boolean) {
        // MÉTODO MEJORADO PARA ANDROID 11+
        // Usamos 'cmd power set-mode' que fuerza al servicio, no solo la base de datos
        val mode = if (enable) "1" else "0"
        
        // 1. Intentar comando directo al Power Manager (Más efectivo en LineageOS)
        executeRootCommand("cmd power set-mode $mode")
        
        // 2. Respaldo: Cambiar settings global
        executeRootCommand("settings put global low_power_mode $mode")
        
        // 3. Respaldo extra: Intentar deshabilitar animaciones si se activa
        if (enable) {
             executeRootCommand("settings put global window_animation_scale 0.0")
             executeRootCommand("settings put global transition_animation_scale 0.0")
             executeRootCommand("settings put global animator_duration_scale 0.0")
        } else {
             executeRootCommand("settings put global window_animation_scale 1.0")
             executeRootCommand("settings put global transition_animation_scale 1.0")
             executeRootCommand("settings put global animator_duration_scale 1.0")
        }
    }

    fun setWifi(enable: Boolean) {
        // 'svc wifi' funciona perfecto con Root en Android 11
        val cmd = if (enable) "enable" else "disable"
        executeRootCommand("svc wifi $cmd")
    }

    fun setAirplaneMode(enable: Boolean) {
        val value = if (enable) "1" else "0"
        // 1. Cambiar la configuración global
        executeRootCommand("settings put global airplane_mode_on $value")
        // 2. Enviar el broadcast para que el sistema se entere (Crucial en Android 11)
        executeRootCommand("am broadcast -a android.intent.action.AIRPLANE_MODE --ez state $enable")
    }
}
