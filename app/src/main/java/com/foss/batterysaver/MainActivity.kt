package com.foss.batterysaver

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.foss.batterysaver.databinding.ActivityMainBinding
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("BatterySaverPrefs", Context.MODE_PRIVATE)

        updateUITimeLabels()
        binding.swEnable.isChecked = prefs.getBoolean("enabled", false)
        binding.swWifi.isChecked = prefs.getBoolean("wifi_enabled", false)
        binding.swAirplane.isChecked = prefs.getBoolean("airplane_enabled", false)

        binding.swEnable.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("enabled", isChecked).apply()
            SchedulerUtils.rescheduleAlarms(this)
            updateStatus()
        }

        // Nuevo listener para Wi-Fi
        binding.swWifi.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("wifi_enabled", isChecked).apply()
            updateStatus()
            // No necesitamos reprogramar alarmas, el Receiver leerá este valor en tiempo real
        }

        binding.swAirplane.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("airplane_enabled", isChecked).apply()
            updateStatus()
        }

        binding.tvStartTime.setOnClickListener { showTimePicker("start") }
        binding.tvEndTime.setOnClickListener { showTimePicker("end") }

        Thread { RootUtils.executeRootCommand("echo check") }.start()
        updateStatus()
    }

    private fun showTimePicker(type: String) {
        val hourKey = "${type}_hour"
        val minKey = "${type}_minute"
        val defaultHour = if(type == "start") 23 else 7
        val currentHour = prefs.getInt(hourKey, defaultHour)
        val currentMin = prefs.getInt(minKey, 0)

        TimePickerDialog(this, { _, hourOfDay, minute ->
            prefs.edit().putInt(hourKey, hourOfDay).putInt(minKey, minute).apply()
            updateUITimeLabels()
            SchedulerUtils.rescheduleAlarms(this)
        }, currentHour, currentMin, true).show()
    }

    private fun updateUITimeLabels() {
        val startH = prefs.getInt("start_hour", 23)
        val startM = prefs.getInt("start_minute", 0)
        val endH = prefs.getInt("end_hour", 7)
        val endM = prefs.getInt("end_minute", 0)
        binding.tvStartTime.text = String.format("%02d:%02d", startH, startM)
        binding.tvEndTime.text = String.format("%02d:%02d", endH, endM)
    }

    private fun updateStatus() {
        val wifiText = if (binding.swWifi.isChecked) "+Wifi" else ""
        val planeText = if (binding.swAirplane.isChecked) "+Airplane" else ""
        if (binding.swEnable.isChecked) {
            binding.tvStatus.text = "Active $wifiText $planeText"
        } else {
            binding.tvStatus.text = "Disabled"
        }
    }
}

object SchedulerUtils {
    fun rescheduleAlarms(context: Context) {
        val prefs = context.getSharedPreferences("BatterySaverPrefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("enabled", false)
        
        // Cancelamos siempre primero para limpiar
        cancelAlarm(context, AlarmReceiver.ACTION_Start, 101)
        cancelAlarm(context, AlarmReceiver.ACTION_Stop, 102)

        if (isEnabled) {
            val startHour = prefs.getInt("start_hour", 23)
            val startMin = prefs.getInt("start_minute", 0)
            val endHour = prefs.getInt("end_hour", 7)
            val endMin = prefs.getInt("end_minute", 0)

            scheduleAlarm(context, startHour, startMin, AlarmReceiver.ACTION_Start, 101)
            scheduleAlarm(context, endHour, endMin, AlarmReceiver.ACTION_Stop, 102)
        }
    }

    private fun scheduleAlarm(context: Context, hour: Int, minute: Int, action: String, reqCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }
        val intent = Intent(context, AlarmReceiver::class.java).apply { this.action = action }
        val pendingIntent = PendingIntent.getBroadcast(context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
    }

    private fun cancelAlarm(context: Context, action: String, reqCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply { this.action = action }
        val pendingIntent = PendingIntent.getBroadcast(context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pendingIntent)
    }
}
