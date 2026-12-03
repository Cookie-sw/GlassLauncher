package com.glasslauncher

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Page { HUB, LAUNCHER, WALLPAPERS, FAVORITES, SYSTEM, HIDDEN }

private fun pageTitle(p: Page) = when (p) {
    Page.HUB -> "Настройки"
    Page.LAUNCHER -> "Настройки лаунчера"
    Page.WALLPAPERS -> "Обои"
    Page.FAVORITES -> "Лента приложений"
    Page.SYSTEM -> "Настройки системы"
    Page.HIDDEN -> "Скрыть приложения"
}

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    look: Look,
    wallpaper: ImageBitmap,
    blurred: ImageBitmap?,
    apps: List<AppInfo>,
    onPickFile: () -> Unit,
    onResetFile: () -> Unit,
    onClose: () -> Unit
) {
    var page by remember { mutableStateOf(Page.HUB) }
    BackHandler(enabled = true) {
        when (page) {
            Page.HUB -> onClose()
            Page.WALLPAPERS, Page.FAVORITES -> page = Page.LAUNCHER
            Page.HIDDEN -> page = Page.SYSTEM
            else -> page = Page.HUB
        }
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

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .width(940.dp)
                .fillMaxHeight(0.92f)
                .panel(look, blurred, false)
                .padding(28.dp)
        ) {
            Text(pageTitle(page), color = look.panelText, fontSize = 30.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.weight(1f).fillMaxSize()) {
                when (page) {
                    Page.HUB -> HubPage(look) { page = it }
                    Page.LAUNCHER -> LauncherPage(settings, look) { page = it }
                    Page.WALLPAPERS -> WallpapersPage(settings, look, onPickFile, onResetFile)
                    Page.FAVORITES -> {
                        val defaults = defaultFavorites(apps, settings.hidden)
                        AppToggleList(
                            apps.filter { it.pkg !in settings.hidden }, look,
                            checked = { pkg -> (settings.favorites ?: defaults).contains(pkg) },
                            onToggle = { pkg -> settings.toggleFavorite(pkg, defaults) }
                        )
                    }
                    Page.SYSTEM -> SystemPage(look) { page = it }
                    Page.HIDDEN -> AppToggleList(
                        apps, look,
                        checked = { pkg -> pkg !in settings.hidden },
                        onToggle = { pkg -> settings.toggleHidden(pkg) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HubPage(look: Look, go: (Page) -> Unit) {
    val fr = rememberAutoFocus()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NavRow("Настройки лаунчера", "Тема, обои, лента, внешний вид", look, focusRequester = fr) { go(Page.LAUNCHER) }
        NavRow("Настройки системы", "Скрытие приложений, оригинальные настройки, анимации", look) { go(Page.SYSTEM) }
        Text("Glass Launcher 0.2", color = look.dimText, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
    }
}

@Composable
private fun LauncherPage(settings: LauncherSettings, look: Look, go: (Page) -> Unit) {
    val fr = rememberAutoFocus()
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Тема", color = look.panelText, fontSize = 18.sp, modifier = Modifier.width(150.dp).padding(start = 18.dp))
            ThemeStyle.values().forEachIndexed { i, t ->
                ThemedButton(
                    text = t.title,
                    look = look,
                    selected = settings.theme == t,
                    focusRequester = if (i == 0) fr else null,
                    onClick = { settings.updateTheme(t) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Акцент", color = look.panelText, fontSize = 18.sp, modifier = Modifier.width(150.dp).padding(start = 18.dp))
            AccentColors.forEachIndexed { i, c ->
                ColorDot(Color(c), settings.accent == i, look) { settings.updateAccent(i) }
            }
        }
        SliderRow("Колонок в списке", settings.columns, 3, 8, 1, "${settings.columns}", look) { settings.updateColumns(it) }
        SliderRow("Сила размытия", settings.blur, 1, 12, 1, "${settings.blur}", look) { settings.updateBlur(it) }
        SliderRow("Прозрачность стекла", settings.opacity, 0, 60, 5, "${settings.opacity}%", look) { settings.updateOpacity(it) }
        SliderRow("Скругление (Glass)", settings.radius, 4, 40, 4, "${settings.radius}", look) { settings.updateRadius(it) }
        ToggleRow("Приветствие", settings.showGreeting, look) { settings.updateShowGreeting(!settings.showGreeting) }
        ToggleRow("Погода (Новосибирск)", settings.showWeather, look) { settings.updateShowWeather(!settings.showWeather) }
        NavRow("Обои", "Галерея, автосмена день/вечер, свой файл", look) { go(Page.WALLPAPERS) }
        NavRow("Лента приложений", "Какие приложения стоят в верхней ленте", look) { go(Page.FAVORITES) }
    }
}

@Composable
private fun WallpapersPage(
    settings: LauncherSettings,
    look: Look,
    onPickFile: () -> Unit,
    onResetFile: () -> Unit
) {
    val fr = rememberAutoFocus()
    fun selected(name: String, isDay: Boolean): Boolean =
        if (settings.autoWallpaper) {
            name == (if (isDay) settings.dayWallpaper else settings.nightWallpaper)
        } else {
            settings.wallpaper == "asset:$name"
        }
    fun choose(name: String, isDay: Boolean) {
        if (settings.autoWallpaper) {
            if (isDay) settings.updateDay(name) else settings.updateNight(name)
        } else {
            settings.updateWallpaper("asset:$name")
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        ToggleRow(
            "Автосмена обоев", settings.autoWallpaper, look,
            subtitle = "День: светлые. Вечер и ночь: тёмные",
            focusRequester = fr
        ) { settings.updateAuto(!settings.autoWallpaper) }
        SliderRow("Вечер начинается в", settings.eveningHour, 16, 22, 1, "${settings.eveningHour}:00", look) {
            settings.updateEvening(it)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemedButton("Свой файл…", look, onClick = onPickFile)
            ThemedButton("Сбросить свой файл", look, onClick = onResetFile)
        }
        SectionTitle("Светлые (день)", look)
        WallpaperRow(WallpaperCatalog.day, look, { selected(it, true) }) { choose(it, true) }
        SectionTitle("Тёмные (вечер и ночь)", look)
        WallpaperRow(WallpaperCatalog.night, look, { selected(it, false) }) { choose(it, false) }
    }
}

@Composable
private fun WallpaperRow(
    names: List<String>,
    look: Look,
    isSelected: (String) -> Boolean,
    onSelect: (String) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp)
    ) {
        items(names) { n ->
            WallpaperThumb(n, look, isSelected(n)) { onSelect(n) }
        }
    }
}

@Composable
private fun WallpaperThumb(name: String, look: Look, selected: Boolean, onClick: () -> Unit) {
    val ctx = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val thumb by produceState(ThumbCache.get(name), name) {
        if (value == null) value = withContext(Dispatchers.IO) { ThumbCache.load(ctx, name) }
    }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(176.dp, 99.dp)
            .clip(shape)
            .background(look.panelText.copy(alpha = 0.1f))
            .then(
                when {
                    focused -> Modifier.border(4.dp, look.panelText, shape)
                    selected -> Modifier.border(3.dp, look.accent, shape)
                    else -> Modifier
                }
            )
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
    ) {
        val t = thumb
        if (t != null) {
            Image(
                bitmap = t,
                contentDescription = name,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AppToggleList(
    apps: List<AppInfo>,
    look: Look,
    checked: (String) -> Boolean,
    onToggle: (String) -> Unit
) {
    val fr = rememberAutoFocus()
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(apps, key = { _, a -> a.pkg }) { i, app ->
            ToggleRow(
                title = app.label,
                checked = checked(app.pkg),
                look = look,
                focusRequester = if (i == 0) fr else null,
                leading = { SmallIcon(app) },
                onToggle = { onToggle(app.pkg) }
            )
        }
    }
}

@Composable
private fun SmallIcon(app: AppInfo) {
    val ctx = LocalContext.current
    val icon by produceState(IconCache.get(app.pkg), app.pkg) {
        if (value == null) value = withContext(Dispatchers.IO) { IconCache.load(ctx, app) }
    }
    val bmp = icon
    if (bmp != null) {
        Image(bitmap = bmp, contentDescription = null, modifier = Modifier.size(36.dp))
    } else {
        Spacer(Modifier.size(36.dp))
    }
}

@Composable
private fun SystemPage(look: Look, go: (Page) -> Unit) {
    val ctx = LocalContext.current
    val fr = rememberAutoFocus()
    val canWrite = remember { SystemTools.canWriteSecure(ctx) }
    var animStep by remember { mutableIntStateOf(SystemTools.getAnimStep(ctx)) }
    var saver by remember { mutableStateOf(SystemTools.screensaverEnabled(ctx)) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        NavRow(
            "Оригинальные настройки системы", "Откроет штатное меню Android TV", look,
            focusRequester = fr
        ) {
            if (!SystemTools.open(ctx, Settings.ACTION_SETTINGS)) toast(ctx, "Не удалось открыть настройки")
        }
        NavRow("Скрыть приложения", "Убрать лишнее из ленты и списка", look) { go(Page.HIDDEN) }

        SectionTitle("Быстрые разделы системы", look)
        SystemTools.shortcuts.chunked(3).forEach { chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                chunk.forEach { (name, action) ->
                    ThemedButton(name, look) {
                        if (!SystemTools.open(ctx, action)) toast(ctx, "На этом ТВ раздел «$name» недоступен")
                    }
                }
            }
        }

        SectionTitle("Параметры системы", look)
        if (!canWrite) {
            Text(
                "Для этих параметров нужно один раз выдать разрешение. Выполните на компьютере:",
                color = look.dimText, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp)
            )
            Text(
                SystemTools.GRANT_CMD,
                color = look.panelText, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp)
            )
            Text(
                "После этого перезапустите лаунчер.",
                color = look.dimText, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp)
            )
        } else {
            SliderRow(
                "Скорость анимаций системы", animStep, 0, 12, 1,
                if (animStep == 0) "выкл" else "x" + (animStep * 0.25f).toString(), look
            ) {
                val v = it.coerceIn(0, 12)
                if (SystemTools.setAnimStep(ctx, v)) animStep = v else toast(ctx, "Не удалось изменить")
            }
            ToggleRow("Заставка (скринсейвер)", saver, look) {
                val v = !saver
                if (SystemTools.setScreensaver(ctx, v)) saver = v else toast(ctx, "Не удалось изменить")
            }
        }

        SectionTitle("Полное отключение приложения", look)
        Text(
            "Скрытие работает только внутри лаунчера. Чтобы отключить приложение в системе: " +
                "adb shell pm disable-user --user 0 ИМЯ_ПАКЕТА",
            color = look.dimText, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp)
        )
    }
}
