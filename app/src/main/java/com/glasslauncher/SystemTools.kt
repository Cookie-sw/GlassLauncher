package com.glasslauncher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

fun toast(ctx: Context, text: String) {
    Toast.makeText(ctx, text, Toast.LENGTH_LONG).show()
}

object SystemTools {
    const val GRANT_CMD =
        "adb shell pm grant com.glasslauncher.tv android.permission.WRITE_SECURE_SETTINGS"

    val shortcuts: List<Pair<String, String>> = listOf(
        "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
        "Сеть" to Settings.ACTION_WIRELESS_SETTINGS,
        "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
        "Экран" to Settings.ACTION_DISPLAY_SETTINGS,
        "Звук" to Settings.ACTION_SOUND_SETTINGS,
        "Приложения" to Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS,
        "Память" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        "Дата и время" to Settings.ACTION_DATE_SETTINGS,
        "Язык" to Settings.ACTION_LOCALE_SETTINGS,
        "Клавиатура" to Settings.ACTION_INPUT_METHOD_SETTINGS,
        "Спец. возможности" to Settings.ACTION_ACCESSIBILITY_SETTINGS,
        "Для разработчиков" to Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
        "Об устройстве" to Settings.ACTION_DEVICE_INFO_SETTINGS,
        "Лаунчер по умолчанию" to Settings.ACTION_HOME_SETTINGS
    )

    fun open(ctx: Context, action: String): Boolean = try {
        ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }

    fun canWriteSecure(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, "android.permission.WRITE_SECURE_SETTINGS") ==
            PackageManager.PERMISSION_GRANTED

    /** Шаг 0..12, один шаг = 0.25x от обычной скорости анимаций. */
    fun getAnimStep(ctx: Context): Int {
        val v = runCatching {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE)
        }.getOrDefault(1f)
        return (v * 4f).roundToInt().coerceIn(0, 12)
    }

    fun setAnimStep(ctx: Context, step: Int): Boolean = try {
        val v = step * 0.25f
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, v)
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, v)
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, v)
        true
    } catch (e: Exception) {
        false
    }

    fun screensaverEnabled(ctx: Context): Boolean =
        Settings.Secure.getInt(ctx.contentResolver, "screensaver_enabled", 0) == 1

    fun setScreensaver(ctx: Context, on: Boolean): Boolean = try {
        Settings.Secure.putInt(ctx.contentResolver, "screensaver_enabled", if (on) 1 else 0)
        true
    } catch (e: Exception) {
        false
    }
}
