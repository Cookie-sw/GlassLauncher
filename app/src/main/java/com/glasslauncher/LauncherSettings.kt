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

    var wallpaperVersion by mutableIntStateOf(0)
        private set

    fun updateTheme(v: ThemeStyle) { theme = v; sp.edit().putString("theme", v.name).apply() }
    fun updateBlur(v: Int) { blur = v.coerceIn(1, 12); sp.edit().putInt("blur", blur).apply() }
    fun updateOpacity(v: Int) { opacity = v.coerceIn(0, 60); sp.edit().putInt("opacity", opacity).apply() }
    fun updateRadius(v: Int) { radius = v.coerceIn(4, 40); sp.edit().putInt("radius", radius).apply() }
    fun updateAccent(v: Int) { accent = v.coerceIn(0, AccentColors.size - 1); sp.edit().putInt("accent", accent).apply() }
    fun updateColumns(v: Int) { columns = v.coerceIn(3, 8); sp.edit().putInt("columns", columns).apply() }
    fun bumpWallpaper() { wallpaperVersion++ }
}
