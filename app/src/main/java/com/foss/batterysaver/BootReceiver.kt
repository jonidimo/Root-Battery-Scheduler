package com.foss.batterysaver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || 
            intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            
            Log.d("BootReceiver", "Device booted, rescheduling alarms...")
            
            // We launch a logic check. Since we can't easily access the Activity methods,
            // we recreate the scheduling logic here or in a shared object.
            // For cleanliness, we'll use the SchedulerUtils object (defined below).
            SchedulerUtils.rescheduleAlarms(context)
        }
    }
}
