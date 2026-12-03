package com.glasslauncher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    wallpaper: ImageBitmap,
    onPickWallpaper: () -> Unit,
    onResetWallpaper: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(enabled = true) { onClose() }
    val accent = Color(AccentColors[settings.accent])
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(200)
        runCatching { firstFocus.requestFocus() }
    }

    Box(Modifier.fillMaxSize()) {
        Image(
            bitmap = wallpaper,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))

        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .align(Alignment.Center)
                .width(860.dp)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xE6141418))
                .verticalScroll(rememberScrollState())
                .padding(32.dp)
        ) {
            Text("Настройки", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)

            SettingRow("Тема") {
                ThemeStyle.values().forEachIndexed { i, t ->
                    Chip(
                        text = t.title,
                        selected = settings.theme == t,
                        accent = accent,
                        focusRequester = if (i == 0) firstFocus else null,
                        onClick = { settings.updateTheme(t) }
                    )
                }
            }

            SettingRow("Обои") {
                Chip("Выбрать файл", accent = accent, onClick = onPickWallpaper)
                Chip("Сбросить", accent = accent, onClick = onResetWallpaper)
            }

            SettingRow("Акцентный цвет") {
                AccentColors.forEachIndexed { i, c ->
                    ColorDot(Color(c), settings.accent == i) { settings.updateAccent(i) }
                }
            }

            Stepper("Колонок", "${settings.columns}", accent,
                onMinus = { settings.updateColumns(settings.columns - 1) },
                onPlus = { settings.updateColumns(settings.columns + 1) })

            Stepper("Сила размытия", "${settings.blur}", accent,
                onMinus = { settings.updateBlur(settings.blur - 1) },
                onPlus = { settings.updateBlur(settings.blur + 1) })

            Stepper("Прозрачность стекла", "${settings.opacity}%", accent,
                onMinus = { settings.updateOpacity(settings.opacity - 5) },
                onPlus = { settings.updateOpacity(settings.opacity + 5) })

            Stepper("Скругление (Glass)", "${settings.radius}", accent,
                onMinus = { settings.updateRadius(settings.radius - 4) },
                onPlus = { settings.updateRadius(settings.radius + 4) })

            Chip("← Назад", accent = accent, onClick = onClose)
        }
    }
}

@Composable
private fun SettingRow(title: String, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp, modifier = Modifier.width(230.dp))
        content()
    }
}

@Composable
private fun Stepper(
    title: String,
    value: String,
    accent: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    SettingRow(title) {
        Chip("−", accent = accent, onClick = onMinus)
        Text(
            value,
            color = Color.White,
            fontSize = 20.sp,
            modifier = Modifier.width(80.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Chip("+", accent = accent, onClick = onPlus)
    }
}

@Composable
fun Chip(
    text: String,
    accent: Color,
    selected: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f))
            .then(if (focused) Modifier.border(3.dp, Color.White, shape) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(text, color = Color.White, fontSize = 18.sp)
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                when {
                    focused -> Modifier.border(4.dp, Color.White, CircleShape)
                    selected -> Modifier.border(3.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    else -> Modifier
                }
            )
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
    )
}
