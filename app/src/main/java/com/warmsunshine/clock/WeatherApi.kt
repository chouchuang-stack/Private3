package com.warmsunshine.clock

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

 data class WeatherResult(val description: String, val current: Int, val max: Int, val min: Int, val humidity: Int, val wind: Int)

object WeatherApi {
    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 10000; c.setRequestProperty("User-Agent", "WarmSunshineClock/1.0")
        return try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }
    fun geocode(city: String): Pair<Double, Double> {
        val q = URLEncoder.encode(city, "UTF-8")
        val json = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=zh&format=json"))
        val results = json.optJSONArray("results") ?: throw Exception("找不到该城市")
        if (results.length() == 0) throw Exception("找不到该城市")
        val first = results.getJSONObject(0)
        return first.getDouble("latitude") to first.getDouble("longitude")
    }
    fun fetch(lat: Double, lon: Double): WeatherResult {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto"
        val j = JSONObject(get(url))
        val current = j.getJSONObject("current")
        val daily = j.getJSONObject("daily")
        val code = current.getInt("weather_code")
        return WeatherResult(description(code), current.getDouble("temperature_2m").toInt(),
            daily.getJSONArray("temperature_2m_max").getDouble(0).toInt(),
            daily.getJSONArray("temperature_2m_min").getDouble(0).toInt(),
            current.optInt("relative_humidity_2m"), current.optDouble("wind_speed_10m").toInt())
    }
    fun description(code: Int): String = when (code) {
        0 -> "晴朗"; 1 -> "大致晴朗"; 2 -> "局部多云"; 3 -> "阴天"
        45, 48 -> "有雾"; 51, 53, 55 -> "毛毛雨"; 56, 57 -> "冻毛毛雨"
        61, 63, 65 -> "小雨/中雨/大雨"; 66, 67 -> "冻雨"; 71, 73, 75, 77 -> "降雪"
        80, 81, 82 -> "阵雨"; 85, 86 -> "阵雪"; 95, 96, 99 -> "雷雨"
        else -> "天气情况未知"
    }
}
