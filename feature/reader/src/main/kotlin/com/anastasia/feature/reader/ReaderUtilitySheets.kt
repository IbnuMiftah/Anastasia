package com.anastasia.feature.reader

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.ui.AnastasiaDivider
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaRadii
import com.anastasia.core.ui.AnastasiaSheetHeader
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress
import java.util.Locale

private const val MIN_FONT_SP = 16
private const val MAX_FONT_SP = 32
private const val MIN_LEADING_PCT = 125
private const val MAX_LEADING_PCT = 195
private const val LINE_SPACING_DIVISOR = 100f
private const val THEME_SPRING_DAMPING = 0.72f
private const val THEME_SPRING_STIFFNESS = 410f

@Composable
internal fun ChaptersSheetContent(
    book: Book,
    currentIndex: Int,
    onSelectChapter: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        AnastasiaSheetHeader(title = "Chapters", onDismiss = onDismiss)
        Spacer(modifier = Modifier.height(15.dp))
        book.chapters.forEachIndexed { index, chapter ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .anastasiaPress { onSelectChapter(index) }
                        .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnastasiaLabel(
                    text = "${index + 1}",
                    color = colors.muted,
                    modifier = Modifier.width(38.dp),
                    style = AnastasiaLabelStyle(sizeSp = 12),
                )
                AnastasiaLabel(
                    text = chapter.title,
                    modifier = Modifier.weight(1f),
                    style =
                        AnastasiaLabelStyle(
                            sizeSp = 15,
                            weight = if (currentIndex == index) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 2,
                        ),
                )
                if (currentIndex == index) {
                    AnastasiaIcon(iconRes = AnastasiaIcons.Check, sizeDp = 18, tint = colors.ink)
                }
            }
            AnastasiaDivider()
        }
    }
}

@Composable
internal fun TypographySheetContent(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onToggleTheme: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val dismiss = { viewModel.onReaderAction(ReaderAction.SetUtilitySheet(null)) }
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        AnastasiaSheetHeader(title = "Reading", onDismiss = dismiss)
        Spacer(modifier = Modifier.height(16.dp))
        TypefaceSelectorRow(
            useSerif = state.useSerif,
            onSelectSerif = { viewModel.onReaderAction(ReaderAction.SetUseSerif(it)) },
        )
        Spacer(modifier = Modifier.height(12.dp))
        StepperRow(
            label = "Text size",
            value = "${state.fontSizeSp}",
            canDecrease = state.fontSizeSp > MIN_FONT_SP,
            canIncrease = state.fontSizeSp < MAX_FONT_SP,
            onStep = { viewModel.onReaderAction(ReaderAction.AdjustFontSize(it)) },
        )
        StepperRow(
            label = "Line spacing",
            value = String.format(Locale.US, "%.2f", state.lineSpacingPercent / LINE_SPACING_DIVISOR),
            canDecrease = state.lineSpacingPercent > MIN_LEADING_PCT,
            canIncrease = state.lineSpacingPercent < MAX_LEADING_PCT,
            onStep = { viewModel.onReaderAction(ReaderAction.AdjustLineSpacing(it)) },
        )
        Spacer(modifier = Modifier.height(16.dp))
        ThemeSegmentedToggle(isDark = colors.isDark, onToggleTheme = onToggleTheme)
        Spacer(modifier = Modifier.height(12.dp))
        AnastasiaPillButton(text = "Done", onClick = dismiss)
    }
}

@Composable
private fun TypefaceSelectorRow(
    useSerif: Boolean,
    onSelectSerif: (Boolean) -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().height(62.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        listOf(true, false).forEach { serifOption ->
            val selected = useSerif == serifOption
            val foreground = if (selected) colors.canvas else colors.ink
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .anastasiaPress { onSelectSerif(serifOption) }
                        .background(if (selected) colors.ink else colors.soft, RoundedCornerShape(AnastasiaRadii.Tile)),
                contentAlignment = Alignment.Center,
            ) {
                if (serifOption) {
                    AnastasiaTitle(text = "Newsreader", sizeSp = 21, color = foreground)
                } else {
                    AnastasiaLabel(text = "Inter", color = foreground, style = AnastasiaLabelStyle(sizeSp = 17))
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onStep: (Int) -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Row(modifier = Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        AnastasiaLabel(
            text = label,
            modifier = Modifier.weight(1f),
            style = AnastasiaLabelStyle(sizeSp = 15, weight = FontWeight.Medium),
        )
        Box(
            modifier =
                Modifier
                    .size(42.dp)
                    .anastasiaPress(contentDesc = "Decrease $label", enabled = canDecrease) { onStep(-1) }
                    .background(colors.ink.copy(alpha = 0.065f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(
                iconRes = AnastasiaIcons.Minus,
                sizeDp = 18,
                tint = if (canDecrease) colors.ink else colors.muted,
            )
        }
        AnastasiaLabel(
            text = value,
            modifier = Modifier.width(58.dp),
            style = AnastasiaLabelStyle(sizeSp = 14, center = true),
        )
        Box(
            modifier =
                Modifier
                    .size(42.dp)
                    .anastasiaPress(contentDesc = "Increase $label", enabled = canIncrease) { onStep(1) }
                    .background(colors.ink.copy(alpha = 0.065f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnastasiaIcon(
                iconRes = AnastasiaIcons.Plus,
                sizeDp = 18,
                tint = if (canIncrease) colors.ink else colors.muted,
            )
        }
    }
    AnastasiaDivider(thicknessDp = 0.6f)
}

@Composable
private fun ThemeSegmentedToggle(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(colors.ink.copy(alpha = 0.08f), CircleShape)
                .padding(4.dp),
    ) {
        val cell = maxWidth / 2
        val left by
            animateDpAsState(
                targetValue = if (isDark) cell else 0.dp,
                animationSpec = spring(THEME_SPRING_DAMPING, THEME_SPRING_STIFFNESS),
                label = "ReaderTheme",
            )
        Box(
            modifier =
                Modifier
                    .offset { IntOffset(left.roundToPx(), 0) }
                    .width(cell)
                    .fillMaxHeight()
                    .shadow(2.dp, CircleShape)
                    .background(colors.canvas, CircleShape),
        )
        Row {
            listOf(false, true).forEach { nightOption ->
                Row(
                    modifier =
                        Modifier
                            .width(cell)
                            .fillMaxHeight()
                            .semantics { selected = nightOption == isDark }
                            .anastasiaPress { if (isDark != nightOption) onToggleTheme() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnastasiaIcon(
                        iconRes = if (nightOption) AnastasiaIcons.Moon else AnastasiaIcons.Sun,
                        sizeDp = 18,
                        tint = colors.ink,
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    AnastasiaLabel(
                        text = if (nightOption) "Dark" else "Light",
                        style = AnastasiaLabelStyle(sizeSp = 14, weight = FontWeight.Medium),
                    )
                }
            }
        }
    }
}
