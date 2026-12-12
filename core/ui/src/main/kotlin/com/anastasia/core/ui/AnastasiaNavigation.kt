package com.anastasia.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

enum class AnastasiaTab(
    val label: String,
    val iconRes: Int,
) {
    Library("Library", AnastasiaIcons.LibraryBig),
    Discover("Discover", AnastasiaIcons.Compass),
    Saved("Saved", AnastasiaIcons.Bookmark),
}

@Composable
fun AnastasiaDock(
    selectedTab: AnastasiaTab,
    onSelectTab: (AnastasiaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    val lensPosition by
        animateFloatAsState(
            targetValue = selectedTab.ordinal.toFloat(),
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            label = "DockLens",
        )
    AnastasiaFrost(
        modifier = modifier.padding(horizontal = 24.dp).widthIn(max = 276.dp).fillMaxWidth().height(60.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val cellWidth = maxWidth / AnastasiaTab.entries.size
            DockLensPill(cellWidth = cellWidth, lensPosition = lensPosition)
            Row {
                AnastasiaTab.entries.forEach { tab ->
                    DockTabItem(
                        tab = tab,
                        isSelected = tab == selectedTab,
                        cellWidth = cellWidth,
                        onClick = {
                            focus.clearFocus()
                            onSelectTab(tab)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DockLensPill(
    cellWidth: Dp,
    lensPosition: Float,
) {
    val colors = AnastasiaTheme.colors
    val lensFill = if (colors.isDark) colors.paper.copy(alpha = 0.14f) else colors.night.copy(alpha = 0.078f)
    Box(
        modifier =
            Modifier
                .offset { IntOffset((cellWidth * lensPosition).roundToPx(), 0) }
                .width(cellWidth)
                .fillMaxHeight()
                .background(lensFill, CircleShape)
                .border(
                    0.8.dp,
                    Brush.verticalGradient(
                        listOf(
                            colors.paper.copy(alpha = 0.32f),
                            Color.Transparent,
                            colors.paper.copy(alpha = 0.15f),
                        ),
                    ),
                    CircleShape,
                ),
    )
}

@Composable
private fun DockTabItem(
    tab: AnastasiaTab,
    isSelected: Boolean,
    cellWidth: Dp,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val tint = if (isSelected) colors.ink else colors.dockInactive
    Column(
        modifier =
            Modifier
                .width(cellWidth)
                .fillMaxHeight()
                .semantics { selected = isSelected }
                .anastasiaPress(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnastasiaIcon(iconRes = tab.iconRes, sizeDp = 20, tint = tint)
        Spacer(modifier = Modifier.height(2.dp))
        AnastasiaLabel(
            text = tab.label,
            sizeSp = 10,
            color = tint,
            weight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            trackingSp = 0f,
        )
    }
}

@Composable
fun AnastasiaSplash(progress: Float) {
    val colors = AnastasiaTheme.colors
    val intro = AnastasiaMotion.Ease.transform((progress / 0.27f).coerceIn(0f, 1f))
    val words =
        AnastasiaMotion.Ease.transform(((progress - 0.07f) / 0.32f).coerceIn(0f, 1f)) *
            (1f - ((progress - 0.55f) / 0.10f).coerceIn(0f, 1f))
    val travel = ((progress - 0.62f) / 0.38f).coerceIn(0f, 1f)
    val dip = ((progress - 0.53f) / 0.09f).coerceIn(0f, 1f)
    val zoom = 0.84f + 0.16f * intro - 0.08f * dip + 315f * travel * travel * travel * travel

    BoxWithConstraints(modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures {} }) {
        val markTop = if (maxHeight < 450.dp) maxHeight * 0.32f else maxHeight * 0.425f
        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        alpha = 1f - ((progress - 0.90f) * 10f).coerceIn(0f, 1f)
                    },
        ) {
            drawRect(colors.canvas)
            val widthPx = 108.dp.toPx()
            val centerY = markTop.toPx()
            val cross = centerY + 23f * widthPx / 214f
            withTransform({
                translate(size.width / 2f, cross + (size.height / 2f - cross) * travel)
                scale(zoom * widthPx / 214f, zoom * widthPx / 214f, Offset.Zero)
                translate(-107f, -106f)
            }) {
                if (progress >= 0.62f) {
                    drawPath(AnastasiaMarkPath, Color.Transparent, blendMode = BlendMode.Clear)
                }
                drawPath(
                    AnastasiaMarkPath,
                    colors.ink.copy(alpha = intro * (1f - (travel * 6f).coerceIn(0f, 1f))),
                )
            }
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = markTop + (59f + 9f * (1f - words)).dp)
                    .alpha(words),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnastasiaTitle(text = "Anastasia", sizeSp = 49, color = colors.ink)
            Spacer(modifier = Modifier.height(6.dp))
            AnastasiaLabel(text = "Read effortlessly", sizeSp = 16, color = colors.muted, trackingSp = 0.1f)
        }
    }
}
