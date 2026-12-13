package com.anastasia.feature.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.ui.AnastasiaCircleAction
import com.anastasia.core.ui.AnastasiaFrost
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress

private const val TOP_SCRIM_SOLID_STOP = 0.69f
private const val TOP_SCRIM_CLEAR_STOP = 0.99f
private const val BOTTOM_SCRIM_SOLID_STOP = 0.45f
private const val PERCENT_SCALE = 100f
private const val PERCENT_MAX = 100

@Composable
internal fun ChapterEndAction(
    hasNextChapter: Boolean,
    onNextChapter: () -> Unit,
    onBack: () -> Unit,
) {
    Spacer(modifier = Modifier.height(34.dp))
    if (hasNextChapter) {
        AnastasiaPillButton(
            text = "Next chapter",
            iconRes = AnastasiaIcons.ArrowRight,
            onClick = onNextChapter,
        )
    } else {
        AnastasiaPillButton(
            text = "Back to library",
            iconRes = AnastasiaIcons.BookCheck,
            onClick = onBack,
        )
    }
}

@Composable
internal fun BoxScope.ReaderTopChrome(
    visible: Boolean,
    bookTitle: String,
    onBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenTypography: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to colors.canvas,
                            TOP_SCRIM_SOLID_STOP to colors.canvas,
                            TOP_SCRIM_CLEAR_STOP to Color.Transparent,
                        ),
                    )
                    .padding(start = 18.dp, end = 18.dp, bottom = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaCircleAction(
                iconRes = AnastasiaIcons.ChevronLeft,
                contentDesc = "Back to library",
                onClick = onBack,
            )
            ReaderTitleChip(
                bookTitle = bookTitle,
                onClick = onOpenChapters,
                modifier = Modifier.weight(1f),
            )
            ReaderTypographyButton(onClick = onOpenTypography)
        }
    }
}

@Composable
private fun ReaderTitleChip(
    bookTitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnastasiaTheme.colors
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Row(
            modifier =
                Modifier
                    .anastasiaPress(contentDesc = "Table of contents", onClick = onClick)
                    .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaLabel(
                text = bookTitle,
                color = colors.ink,
                modifier = Modifier.weight(1f, fill = false),
                style = AnastasiaLabelStyle(sizeSp = 14, weight = FontWeight.Medium),
            )
            Spacer(modifier = Modifier.width(5.dp))
            AnastasiaIcon(iconRes = AnastasiaIcons.ChevronDown, sizeDp = 15, tint = colors.muted)
        }
    }
}

@Composable
private fun ReaderTypographyButton(onClick: () -> Unit) {
    AnastasiaFrost(
        modifier =
            Modifier
                .size(44.dp)
                .anastasiaPress(contentDesc = "Reading preferences", onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AnastasiaTitle(text = "Aa", sizeSp = 21, modifier = Modifier.offset(y = 2.dp))
        }
    }
}

@Composable
internal fun BoxScope.ReaderBottomProgressBar(
    visible: Boolean,
    chapterIndex: Int,
    totalChapters: Int,
    callbacks: ReaderProgressCallbacks,
) {
    val colors = AnastasiaTheme.colors
    val rawPercent = ((chapterIndex + 1) * PERCENT_SCALE) / totalChapters.coerceAtLeast(1)
    val percent = rawPercent.toInt().coerceIn(0, PERCENT_MAX)
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            BOTTOM_SCRIM_SOLID_STOP to colors.canvas,
                            1f to colors.canvas,
                        ),
                    )
                    .padding(start = 22.dp, top = 56.dp, end = 22.dp, bottom = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChapterStepButton(
                iconRes = AnastasiaIcons.ChevronLeft,
                contentDesc = "Previous chapter",
                enabled = chapterIndex > 0,
                onClick = callbacks.onPrevious,
            )
            ReaderProgressTrack(
                chapterNumber = chapterIndex + 1,
                totalChapters = totalChapters,
                percent = percent,
                onClick = callbacks.onOpenChapters,
                modifier = Modifier.weight(1f),
            )
            ChapterStepButton(
                iconRes = AnastasiaIcons.ChevronRight,
                contentDesc = "Next chapter",
                enabled = chapterIndex + 1 < totalChapters,
                onClick = callbacks.onNext,
            )
        }
    }
}

@Composable
private fun ChapterStepButton(
    iconRes: Int,
    contentDesc: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Box(
        modifier =
            Modifier
                .size(42.dp)
                .anastasiaPress(contentDesc = contentDesc, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnastasiaIcon(
            iconRes = iconRes,
            sizeDp = 20,
            tint = if (enabled) colors.ink else colors.muted,
        )
    }
}

@Composable
private fun ReaderProgressTrack(
    chapterNumber: Int,
    totalChapters: Int,
    percent: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AnastasiaTheme.colors
    Column(
        modifier =
            modifier
                .anastasiaPress(contentDesc = "Choose chapter", onClick = onClick)
                .padding(horizontal = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaLabel(
                text = "Chapter $chapterNumber of $totalChapters",
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 12),
            )
            AnastasiaLabel(
                text = "$percent%",
                color = colors.ink,
                style = AnastasiaLabelStyle(sizeSp = 12, weight = FontWeight.Medium),
            )
        }
        Spacer(modifier = Modifier.height(9.dp))
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(colors.line, CircleShape)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(percent / PERCENT_SCALE)
                        .background(colors.ink, CircleShape),
            )
        }
    }
}
