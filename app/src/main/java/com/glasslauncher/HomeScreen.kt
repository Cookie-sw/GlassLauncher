package com.glasslauncher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed as rowItemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun greetingFor(hour: Int, eveningHour: Int): String = when {
    hour in 5..10 -> "Доброе утро"
    hour in 11 until eveningHour -> "Добрый день"
    hour in eveningHour..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    look: Look,
    ribbon: List<AppInfo>,
    grid: List<AppInfo>,
    wallpaper: ImageBitmap,
    blurred: ImageBitmap?,
    onOpenSettings: () -> Unit,
    onLaunch: (AppInfo) -> Unit
) {
    BackHandler(enabled = true) { /* на главном экране «Назад» ничего не делает */ }

    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(300)
        runCatching { firstFocus.requestFocus() }
    }

    Box(Modifier.fillMaxSize()) {
        Crossfade(targetState = wallpaper, animationSpec = tween(900), label = "wallpaper") { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = look.scrim)))

        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp)) {
            TopBar(settings, look, blurred, onOpenSettings)

            // Лента избранных приложений (первым стоит сам лаунчер)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                rowItemsIndexed(ribbon, key = { _, a -> a.pkg }) { index, app ->
                    AppTile(
                        app = app,
                        look = look,
                        blurred = blurred,
                        modifier = Modifier.width(150.dp).height(134.dp),
                        focusRequester = if (index == 0) firstFocus else null,
                        onClick = { onLaunch(app) }
                    )
                }
            }

            Text(
                "Все приложения",
                color = look.bgText.copy(alpha = 0.8f),
                fontSize = 16.sp,
                modifier = Modifier.padding(start = 10.dp, top = 6.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(settings.columns),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(grid, key = { _, a -> a.pkg }) { _, app ->
                    AppTile(
                        app = app,
                        look = look,
                        blurred = blurred,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.2f),
                        focusRequester = null,
                        onClick = { onLaunch(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    settings: LauncherSettings,
    look: Look,
    blurred: ImageBitmap?,
    onOpenSettings: () -> Unit
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val minute = now / 60000
    val time = remember(minute) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)) }
    val date = remember(minute) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now)) }
    val hour = remember(minute) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val weather = settings.weather

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(time, color = look.bgText, fontSize = 56.sp, fontWeight = FontWeight.Light)
            Text(date, color = look.bgText.copy(alpha = 0.8f), fontSize = 18.sp)
        }
        if (settings.showGreeting) {
            Spacer(Modifier.width(36.dp))
            Text(
                greetingFor(hour, settings.eveningHour),
                color = look.bgText,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (settings.showWeather && weather != null) {
            Spacer(Modifier.width(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .panel(look, blurred, false)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(Weather.emoji(weather.code, weather.isDay), fontSize = 24.sp)
                Spacer(Modifier.width(10.dp))
                Text(Weather.tempText(weather.temp), color = look.panelText, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Text("Новосибирск", color = look.dimText, fontSize = 16.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        PanelButton("⚙  Настройки", look, blurred, onOpenSettings)
    }
}

@Composable
fun PanelButton(text: String, look: Look, blurred: ImageBitmap?, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f, tween(160), label = "btnScale")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .panel(look, blurred, focused)
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Text(text, color = look.panelText, fontSize = 18.sp)
    }
}

@Composable
fun AppTile(
    app: AppInfo,
    look: Look,
    blurred: ImageBitmap?,
    modifier: Modifier,
    focusRequester: FocusRequester?,
    onClick: () -> Unit
) {
    val ctx = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f, tween(160), label = "tileScale")
    val icon by produceState(IconCache.get(app.pkg), app.pkg) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { IconCache.load(ctx, app) }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .zIndex(if (focused) 1f else 0f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .panel(look, blurred, focused)
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
            .padding(12.dp)
    ) {
        val bmp = icon
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = app.label, modifier = Modifier.size(72.dp))
        } else {
            Spacer(Modifier.size(72.dp))
        }
        Spacer(Modifier.size(8.dp))
        Text(
            app.label,
            color = look.panelText,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
