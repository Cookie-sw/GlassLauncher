package com.glasslauncher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** Всё, что зависит от выбранной темы: форма, прозрачность, затемнение фона, цвет текста. */
class Look(
    val theme: ThemeStyle,
    val accent: Color,
    glassRadius: Int,
    glassOpacity: Int,
    val lum: Float
) {
    val lightWall = lum > 0.55f
    val shape = RoundedCornerShape(
        when (theme) {
            ThemeStyle.MD3 -> 28.dp
            ThemeStyle.FLUENT -> 8.dp
            ThemeStyle.GLASS -> glassRadius.dp
        }
    )
    val opacity = glassOpacity / 100f
    val scrim: Float = when (theme) {
        ThemeStyle.MD3 -> 0.55f
        ThemeStyle.FLUENT -> if (lightWall) 0.08f else 0.25f
        ThemeStyle.GLASS -> if (lightWall) 0.0f else 0.12f
    }
    /** Текст прямо на обоях. */
    val bgText: Color = if (theme == ThemeStyle.MD3 || !lightWall) Color.White else Color(0xFF14141A)
    /** Текст на панелях. */
    val panelText: Color = if (theme == ThemeStyle.GLASS && lightWall) Color(0xFF14141A) else Color.White
    val dimText: Color = panelText.copy(alpha = 0.72f)
}

/** Рисует кусок размытых обоев ровно под панелью: получается эффект стекла без живого blur. */
private fun DrawScope.drawBlur(blurred: ImageBitmap?, pos: Offset, w: Int, h: Int) {
    if (blurred == null || w == 0 || h == 0) return
    translate(-pos.x, -pos.y) {
        drawImage(blurred, dstSize = IntSize(w, h))
    }
}

fun Modifier.panel(look: Look, blurred: ImageBitmap?, focused: Boolean): Modifier = composed {
    val view = LocalView.current
    var pos by remember { mutableStateOf(Offset.Zero) }
    val f by animateFloatAsState(if (focused) 1f else 0f, tween(160), label = "focus")

    val borderWidth: Dp
    val borderBrush: Brush?
    when (look.theme) {
        ThemeStyle.MD3 -> {
            borderWidth = 3.dp
            borderBrush = if (focused) SolidColor(look.accent) else null
        }
        ThemeStyle.FLUENT -> {
            borderWidth = if (focused) 2.dp else 1.dp
            borderBrush = SolidColor(Color.White.copy(alpha = if (focused) 0.9f else 0.12f))
        }
        ThemeStyle.GLASS -> {
            borderWidth = if (focused) 3.dp else 1.dp
            borderBrush = if (focused) {
                SolidColor(Color.White.copy(alpha = 0.95f))
            } else {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.30f)
                    )
                )
            }
        }
    }

    this
        .onGloballyPositioned { pos = it.positionInRoot() }
        .clip(look.shape)
        .drawBehind {
            when (look.theme) {
                ThemeStyle.MD3 -> {
                    val base = lerp(Color(0xFF1C1B1F), look.accent, 0.16f + 0.18f * f)
                    drawRect(base.copy(alpha = 0.94f))
                }
                ThemeStyle.FLUENT -> {
                    drawBlur(blurred, pos, view.width, view.height)
                    drawRect(Color.Black.copy(alpha = look.scrim))
                    drawRect(Color(0xFF1F1F1F).copy(alpha = 0.60f - 0.14f * f))
                }
                ThemeStyle.GLASS -> {
                    drawBlur(blurred, pos, view.width, view.height)
                    drawRect(Color.Black.copy(alpha = look.scrim))
                    drawRect(Color.White.copy(alpha = (look.opacity + 0.10f * f).coerceIn(0f, 0.9f)))
                    drawRect(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.20f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.10f)
                            )
                        )
                    )
                }
            }
        }
        .then(
            if (borderBrush != null) Modifier.border(borderWidth, borderBrush, look.shape) else Modifier
        )
}

/** Клик без ряби: на ТВ подсветка фокуса рисуется рамкой. */
@Composable
fun Modifier.plainClickable(onClick: () -> Unit): Modifier =
    this.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )
