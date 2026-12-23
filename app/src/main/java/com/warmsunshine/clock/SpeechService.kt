package com.warmsunshine.clock

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import android.icu.util.ChineseCalendar
import java.text.SimpleDateFormat
import java.util.*

class SpeechService : Service(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingText: String? = null
    private var testing = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val snoozeIntent = PendingIntent.getBroadcast(
            this, 4108, Intent(this, SnoozeReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("暖阳天气时钟")
            .setContentText("正在准备天气语音播报 · 可延迟10分钟")
            .addAction(android.R.drawable.ic_media_pause, "10分钟后再响", snoozeIntent)
            .setOngoing(true).build()
        startForeground(NOTIFICATION, notification)
        tts = TextToSpeech(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        testing = intent?.getBooleanExtra("test", false) ?: false
        Thread {
            try {
                val p = getSharedPreferences("clock", MODE_PRIVATE)
                val manual = p.getBoolean("manual", false)
                val city: String
                val coords: Pair<Double, Double>
                if (manual) {
                    city = p.getString("city", "Singapore")?.ifBlank { "Singapore" } ?: "Singapore"
                    coords = WeatherApi.geocode(city)
                } else {
                    val loc = lastLocation()
                    if (loc == null) throw Exception("无法取得GPS位置，请检查定位权限或手动设置城市")
                    coords = loc.latitude to loc.longitude
                    city = try { android.location.Geocoder(this, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()?.locality ?: "当前位置" }
                    catch (_: Exception) { "当前位置" }
                }
                val w = WeatherApi.fetch(coords.first, coords.second)
                p.edit().putFloat("lat", coords.first.toFloat()).putFloat("lon", coords.second.toFloat()).putString("last_city", city).apply()
                val now = Date()
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val greeting = when (hour) { in 5..10 -> "早上好"; in 11..13 -> "中午好"; in 14..17 -> "下午好"; else -> "晚上好" }
                val date = SimpleDateFormat("M月d日，EEEE", Locale.CHINA).format(now)
                val lunar = lunarDate(now)
                val time = SimpleDateFormat("HH点mm分", Locale.CHINA).format(now)
                val text = "$greeting！现在是$time。今天是$date，$lunar。$city今天天气${w.description}，当前气温${w.current}度，最高气温${w.max}度，最低气温${w.min}度，相对湿度${w.humidity}%，风速每小时${w.wind}公里。祝您今天心情愉快！"
                pendingText = text
                if (ready) speakPending()
            } catch (e: Exception) {
                pendingText = "天气播报暂时无法完成。${e.message ?: "请检查网络和定位设置"}。"
                if (ready) speakPending()
            }
        }.start()
        return START_NOT_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.getDefault()) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.SIMPLIFIED_CHINESE)
            }
            tts?.setSpeechRate(0.95f)
            ready = true
            speakPending()
        } else stopSelf()
    }

    private fun speakPending() {
        val text = pendingText ?: return
        pendingText = null
        val params = android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.75f) }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { stopSelf() }
            @Deprecated("Deprecated in Java") override fun onError(utteranceId: String?) { stopSelf() }
            override fun onError(utteranceId: String?, errorCode: Int) { stopSelf() }
        })
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "weather_alarm")
    }

    private fun lastLocation(): android.location.Location? {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        return try { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { null }
    }

    private fun lunarDate(date: Date): String {
        val cc = ChineseCalendar().apply { time = date }
        val months = arrayOf("正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "腊月")
        val days = arrayOf("初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十", "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十", "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十")
        return "农历${months[(cc.get(ChineseCalendar.MONTH) % 12).coerceIn(0, 11)]}${days[(cc.get(ChineseCalendar.DAY_OF_MONTH) - 1).coerceIn(0, 29)]}"
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "天气语音播报", NotificationManager.IMPORTANCE_LOW))
        }
    }
    override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL = "weather_speech"
        private const val NOTIFICATION = 7031
        fun start(context: Context, test: Boolean) {
            val i = Intent(context, SpeechService::class.java).putExtra("test", test)
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            } catch (_: Exception) { }
        }
    }
}
