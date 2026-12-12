package com.anastasia.feature.reader

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.TurnRole
import com.anastasia.core.ui.AnastasiaCloseButton
import com.anastasia.core.ui.AnastasiaDivider
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaMark
import com.anastasia.core.ui.AnastasiaPillButton
import com.anastasia.core.ui.AnastasiaRadii
import com.anastasia.core.ui.AnastasiaSearchField
import com.anastasia.core.ui.AnastasiaSheetHeader
import com.anastasia.core.ui.AnastasiaSheetOverlay
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress
import com.anastasia.core.ui.rememberAnastasiaHaptics
import java.util.Locale

@Composable
internal fun BoxScope.ReaderSheetHost(
    book: Book,
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onToggleTheme: () -> Unit,
) {
    val haptics = rememberAnastasiaHaptics()
    val hasLookup = state.lookupState !is LookupSheetState.Hidden
    val hasUtility = state.utilitySheet != null
    LaunchedEffect(hasLookup) {
        if (hasLookup) {
            haptics.longPress()
        }
    }
    AnastasiaSheetOverlay(
        visible = hasLookup || hasUtility,
        onDismiss = {
            if (hasLookup) viewModel.dismissLookup() else viewModel.dismissUtilitySheet()
        },
        modifier = Modifier.navigationBarsPadding(),
        lightScrim = hasLookup,
    ) {
        when {
            hasLookup -> ReaderLookupSheetContent(state = state, viewModel = viewModel)
            state.utilitySheet == ReaderUtilitySheet.Chapters ->
                ChaptersSheetContent(
                    book = book,
                    currentIndex = state.currentChapterIndex.value,
                    onSelectChapter = viewModel::selectChapter,
                    onDismiss = viewModel::dismissUtilitySheet,
                )
            state.utilitySheet == ReaderUtilitySheet.Typography ->
                TypographySheetContent(
                    state = state,
                    viewModel = viewModel,
                    onToggleTheme = onToggleTheme,
                )
        }
    }
}

@Composable
private fun ColumnScope.ReaderLookupSheetContent(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
) {
    val colors = AnastasiaTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AnastasiaMark(widthDp = 23)
        Spacer(modifier = Modifier.width(9.dp))
        AnastasiaLabel(text = "Anastasia", sizeSp = 14, weight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier =
                Modifier
                    .background(colors.ink.copy(alpha = 0.065f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            AnastasiaLabel(text = "AI", sizeSp = 10, color = colors.muted, weight = FontWeight.Medium)
        }
        Spacer(modifier = Modifier.weight(1f))
        AnastasiaCloseButton(onDismiss = viewModel::dismissLookup)
    }

    when (val lookup = state.lookupState) {
        LookupSheetState.Hidden -> Unit
        is LookupSheetState.Loading -> {
            Spacer(modifier = Modifier.height(18.dp))
            AnastasiaTitle(text = lookup.selectedText, sizeSp = 28, maxLines = 4)
            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.ink)
                Spacer(modifier = Modifier.width(10.dp))
                AnastasiaLabel(text = "Explaining without spoilers…", sizeSp = 14, color = colors.muted)
            }
        }
        is LookupSheetState.OfflineUnavailable -> {
            Spacer(modifier = Modifier.height(18.dp))
            AnastasiaTitle(text = lookup.selectedText, sizeSp = 28, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            AnastasiaLabel(text = lookup.message, sizeSp = 15, color = colors.muted, maxLines = 6, lineHeightSp = 22)
        }
        is LookupSheetState.Ready -> {
            LookupConversationBody(
                entry = lookup.entry,
                fromOfflineCache = lookup.fromOfflineCache,
                state = state,
                viewModel = viewModel,
            )
        }
    }
}

@Composable
private fun ColumnScope.LookupConversationBody(
    entry: LookupEntry,
    fromOfflineCache: Boolean,
    state: ReaderUiState,
    viewModel: ReaderViewModel,
) {
    val colors = AnastasiaTheme.colors
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    LaunchedEffect(entry.followUpTurns.size) {
        if (entry.followUpTurns.isNotEmpty()) {
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
        Spacer(modifier = Modifier.height(18.dp))
        AnastasiaTitle(
            text = entry.selection.selectedText,
            sizeSp = if (entry.selection.selectedText.length > 46) 23 else 32,
            maxLines = Int.MAX_VALUE,
        )
        Spacer(modifier = Modifier.height(10.dp))
        AnastasiaLabel(
            text = entry.explanation.plainMeaning,
            sizeSp = 16,
            maxLines = 80,
            lineHeightSp = 24,
            trackingSp = -0.1f,
        )
        val note = entry.explanation.literaryOrHistoricalNote
        if (note != null) {
            Spacer(modifier = Modifier.height(8.dp))
            AnastasiaLabel(text = note, sizeSp = 14, color = colors.muted, maxLines = 20, lineHeightSp = 20)
        }
        Spacer(modifier = Modifier.height(16.dp))
        LookupTrustRow(fromOfflineCache = fromOfflineCache)
        ReaderFollowUpTurns(turns = entry.followUpTurns)
        if (state.followUpError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AnastasiaLabel(text = state.followUpError, sizeSp = 13, color = colors.destructive, maxLines = 4)
        }
        Spacer(modifier = Modifier.height(21.dp))
    }
    AnastasiaSearchField(
        value = state.followUpDraft,
        hint = "Ask a follow-up…",
        onValueChange = viewModel::onFollowUpDraftChange,
        onSend = {
            focus.clearFocus()
            viewModel.submitFollowUp()
        },
        sendEnabled = !state.isSubmittingFollowUp && state.followUpDraft.isNotBlank(),
    )
}

@Composable
private fun ColumnScope.ReaderFollowUpTurns(turns: List<FollowUpTurn>) {
    val colors = AnastasiaTheme.colors
    turns.forEach { turn ->
        Spacer(modifier = Modifier.height(18.dp))
        if (turn.role == TurnRole.READER) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.End)
                        .padding(start = 35.dp)
                        .background(colors.ink, RoundedCornerShape(20.dp, 20.dp, 5.dp, 20.dp))
                        .padding(horizontal = 15.dp, vertical = 11.dp),
            ) {
                AnastasiaLabel(text = turn.message, sizeSp = 15, color = colors.canvas, maxLines = 30)
            }
        } else {
            AnastasiaLabel(text = turn.message, sizeSp = 16, maxLines = 80, lineHeightSp = 24, trackingSp = -0.1f)
        }
    }
}

@Composable
private fun LookupTrustRow(fromOfflineCache: Boolean) {
    val colors = AnastasiaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnastasiaIcon(iconRes = AnastasiaIcons.ShieldCheck, sizeDp = 16, tint = colors.muted)
        Spacer(modifier = Modifier.width(6.dp))
        AnastasiaLabel(text = "Spoiler-free", sizeSp = 12, color = colors.muted)
        Spacer(modifier = Modifier.width(15.dp))
        AnastasiaIcon(iconRes = AnastasiaIcons.Bookmark, sizeDp = 15, tint = colors.muted)
        Spacer(modifier = Modifier.width(6.dp))
        AnastasiaLabel(
            text = if (fromOfflineCache) "Loaded offline" else "Saved offline",
            sizeSp = 12,
            color = colors.muted,
        )
    }
}

@Composable
private fun ChaptersSheetContent(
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
                    sizeSp = 12,
                    color = colors.muted,
                    modifier = Modifier.width(38.dp),
                )
                AnastasiaLabel(
                    text = chapter.title,
                    sizeSp = 15,
                    weight = if (currentIndex == index) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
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
private fun TypographySheetContent(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onToggleTheme: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        AnastasiaSheetHeader(title = "Reading", onDismiss = viewModel::dismissUtilitySheet)
        Spacer(modifier = Modifier.height(16.dp))
        TypefaceSelectorRow(useSerif = state.useSerif, onSelectSerif = viewModel::setUseSerif)
        Spacer(modifier = Modifier.height(12.dp))
        StepperRow(
            label = "Text size",
            value = "${state.fontSizeSp}",
            canDecrease = state.fontSizeSp > 16,
            canIncrease = state.fontSizeSp < 32,
            onStep = viewModel::adjustFontSize,
        )
        StepperRow(
            label = "Line spacing",
            value = String.format(Locale.US, "%.2f", state.lineSpacingPercent / 100f),
            canDecrease = state.lineSpacingPercent > 125,
            canIncrease = state.lineSpacingPercent < 195,
            onStep = viewModel::adjustLineSpacing,
        )
        Spacer(modifier = Modifier.height(16.dp))
        ThemeSegmentedToggle(isDark = colors.isDark, onToggleTheme = onToggleTheme)
        Spacer(modifier = Modifier.height(12.dp))
        AnastasiaPillButton(text = "Done", onClick = viewModel::dismissUtilitySheet)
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
                    AnastasiaLabel(text = "Inter", sizeSp = 17, color = foreground)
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
        AnastasiaLabel(text = label, sizeSp = 15, weight = FontWeight.Medium, modifier = Modifier.weight(1f))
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
        AnastasiaLabel(text = value, sizeSp = 14, modifier = Modifier.width(58.dp), center = true)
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
        val left by animateDpAsState(if (isDark) cell else 0.dp, spring(0.72f, 410f), label = "ReaderTheme")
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
                    AnastasiaLabel(text = if (nightOption) "Dark" else "Light", sizeSp = 14, weight = FontWeight.Medium)
                }
            }
        }
    }
}
