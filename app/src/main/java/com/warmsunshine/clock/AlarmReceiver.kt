package com.warmsunshine.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
        SpeechService.start(context, false)
        if (prefs.getString("repeat", "每天") == "仅一次") {
            prefs.edit().putBoolean("enabled", false).apply()
        } else {
            AlarmScheduler.scheduleNext(context)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val p = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
        if (p.getBoolean("enabled", false)) AlarmScheduler.schedule(context)
    }
}


class SnoozeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        SpeechService.start(context, false)
    }
}
