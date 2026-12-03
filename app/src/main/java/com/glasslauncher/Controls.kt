package com.glasslauncher

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun rememberAutoFocus(): FocusRequester {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(200)
        runCatching { fr.requestFocus() }
    }
    return fr
}

private fun Modifier.rowFrame(look: Look, focused: Boolean): Modifier {
    val shape = RoundedCornerShape(14.dp)
    return this
        .clip(shape)
        .background(look.panelText.copy(alpha = if (focused) 0.16f else 0.06f))
        .then(if (focused) Modifier.border(3.dp, look.panelText, shape) else Modifier)
}

private fun Modifier.withFocus(fr: FocusRequester?): Modifier =
    if (fr != null) this.focusRequester(fr) else this

@Composable
fun SectionTitle(text: String, look: Look) {
    Text(
        text,
        color = look.dimText,
        fontSize = 15.sp,
        modifier = Modifier.padding(top = 10.dp, start = 4.dp)
    )
}

@Composable
fun ThemedButton(
    text: String,
    look: Look,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = when (look.theme) {
        ThemeStyle.MD3 -> RoundedCornerShape(50)
        ThemeStyle.FLUENT -> RoundedCornerShape(6.dp)
        ThemeStyle.GLASS -> RoundedCornerShape(16.dp)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .withFocus(focusRequester)
            .clip(shape)
            .background(
                if (selected) look.accent.copy(alpha = 0.5f)
                else look.panelText.copy(alpha = if (focused) 0.20f else 0.10f)
            )
            .then(if (focused) Modifier.border(3.dp, look.panelText, shape) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(text, color = look.panelText, fontSize = 18.sp)
    }
}

@Composable
fun ColorDot(color: Color, selected: Boolean, look: Look, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                when {
                    focused -> Modifier.border(4.dp, look.panelText, CircleShape)
                    selected -> Modifier.border(3.dp, look.panelText.copy(alpha = 0.55f), CircleShape)
                    else -> Modifier
                }
            )
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
    )
}

private class SwitchDims(val w: Dp, val h: Dp, val on: Dp, val off: Dp)

/** Переключатель, нарисованный под выбранную тему. */
@Composable
fun SwitchGlyph(checked: Boolean, look: Look) {
    val d = when (look.theme) {
        ThemeStyle.MD3 -> SwitchDims(56.dp, 32.dp, 24.dp, 16.dp)
        ThemeStyle.FLUENT -> SwitchDims(42.dp, 22.dp, 12.dp, 12.dp)
        ThemeStyle.GLASS -> SwitchDims(58.dp, 32.dp, 26.dp, 26.dp)
    }
    val targetThumb = if (checked) d.on else d.off
    val targetPad = (d.h - targetThumb) / 2
    val thumb by animateDpAsState(targetThumb, tween(180), label = "thumb")
    val x by animateDpAsState(
        if (checked) d.w - targetThumb - targetPad else targetPad,
        tween(180),
        label = "thumbX"
    )

    val trackColor = when (look.theme) {
        ThemeStyle.MD3 -> if (checked) look.accent else Color.Transparent
        ThemeStyle.FLUENT -> if (checked) look.accent else Color.Transparent
        ThemeStyle.GLASS -> if (checked) look.accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f)
    }
    val trackBorder: Color? = when (look.theme) {
        ThemeStyle.MD3 -> if (checked) null else look.panelText.copy(alpha = 0.6f)
        ThemeStyle.FLUENT -> if (checked) null else look.panelText.copy(alpha = 0.7f)
        ThemeStyle.GLASS -> Color.White.copy(alpha = 0.5f)
    }
    val thumbColor = when (look.theme) {
        ThemeStyle.MD3 -> if (checked) Color(0xFF14141A) else look.panelText.copy(alpha = 0.6f)
        ThemeStyle.FLUENT -> if (checked) Color(0xFF14141A) else look.panelText.copy(alpha = 0.8f)
        ThemeStyle.GLASS -> Color.White
    }
    val shape = RoundedCornerShape(d.h / 2)

    Box(
        Modifier
            .size(d.w, d.h)
            .clip(shape)
            .background(trackColor)
            .then(if (trackBorder != null) Modifier.border(2.dp, trackBorder, shape) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = x)
                .size(thumb)
                .clip(CircleShape)
                .background(thumbColor),
            contentAlignment = Alignment.Center
        ) {
            if (look.theme == ThemeStyle.MD3 && checked) {
                Text("✓", color = look.accent, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    look: Look,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    focusRequester: FocusRequester? = null,
    leading: (@Composable () -> Unit)? = null,
    onToggle: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .withFocus(focusRequester)
            .rowFrame(look, focused)
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onToggle)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = look.panelText, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, color = look.dimText, fontSize = 14.sp)
            }
        }
        SwitchGlyph(checked, look)
    }
}

@Composable
fun NavRow(
    title: String,
    subtitle: String,
    look: Look,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .withFocus(focusRequester)
            .rowFrame(look, focused)
            .onFocusChanged { focused = it.isFocused }
            .plainClickable(onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = look.panelText, fontSize = 20.sp)
            Text(subtitle, color = look.dimText, fontSize = 14.sp)
        }
        Text("›", color = look.panelText, fontSize = 28.sp)
    }
}

private fun DrawScope.drawSlider(look: Look, frac: Float) {
    val w = size.width
    val cy = size.height / 2f
    when (look.theme) {
        ThemeStyle.MD3 -> {
            val th = 14.dp.toPx()
            val r = CornerRadius(th / 2f, th / 2f)
            val tx = frac * w
            drawRoundRect(look.accent.copy(alpha = 0.25f), Offset(0f, cy - th / 2f), Size(w, th), r)
            val aw = (tx - 6.dp.toPx()).coerceAtLeast(th)
            drawRoundRect(look.accent, Offset(0f, cy - th / 2f), Size(aw, th), r)
            val bw = 6.dp.toPx()
            val bx = (tx - bw / 2f).coerceIn(0f, w - bw)
            drawRoundRect(
                look.accent,
                Offset(bx, cy - 17.dp.toPx()),
                Size(bw, 34.dp.toPx()),
                CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
        ThemeStyle.FLUENT -> {
            val th = 4.dp.toPx()
            val r = CornerRadius(th / 2f, th / 2f)
            val rad = 10.dp.toPx()
            val tx = (frac * w).coerceIn(rad, w - rad)
            drawRoundRect(look.panelText.copy(alpha = 0.3f), Offset(0f, cy - th / 2f), Size(w, th), r)
            drawRoundRect(look.accent, Offset(0f, cy - th / 2f), Size(tx, th), r)
            drawCircle(look.panelText, rad, Offset(tx, cy))
            drawCircle(look.accent, rad / 2f, Offset(tx, cy))
        }
        ThemeStyle.GLASS -> {
            val th = 12.dp.toPx()
            val r = CornerRadius(th / 2f, th / 2f)
            val rad = 15.dp.toPx()
            val tx = (frac * w).coerceIn(rad, w - rad)
            drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(0f, cy - th / 2f), Size(w, th), r)
            drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(0f, cy - th / 2f), Size(tx, th), r)
            drawCircle(Color.Black.copy(alpha = 0.25f), rad + 2.dp.toPx(), Offset(tx, cy + 1.5.dp.toPx()))
            drawCircle(Color.White, rad, Offset(tx, cy))
        }
    }
}

/** Ползунок для пульта: стрелки влево и вправо меняют значение. */
@Composable
fun SliderRow(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    label: String,
    look: Look,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onChange: (Int) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val frac = ((value - min).toFloat() / (max - min)).coerceIn(0f, 1f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .withFocus(focusRequester)
            .rowFrame(look, focused)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.DirectionLeft -> { onChange(value - step); true }
                        Key.DirectionRight -> { onChange(value + step); true }
                        else -> false
                    }
                } else {
                    ev.key == Key.DirectionLeft || ev.key == Key.DirectionRight
                }
            }
            .focusable()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(title, color = look.panelText, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Box(
            Modifier
                .width(300.dp)
                .height(36.dp)
                .drawBehind { drawSlider(look, frac) }
        )
        Text(
            label,
            color = look.panelText,
            fontSize = 18.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.width(80.dp)
        )
    }
}
