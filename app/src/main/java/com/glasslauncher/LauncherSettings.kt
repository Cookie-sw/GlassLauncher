package com.glasslauncher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeStyle(val title: String) {
    MD3("Material 3"),
    FLUENT("Fluent"),
    GLASS("Liquid Glass")
}

val AccentColors = listOf(0xFF8AB4F8, 0xFFD0BCFF, 0xFF81C995, 0xFFF28B82, 0xFFFDD663, 0xFF78D9EC)

class LauncherSettings(context: Context) {
    private val sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    var theme by mutableStateOf(
        runCatching { ThemeStyle.valueOf(sp.getString("theme", "GLASS") ?: "GLASS") }
            .getOrDefault(ThemeStyle.GLASS)
    )
        private set

    var blur by mutableIntStateOf(sp.getInt("blur", 6))
        private set

    var opacity by mutableIntStateOf(sp.getInt("opacity", 18))
        private set

    var radius by mutableIntStateOf(sp.getInt("radius", 24))
        private set

    var accent by mutableIntStateOf(sp.getInt("accent", 0))
        private set

    var columns by mutableIntStateOf(sp.getInt("columns", 6))
        private set

    var showWeather by mutableStateOf(sp.getBoolean("showWeather", true))
        private set

    var showGreeting by mutableStateOf(sp.getBoolean("showGreeting", true))
        private set

    var autoWallpaper by mutableStateOf(sp.getBoolean("autoWallpaper", true))
        private set

    /** "asset:night_01", "file" */
    var wallpaper by mutableStateOf(sp.getString("wallpaper", "asset:night_01") ?: "asset:night_01")
        private set

    var dayWallpaper by mutableStateOf(sp.getString("dayWallpaper", "day_01") ?: "day_01")
        private set

    var nightWallpaper by mutableStateOf(sp.getString("nightWallpaper", "night_01") ?: "night_01")
        private set

    var eveningHour by mutableIntStateOf(sp.getInt("eveningHour", 18))
        private set

    var hidden by mutableStateOf(readSet("hidden"))
        private set

    /** null = ещё не выбирали, берутся первые приложения по алфавиту */
    var favorites by mutableStateOf<List<String>?>(
        sp.getString("favorites", null)?.split(",")?.filter { it.isNotEmpty() }
    )
        private set

    var weather by mutableStateOf(loadWeather())
        private set

    var wallpaperVersion by mutableIntStateOf(0)
        private set

    private fun readSet(key: String): Set<String> =
        (sp.getString(key, "") ?: "").split(",").filter { it.isNotEmpty() }.toSet()

    private fun loadWeather(): WeatherInfo? {
        val p = sp.getString("weather", null)?.split("|") ?: return null
        if (p.size != 3) return null
        return try {
            WeatherInfo(p[0].toInt(), p[1].toInt(), p[2] == "1")
        } catch (e: Exception) {
            null
        }
    }

    fun updateTheme(v: ThemeStyle) { theme = v; sp.edit().putString("theme", v.name).apply() }
    fun updateBlur(v: Int) { blur = v.coerceIn(1, 12); sp.edit().putInt("blur", blur).apply() }
    fun updateOpacity(v: Int) { opacity = v.coerceIn(0, 60); sp.edit().putInt("opacity", opacity).apply() }
    fun updateRadius(v: Int) { radius = v.coerceIn(4, 40); sp.edit().putInt("radius", radius).apply() }
    fun updateAccent(v: Int) { accent = v.coerceIn(0, AccentColors.size - 1); sp.edit().putInt("accent", accent).apply() }
    fun updateColumns(v: Int) { columns = v.coerceIn(3, 8); sp.edit().putInt("columns", columns).apply() }
    fun updateShowWeather(v: Boolean) { showWeather = v; sp.edit().putBoolean("showWeather", v).apply() }
    fun updateShowGreeting(v: Boolean) { showGreeting = v; sp.edit().putBoolean("showGreeting", v).apply() }
    fun updateAuto(v: Boolean) { autoWallpaper = v; sp.edit().putBoolean("autoWallpaper", v).apply() }
    fun updateWallpaper(key: String) { wallpaper = key; sp.edit().putString("wallpaper", key).apply() }
    fun updateDay(name: String) { dayWallpaper = name; sp.edit().putString("dayWallpaper", name).apply() }
    fun updateNight(name: String) { nightWallpaper = name; sp.edit().putString("nightWallpaper", name).apply() }
    fun updateEvening(v: Int) { eveningHour = v.coerceIn(16, 22); sp.edit().putInt("eveningHour", eveningHour).apply() }

    fun toggleHidden(pkg: String) {
        hidden = if (pkg in hidden) hidden - pkg else hidden + pkg
        sp.edit().putString("hidden", hidden.joinToString(",")).apply()
    }

    fun toggleFavorite(pkg: String, defaults: List<String>) {
        val cur = favorites ?: defaults
        val next = if (pkg in cur) cur - pkg else cur + pkg
        favorites = next
        sp.edit().putString("favorites", next.joinToString(",")).apply()
    }

    fun updateWeather(w: WeatherInfo) {
        weather = w
        sp.edit().putString("weather", "${w.temp}|${w.code}|${if (w.isDay) 1 else 0}").apply()
    }

    fun useFileWallpaper() {
        updateAuto(false)
        updateWallpaper("file")
        wallpaperVersion++
    }

    fun bumpWallpaper() { wallpaperVersion++ }
}
