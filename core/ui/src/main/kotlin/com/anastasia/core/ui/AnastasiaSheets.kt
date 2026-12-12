package com.anastasia.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

private const val SCRIM_ALPHA_LIGHT_SHEET = 0.13f
private const val SCRIM_ALPHA_DARK = 0.56f
private const val SCRIM_ALPHA_LIGHT = 0.23f
private const val SCRIM_FADE_IN_MS = 210
private const val SCRIM_FADE_OUT_MS = 190
private const val SHEET_SPRING_DAMPING = 0.82f
private const val SHEET_SPRING_STIFFNESS = 430f
private const val SHEET_FADE_IN_MS = 160
private const val SHEET_EXIT_SLIDE_MS = 220
private const val SHEET_EXIT_FADE_MS = 185
private const val SHEET_DRAG_DAMPING = 0.84f
private const val SHEET_DRAG_STIFFNESS = 550f
private const val SHEET_MAX_HEIGHT_RATIO = 0.90f

@Composable
fun AnastasiaSheetHeader(
    title: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaTitle(
            text = title,
            sizeSp = 28,
            modifier = Modifier.weight(1f).offset(y = 2.dp),
        )
        AnastasiaCloseButton(onDismiss = onDismiss)
    }
}

@Composable
fun AnastasiaSheetOption(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .anastasiaPress(onClick = onClick)
                .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(47.dp).background(colors.ink.copy(alpha = 0.06f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(iconRes = iconRes, sizeDp = 22, tint = colors.ink)
        }
        Spacer(modifier = Modifier.width(15.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaLabel(
                text = title,
                style = AnastasiaLabelStyle(sizeSp = 15, weight = FontWeight.SemiBold, maxLines = 2),
            )
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(
                text = subtitle,
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 13, maxLines = 2),
            )
        }
        AnastasiaIcon(iconRes = AnastasiaIcons.ChevronRight, sizeDp = 18, tint = colors.muted)
    }
}

@Composable
fun BoxScope.AnastasiaSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    lightScrim: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val scrimAlpha =
        when {
            lightScrim -> SCRIM_ALPHA_LIGHT_SHEET
            colors.isDark -> SCRIM_ALPHA_DARK
            else -> SCRIM_ALPHA_LIGHT
        }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = SCRIM_FADE_IN_MS)),
        exit = fadeOut(tween(durationMillis = SCRIM_FADE_OUT_MS)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.night.copy(alpha = scrimAlpha))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        )
    }
    AnimatedVisibility(
        visible = visible,
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .then(modifier)
                .padding(start = 9.dp, end = 9.dp, bottom = 8.dp),
        enter =
            slideInVertically(spring(SHEET_SPRING_DAMPING, SHEET_SPRING_STIFFNESS)) { it } +
                fadeIn(tween(durationMillis = SHEET_FADE_IN_MS)),
        exit =
            slideOutVertically(tween(durationMillis = SHEET_EXIT_SLIDE_MS, easing = AnastasiaMotion.Ease)) { it } +
                fadeOut(tween(durationMillis = SHEET_EXIT_FADE_MS)),
    ) {
        DraggableFrostSheet(onDismiss = onDismiss, content = content)
    }
}

@Composable
private fun DraggableFrostSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AnastasiaTheme.colors
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by
        animateFloatAsState(
            targetValue = dragOffset,
            animationSpec = spring(SHEET_DRAG_DAMPING, SHEET_DRAG_STIFFNESS),
            label = "SheetDrag",
        )
    val dismissThreshold = with(LocalDensity.current) { 74.dp.toPx() }
    BoxWithConstraints(modifier = Modifier.widthIn(max = 550.dp).fillMaxWidth()) {
        AnastasiaFrost(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight * SHEET_MAX_HEIGHT_RATIO)
                    .offset { IntOffset(0, animatedOffset.toInt()) }
                    .pointerInput(Unit) { detectTapGestures {} },
            radiusDp = 32,
            isSheet = true,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragOffset > dismissThreshold) onDismiss()
                                        dragOffset = 0f
                                    },
                                    onDragCancel = { dragOffset = 0f },
                                ) { change, delta ->
                                    change.consume()
                                    dragOffset = maxOf(0f, dragOffset + delta)
                                }
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .background(colors.ink.copy(alpha = 0.17f), CircleShape),
                    )
                }
                content()
            }
        }
    }
}
