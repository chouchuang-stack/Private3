package com.warmsunshine.clock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    private const val REQUEST = 4107
    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(context))
    }
    fun schedule(context: Context) {
        val p = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
        if (!p.getBoolean("enabled", false)) { cancel(context); return }
        scheduleNext(context)
    }
    fun scheduleNext(context: Context) {
        val p = context.getSharedPreferences("clock", Context.MODE_PRIVATE)
        if (!p.getBoolean("enabled", false)) return
        val hour = p.getInt("hour", 7); val minute = p.getInt("minute", 0)
        val repeat = p.getString("repeat", "每天") ?: "每天"
        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (!candidate.after(now)) candidate.add(Calendar.DAY_OF_YEAR, 1)
        if (repeat == "工作日" || repeat == "周末") {
            var attempts = 0
            while (attempts < 8) {
                val dow = candidate.get(Calendar.DAY_OF_WEEK)
                val weekday = dow != Calendar.SATURDAY && dow != Calendar.SUNDAY
                if ((repeat == "工作日" && weekday) || (repeat == "周末" && !weekday)) break
                candidate.add(Calendar.DAY_OF_YEAR, 1); attempts++
            }
        }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, candidate.timeInMillis, pending(context))
            else am.setExact(AlarmManager.RTC_WAKEUP, candidate.timeInMillis, pending(context))
        } catch (_: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, candidate.timeInMillis, pending(context))
        }
        p.edit().putLong("next_alarm", candidate.timeInMillis).apply()
    }

    fun scheduleSnooze(context: Context) {
        val intent = Intent(context, SnoozeReceiver::class.java)
        val pi = PendingIntent.getBroadcast(context, 4108, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val trigger = System.currentTimeMillis() + 10 * 60 * 1000L
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            else am.setExact(AlarmManager.RTC_WAKEUP, trigger, pi)
        } catch (_: SecurityException) { am.set(AlarmManager.RTC_WAKEUP, trigger, pi) }
    }

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
