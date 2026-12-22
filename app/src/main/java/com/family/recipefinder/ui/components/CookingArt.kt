package com.family.recipefinder.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.family.recipefinder.ui.theme.AppColors
import com.family.recipefinder.ui.theme.AppTheme
import com.family.recipefinder.ui.theme.AppType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay

private val COOKING_LINES = listOf(
    "Looking through your kitchen…",
    "Chopping the onions…",
    "Waiting for the mustard to pop…",
    "Simmering some ideas…",
    "Tasting for salt…",
)

/** A pot on the stove: the flame flickers, the lid rattles and steam rises. */
@Composable
fun CookingLoader(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    var line by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2_600)
            line = (line + 1) % COOKING_LINES.size
        }
    }
    val time by rememberInfiniteTransition(label = "cooking").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_400, easing = LinearEasing), RepeatMode.Restart),
        label = "time",
    )
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(200.dp)) {
            flames(colors, time)
            steam(colors, time)
            pot(colors, lidLift = abs(wave(time, 4f)) * 5f, lidTilt = wave(time, 4f) * 3f)
        }
        AnimatedContent(
            COOKING_LINES[line],
            transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
            contentAlignment = Alignment.Center,
            label = "line",
        ) {
            Text(it, style = AppType.bodyBold, color = colors.text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

enum class Art { EMPTY_POT, TIPPED_POT }

/** Shared by the empty and error screens. */
@Composable
fun MessagePanel(art: Art, title: String, message: String, modifier: Modifier = Modifier, actions: @Composable ColumnScope.() -> Unit = {}) {
    val colors = AppTheme.colors
    Column(modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(180.dp)) {
            drawCircle(if (art == Art.EMPTY_POT) colors.paleGreen else colors.peach, radius = size.minDimension * 0.46f)
            when (art) {
                Art.EMPTY_POT -> pot(colors, lidLift = 34f, lidTilt = -14f)
                Art.TIPPED_POT -> rotate(-14f) { pot(colors, lidLift = 22f, lidTilt = 24f) }
            }
        }
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                style = AppType.cardTitle,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )
            Text(message, style = AppType.body, color = colors.text, textAlign = TextAlign.Center)
        }
        Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = actions)
    }
}

// The drawings use a 200 x 200 grid, scaled to the canvas.

private fun wave(time: Float, cycles: Float, phase: Float = 0f) = sin((time * cycles + phase) * 2 * PI).toFloat()

private fun DrawScope.pot(colors: AppColors, lidLift: Float, lidTilt: Float) {
    val u = size.minDimension / 200f
    val dark = colors.onBand
    fun box(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
        drawRoundRect(color, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u))

    // Handles, body and a stripe
    box(dark, 40f, 104f, 120f, 12f, 6f)
    val body = Path().apply {
        addRoundRect(
            RoundRect(
                Rect(54 * u, 92 * u, 146 * u, 156 * u),
                topLeft = CornerRadius(4 * u), topRight = CornerRadius(4 * u),
                bottomLeft = CornerRadius(22 * u), bottomRight = CornerRadius(22 * u),
            ),
        )
    }
    drawPath(body, colors.terracottaButton)
    box(colors.saffron, 54f, 122f, 92f, 7f, 0f)

    translate(top = -lidLift * u) {
        rotate(lidTilt, pivot = Offset(100 * u, 92 * u)) {
            drawArc(
                colors.saffron, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(54 * u, 68 * u), size = Size(92 * u, 44 * u),
            )
            box(dark, 50f, 87f, 100f, 6f, 3f)
            drawCircle(dark, 6 * u, Offset(100 * u, 64 * u))
        }
    }
}

private fun DrawScope.steam(colors: AppColors, time: Float) {
    val u = size.minDimension / 200f
    listOf(74f, 100f, 126f).forEachIndexed { i, x ->
        val progress = (time + i / 3f) % 1f
        val base = 58f - progress * 26f
        val path = Path().apply {
            moveTo(x * u, base * u)
            cubicTo((x - 9) * u, (base - 9) * u, (x + 9) * u, (base - 17) * u, x * u, (base - 26) * u)
        }
        val alpha = sin(progress * PI).toFloat() * 0.55f
        drawPath(path, colors.green.copy(alpha = alpha), style = Stroke(4.5f * u, cap = StrokeCap.Round))
    }
}

private fun DrawScope.flames(colors: AppColors, time: Float) {
    val u = size.minDimension / 200f
    listOf(76f, 100f, 124f).forEachIndexed { i, x ->
        val top = 160f - wave(time, 6f, i / 3f) * 3f
        fun flame(color: Color, half: Float, tip: Float) = drawPath(
            Path().apply {
                moveTo(x * u, tip * u)
                quadraticTo((x + half * 1.4f) * u, 178 * u, x * u, 184 * u)
                quadraticTo((x - half * 1.4f) * u, 178 * u, x * u, tip * u)
            },
            color,
        )
        flame(colors.saffron, 9f, top)
        flame(colors.terracottaButton, 4.5f, top + 11f)
    }
    drawRoundRect(colors.onBand.copy(alpha = if (colors.isDark) 0f else 1f), Offset(52 * u, 185 * u), Size(96 * u, 5 * u), CornerRadius(3 * u))
}
