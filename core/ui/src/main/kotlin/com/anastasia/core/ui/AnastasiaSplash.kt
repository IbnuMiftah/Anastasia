package com.anastasia.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

private const val INTRO_END = 0.27f
private const val WORDS_START = 0.07f
private const val WORDS_DURATION = 0.32f
private const val WORDS_FADE_START = 0.55f
private const val WORDS_FADE_DURATION = 0.10f
private const val TRAVEL_START = 0.62f
private const val TRAVEL_DURATION = 0.38f
private const val DIP_START = 0.53f
private const val DIP_DURATION = 0.09f
private const val ZOOM_BASE = 0.84f
private const val ZOOM_INTRO_GAIN = 0.16f
private const val ZOOM_DIP_GAIN = 0.08f
private const val ZOOM_TRAVEL_SCALE = 315f
private const val COMPACT_HEIGHT_DP = 450
private const val MARK_TOP_COMPACT = 0.32f
private const val MARK_TOP_REGULAR = 0.425f
private const val CANVAS_FADE_START = 0.90f
private const val CANVAS_FADE_RATE = 10f
private const val MARK_WIDTH_DP = 108
private const val MARK_VIEWBOX_WIDTH = 214f
private const val MARK_CROSS_OFFSET = 23f
private const val MARK_ORIGIN_X = -107f
private const val MARK_ORIGIN_Y = -106f
private const val INK_FADE_RATE = 6f
private const val WORDMARK_OFFSET_BASE = 59f
private const val WORDMARK_OFFSET_LIFT = 9f

@Composable
fun AnastasiaSplash(progress: Float) {
    val colors = AnastasiaTheme.colors
    val intro = AnastasiaMotion.Ease.transform((progress / INTRO_END).coerceIn(0f, 1f))
    val words =
        AnastasiaMotion.Ease.transform(((progress - WORDS_START) / WORDS_DURATION).coerceIn(0f, 1f)) *
            (1f - ((progress - WORDS_FADE_START) / WORDS_FADE_DURATION).coerceIn(0f, 1f))
    val travel = ((progress - TRAVEL_START) / TRAVEL_DURATION).coerceIn(0f, 1f)
    val dip = ((progress - DIP_START) / DIP_DURATION).coerceIn(0f, 1f)
    val zoom =
        ZOOM_BASE + ZOOM_INTRO_GAIN * intro - ZOOM_DIP_GAIN * dip +
            ZOOM_TRAVEL_SCALE * travel * travel * travel * travel

    BoxWithConstraints(modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures {} }) {
        val markTop =
            if (maxHeight < COMPACT_HEIGHT_DP.dp) {
                maxHeight * MARK_TOP_COMPACT
            } else {
                maxHeight * MARK_TOP_REGULAR
            }
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        alpha = 1f - ((progress - CANVAS_FADE_START) * CANVAS_FADE_RATE).coerceIn(0f, 1f)
                    },
        ) {
            drawRect(colors.canvas)
            val widthPx = MARK_WIDTH_DP.dp.toPx()
            val centerY = markTop.toPx()
            val cross = centerY + MARK_CROSS_OFFSET * widthPx / MARK_VIEWBOX_WIDTH
            withTransform({
                translate(size.width / 2f, cross + (size.height / 2f - cross) * travel)
                scale(zoom * widthPx / MARK_VIEWBOX_WIDTH, zoom * widthPx / MARK_VIEWBOX_WIDTH, Offset.Zero)
                translate(MARK_ORIGIN_X, MARK_ORIGIN_Y)
            }) {
                if (progress >= TRAVEL_START) {
                    drawPath(AnastasiaMarkPath, Color.Transparent, blendMode = BlendMode.Clear)
                }
                drawPath(
                    AnastasiaMarkPath,
                    colors.ink.copy(alpha = intro * (1f - (travel * INK_FADE_RATE).coerceIn(0f, 1f))),
                )
            }
        }
        SplashWordmark(
            wordsAlpha = words,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = markTop + (WORDMARK_OFFSET_BASE + WORDMARK_OFFSET_LIFT * (1f - words)).dp),
        )
    }
}

@Composable
private fun SplashWordmark(
    wordsAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val colors = AnastasiaTheme.colors
    Column(
        modifier = modifier.alpha(wordsAlpha),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnastasiaTitle(text = "Anastasia", sizeSp = 49, color = colors.ink)
        Spacer(modifier = Modifier.height(6.dp))
        AnastasiaLabel(
            text = "Read effortlessly",
            color = colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 16, trackingSp = 0.1f),
        )
    }
}
