package com.warmsunshine.clock

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.icu.util.ChineseCalendar
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("clock", MODE_PRIVATE) }
    private lateinit var timeText: TextView
    private lateinit var dateText: TextView
    private lateinit var lunarText: TextView
    private lateinit var weatherText: TextView
    private lateinit var alarmText: TextView
    private lateinit var repeatButton: Button
    private lateinit var enableButton: Button
    private var alarmHour = 7
    private var alarmMinute = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        alarmHour = prefs.getInt("hour", 7)
        alarmMinute = prefs.getInt("minute", 0)
        buildScreen()
        requestRuntimePermissions()
        updateClockAndLunar()
        refreshWeather()
        updateAlarmLabel()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 26, 24, 24)
            setBackgroundColor(0xFFF5EEE5.toInt())
        }
        val title = TextView(this).apply {
            text = "暖阳天气时钟  ☀"
            textSize = 23f; setTextColor(0xFF76543E.toInt()); gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())
        timeText = TextView(this).apply {
            textSize = 58f; gravity = Gravity.CENTER; setTextColor(0xFF5E493B.toInt())
            setPadding(0, 24, 0, 0)
        }
        root.addView(timeText, matchWrap())
        dateText = label(18f); root.addView(dateText, matchWrap())
        lunarText = label(16f); root.addView(lunarText, matchWrap())
        val weatherCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(18, 20, 18, 20); setBackgroundColor(0xFFFFFAF4.toInt())
        }
        weatherText = TextView(this).apply {
            text = "正在获取天气…"; textSize = 17f; gravity = Gravity.CENTER
            setTextColor(0xFF76543E.toInt())
        }
        weatherCard.addView(weatherText, matchWrap())
        val locationLabel = TextView(this).apply {
            text = "定位：GPS 自动定位（可手动设置城市）"; textSize = 12f
            setTextColor(0xFF987D68.toInt()); gravity = Gravity.CENTER; setPadding(0, 10, 0, 0)
        }
        weatherCard.addView(locationLabel, matchWrap())
        val cardParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 22; bottomMargin = 18 }
        root.addView(weatherCard, cardParams)
        alarmText = label(18f); root.addView(alarmText, matchWrap())
        val choose = button("设置闹钟时间") { showTimePicker() }
        root.addView(choose, buttonParams())
        repeatButton = button("重复方式：${prefs.getString("repeat", "每天")}") { chooseRepeat(repeatButton) }
        root.addView(repeatButton, buttonParams())
        enableButton = button(if (prefs.getBoolean("enabled", false)) "关闭闹钟" else "开启闹钟") {
            val turnOn = !prefs.getBoolean("enabled", false)
            prefs.edit().putBoolean("enabled", turnOn).apply()
            if (turnOn) AlarmScheduler.schedule(this) else AlarmScheduler.cancel(this)
            enableButton.text = if (turnOn) "关闭闹钟" else "开启闹钟"
            updateAlarmLabel()
        }
        root.addView(enableButton, buttonParams())
        root.addView(button("手动设置城市") { manualCityDialog() }, buttonParams())
        root.addView(button("立即测试语音播报") {
            SpeechService.start(this, true)
        }, buttonParams())
        root.addView(button("刷新天气 / GPS 定位") { refreshWeather() }, buttonParams())
        val note = TextView(this).apply {
            text = "提示：天气更新需要网络；语音使用手机系统 TTS。请允许定位、通知和精确闹钟权限，并将本应用加入电池优化白名单，以提高锁屏播报可靠性。"
            textSize = 12f; setTextColor(0xFF9A826E.toInt()); setPadding(4, 16, 4, 0)
        }
        root.addView(note, matchWrap())
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun label(size: Float) = TextView(this).apply {
        textSize = size; gravity = Gravity.CENTER; setTextColor(0xFF76543E.toInt()); setPadding(0, 5, 0, 5)
    }
    private fun button(textValue: String, action: () -> Unit) = Button(this).apply {
        text = textValue; isAllCaps = false; setTextColor(0xFF674A37.toInt())
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE8D8C7.toInt()))
        setOnClickListener { action() }
    }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun buttonParams() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 5; bottomMargin = 5 }

    private fun updateClockAndLunar() {
        val now = Date()
        timeText.text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now)
        dateText.text = SimpleDateFormat("yyyy年MM月dd日  EEEE", Locale.CHINA).format(now)
        val cc = ChineseCalendar().apply { time = now }
        val months = arrayOf("正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "腊月")
        val days = arrayOf("初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十", "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十", "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十")
        val month = (cc.get(ChineseCalendar.MONTH) % 12).coerceIn(0, 11)
        val day = (cc.get(ChineseCalendar.DAY_OF_MONTH) - 1).coerceIn(0, 29)
        lunarText.text = "农历${months[month]}${days[day]}"
        timeText.postDelayed({ updateClockAndLunar() }, 1000)
    }

    private fun showTimePicker() {
        TimePickerDialog(this, { _, h, m ->
            alarmHour = h; alarmMinute = m
            prefs.edit().putInt("hour", h).putInt("minute", m).apply()
            if (prefs.getBoolean("enabled", false)) AlarmScheduler.schedule(this)
            updateAlarmLabel()
        }, alarmHour, alarmMinute, true).show()
    }

    private fun chooseRepeat(anchor: Button) {
        val options = arrayOf("每天", "工作日", "周末", "仅一次")
        AlertDialog.Builder(this).setTitle("选择重复方式")
            .setSingleChoiceItems(options, options.indexOf(prefs.getString("repeat", "每天"))) { dialog, which ->
                prefs.edit().putString("repeat", options[which]).apply()
                anchor.text = "重复方式：${options[which]}"
                if (prefs.getBoolean("enabled", false)) AlarmScheduler.schedule(this)
                dialog.dismiss()
            }.setNegativeButton("取消", null).show()
    }

    private fun updateAlarmLabel() {
        val enabled = prefs.getBoolean("enabled", false)
        alarmText.text = "闹钟：%02d:%02d  ·  %s  ·  %s".format(alarmHour, alarmMinute,
            prefs.getString("repeat", "每天"), if (enabled) "已开启" else "已关闭")
    }

    private fun manualCityDialog() {
        val input = EditText(this).apply { hint = "输入城市，例如 Singapore / 新加坡"; setText(prefs.getString("city", "")) }
        AlertDialog.Builder(this).setTitle("手动设置城市").setView(input)
            .setPositiveButton("保存") { _, _ ->
                prefs.edit().putString("city", input.text.toString().trim()).putBoolean("manual", true).apply()
                refreshWeather()
            }.setNeutralButton("恢复 GPS") { _, _ ->
                prefs.edit().putBoolean("manual", false).remove("city").apply(); refreshWeather()
            }.setNegativeButton("取消", null).show()
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.POST_NOTIFICATIONS)
        if (needed.isNotEmpty()) ActivityCompat.requestPermissions(this, needed.toTypedArray(), 100)
        if (Build.VERSION.SDK_INT >= 31) {
            val am = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
        }
    }

    private fun refreshWeather() {
        weatherText.text = "正在获取天气…"
        Thread {
            try {
                val city = if (prefs.getBoolean("manual", false)) prefs.getString("city", "Singapore") ?: "Singapore" else {
                    val loc = currentLocation()
                    if (loc != null) {
                        try { Geocoder(this, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()?.locality ?: "当前位置" }
                        catch (_: Exception) { "当前位置" }
                    } else "GPS 定位中"
                }
                val coords = if (prefs.getBoolean("manual", false)) WeatherApi.geocode(city) else currentLocation()?.let { it.latitude to it.longitude }
                if (coords == null) throw Exception("暂时无法取得位置，请检查 GPS 权限或手动设置城市")
                val w = WeatherApi.fetch(coords.first, coords.second)
                prefs.edit().putString("last_city", city).putFloat("lat", coords.first.toFloat()).putFloat("lon", coords.second.toFloat()).apply()
                runOnUiThread { weatherText.text = "$city\n${w.description}  ${w.current}°C\n最高 ${w.max}°C   最低 ${w.min}°C\n湿度 ${w.humidity}% · 风速 ${w.wind} km/h" }
            } catch (e: Exception) { runOnUiThread { weatherText.text = "天气暂不可用\n${e.message ?: "请检查网络后重试"}" } }
        }.start()
    }

    private fun currentLocation(): Location? {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        return try { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { null }
    }
}
