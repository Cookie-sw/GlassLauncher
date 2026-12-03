package com.glasslauncher

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)
    private val homeSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = LauncherSettings(applicationContext)
        setContent {
            LauncherApp(settings, resumeTick.intValue, homeSignal.intValue)
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Нажали «Домой», пока открыты настройки: возвращаемся на главный экран.
        homeSignal.intValue++
    }
}

@Composable
fun LauncherApp(settings: LauncherSettings, resumeTick: Int, homeSignal: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSettings by remember { mutableStateOf(false) }
    LaunchedEffect(homeSignal) { showSettings = false }

    // --- приложения ---
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    LaunchedEffect(resumeTick) {
        apps = withContext(Dispatchers.IO) { loadApps(ctx) }
    }
    val selfApp = remember { AppInfo("Glass Launcher", ctx.packageName, Intent()) }
    val visible = remember(apps, settings.hidden) { apps.filter { it.pkg !in settings.hidden } }
    val favorites = remember(visible, settings.favorites) {
        val wanted = settings.favorites ?: defaultFavorites(apps, settings.hidden)
        wanted.mapNotNull { p -> visible.firstOrNull { it.pkg == p } }
    }
    val ribbon = remember(favorites) { listOf(selfApp) + favorites }
    val grid = remember(visible) { listOf(selfApp) + visible }

    // --- погода ---
    LaunchedEffect(Unit) {
        while (true) {
            val w = withContext(Dispatchers.IO) { Weather.fetch() }
            if (w != null) settings.updateWeather(w)
            delay(if (w != null) 30 * 60_000L else 5 * 60_000L)
        }
    }

    // --- обои: автосмена по времени суток ---
    var hour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) {
        while (true) {
            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            delay(30_000)
        }
    }
    val wallpaperKey = if (settings.autoWallpaper) {
        if (hour >= 6 && hour < settings.eveningHour) "asset:${settings.dayWallpaper}"
        else "asset:${settings.nightWallpaper}"
    } else {
        settings.wallpaper
    }

    var source by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
    var lum by remember { mutableFloatStateOf(0.3f) }
    LaunchedEffect(wallpaperKey, settings.wallpaperVersion) {
        val bmp = withContext(Dispatchers.Default) {
            WallpaperTools.loadByKey(ctx, wallpaperKey) ?: WallpaperTools.default()
        }
        lum = withContext(Dispatchers.Default) { WallpaperTools.luminance(bmp) }
        source = bmp
        wallpaper = bmp.asImageBitmap()
    }

    var blurred by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(source, settings.blur) {
        val s = source ?: return@LaunchedEffect
        blurred = withContext(Dispatchers.Default) { WallpaperTools.blur(s, settings.blur).asImageBitmap() }
    }

    // --- свой файл с обоями ---
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { WallpaperTools.saveFrom(ctx, uri) }
                if (ok) settings.useFileWallpaper()
                else toast(ctx, "Не удалось прочитать картинку")
            }
        }
    }

    val look = remember(settings.theme, settings.accent, settings.radius, settings.opacity, lum) {
        Look(settings.theme, Color(AccentColors[settings.accent]), settings.radius, settings.opacity, lum)
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val wp = wallpaper
        if (wp != null) {
            if (showSettings) {
                SettingsScreen(
                    settings = settings,
                    look = look,
                    wallpaper = wp,
                    blurred = blurred,
                    apps = apps,
                    onPickFile = {
                        try {
                            picker.launch("image/*")
                        } catch (e: ActivityNotFoundException) {
                            toast(ctx, "Нет файлового менеджера. Установите X-plore или File Commander.")
                        }
                    },
                    onResetFile = {
                        WallpaperTools.reset(ctx)
                        if (settings.wallpaper == "file") settings.updateWallpaper("asset:night_01")
                        settings.bumpWallpaper()
                    },
                    onClose = { showSettings = false }
                )
            } else {
                HomeScreen(
                    settings = settings,
                    look = look,
                    ribbon = ribbon,
                    grid = grid,
                    wallpaper = wp,
                    blurred = blurred,
                    onOpenSettings = { showSettings = true },
                    onLaunch = { app ->
                        if (app.pkg == ctx.packageName) {
                            showSettings = true
                        } else {
                            try {
                                ctx.startActivity(app.intent)
                            } catch (e: Exception) {
                                toast(ctx, "Не удалось запустить ${app.label}")
                            }
                        }
                    }
                )
            }
        }
    }
}
