package com.glasslauncher

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    LaunchedEffect(resumeTick) {
        apps = withContext(Dispatchers.IO) { loadApps(ctx) }
    }

    var source by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(settings.wallpaperVersion) {
        val bmp = withContext(Dispatchers.Default) { WallpaperTools.load(ctx) ?: WallpaperTools.default() }
        source = bmp
        wallpaper = bmp.asImageBitmap()
    }

    var blurred by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(source, settings.blur) {
        val s = source ?: return@LaunchedEffect
        blurred = withContext(Dispatchers.Default) { WallpaperTools.blur(s, settings.blur).asImageBitmap() }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { WallpaperTools.saveFrom(ctx, uri) }
                if (ok) settings.bumpWallpaper()
                else Toast.makeText(ctx, "Не удалось прочитать картинку", Toast.LENGTH_LONG).show()
            }
        }
    }

    val look = remember(settings.theme, settings.accent, settings.radius, settings.opacity) {
        Look(settings.theme, Color(AccentColors[settings.accent]), settings.radius, settings.opacity)
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val wp = wallpaper
        if (wp != null) {
            if (showSettings) {
                SettingsScreen(
                    settings = settings,
                    wallpaper = wp,
                    onPickWallpaper = {
                        try {
                            picker.launch("image/*")
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(
                                ctx,
                                "Нет файлового менеджера. Установите X-plore или File Commander.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onResetWallpaper = {
                        WallpaperTools.reset(ctx)
                        settings.bumpWallpaper()
                    },
                    onClose = { showSettings = false }
                )
            } else {
                HomeScreen(
                    settings = settings,
                    look = look,
                    apps = apps,
                    wallpaper = wp,
                    blurred = blurred,
                    onOpenSettings = { showSettings = true },
                    onLaunch = { app ->
                        try {
                            ctx.startActivity(app.intent)
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "Не удалось запустить ${app.label}", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }
}
