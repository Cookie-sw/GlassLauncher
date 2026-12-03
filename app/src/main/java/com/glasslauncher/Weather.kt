package com.glasslauncher

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WeatherInfo(val temp: Int, val code: Int, val isDay: Boolean)

object Weather {
    // Новосибирск
    private const val URL_STR =
        "https://api.open-meteo.com/v1/forecast?latitude=55.0415&longitude=82.9346" +
            "&current=temperature_2m,weather_code,is_day&timezone=auto"

    fun fetch(): WeatherInfo? {
        return try {
            val c = URL(URL_STR).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            val text = c.inputStream.bufferedReader().use { it.readText() }
            c.disconnect()
            val cur = JSONObject(text).getJSONObject("current")
            WeatherInfo(
                Math.round(cur.getDouble("temperature_2m")).toInt(),
                cur.getInt("weather_code"),
                cur.getInt("is_day") == 1
            )
        } catch (e: Exception) {
            null
        }
    }

    fun emoji(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "☀️" else "🌙"
        1, 2 -> if (isDay) "🌤️" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        in 51..57 -> "🌦️"
        in 61..67 -> "🌧️"
        in 80..82 -> "🌧️"
        in 71..77 -> "❄️"
        85, 86 -> "❄️"
        in 95..99 -> "⛈️"
        else -> "🌡️"
    }

    fun tempText(t: Int): String = if (t > 0) "+$t°" else "$t°"
}
