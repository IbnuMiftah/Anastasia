package com.anastasia.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.TurnRole
import com.anastasia.core.ui.AnastasiaCloseButton
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaMark
import com.anastasia.core.ui.AnastasiaSearchField
import com.anastasia.core.ui.AnastasiaSheetOverlay
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.SearchFieldAction
import com.anastasia.core.ui.rememberAnastasiaHaptics

private const val LONG_SELECTION_THRESHOLD = 46
private const val LONG_SELECTION_TITLE_SP = 23
private const val SHORT_SELECTION_TITLE_SP = 32
private const val BODY_TRACKING_SP = -0.1f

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
    val dismissUtility = { viewModel.onReaderAction(ReaderAction.SetUtilitySheet(null)) }
    LaunchedEffect(hasLookup) {
        if (hasLookup) {
            haptics.longPress()
        }
    }
    AnastasiaSheetOverlay(
        visible = hasLookup || hasUtility,
        onDismiss = { if (hasLookup) viewModel.onReaderAction(ReaderAction.DismissLookup) else dismissUtility() },
        modifier = Modifier.navigationBarsPadding(),
        lightScrim = hasLookup,
    ) {
        when {
            hasLookup -> ReaderLookupSheetContent(state = state, viewModel = viewModel)
            state.utilitySheet == ReaderUtilitySheet.Chapters ->
                ChaptersSheetContent(
                    book = book,
                    currentIndex = state.currentChapterIndex.value,
                    onSelectChapter = { viewModel.onReaderAction(ReaderAction.SelectChapter(it)) },
                    onDismiss = dismissUtility,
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
    LookupSheetHeader(onDismiss = { viewModel.onReaderAction(ReaderAction.DismissLookup) })
    when (val lookup = state.lookupState) {
        LookupSheetState.Hidden -> Unit
        is LookupSheetState.Loading -> {
            Spacer(modifier = Modifier.height(18.dp))
            AnastasiaTitle(text = lookup.selectedText, sizeSp = 28, maxLines = 4)
            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.ink)
                Spacer(modifier = Modifier.width(10.dp))
                AnastasiaLabel(
                    text = "Explaining without spoilers…",
                    color = colors.muted,
                    style = AnastasiaLabelStyle(sizeSp = 14),
                )
            }
        }
        is LookupSheetState.OfflineUnavailable -> {
            Spacer(modifier = Modifier.height(18.dp))
            AnastasiaTitle(text = lookup.selectedText, sizeSp = 28, maxLines = 4)
            Spacer(modifier = Modifier.height(10.dp))
            AnastasiaLabel(
                text = lookup.message,
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 15, maxLines = 6, lineHeightSp = 22),
            )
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
        LookupPrimaryExplanation(entry = entry, fromOfflineCache = fromOfflineCache)
        ReaderFollowUpTurns(turns = entry.followUpTurns)
        if (state.followUpError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AnastasiaLabel(
                text = state.followUpError,
                color = colors.destructive,
                style = AnastasiaLabelStyle(sizeSp = 13, maxLines = 4),
            )
        }
        Spacer(modifier = Modifier.height(21.dp))
    }
    AnastasiaSearchField(
        value = state.followUpDraft,
        hint = "Ask a follow-up…",
        onValueChange = viewModel::onFollowUpDraftChange,
        action =
            SearchFieldAction.Send(
                enabled = !state.isSubmittingFollowUp && state.followUpDraft.isNotBlank(),
                onSend = {
                    focus.clearFocus()
                    viewModel.submitFollowUp()
                },
            ),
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
                AnastasiaLabel(
                    text = turn.message,
                    color = colors.canvas,
                    style = AnastasiaLabelStyle(sizeSp = 15, maxLines = 30),
                )
            }
        } else {
            AnastasiaLabel(
                text = turn.message,
                style =
                    AnastasiaLabelStyle(
                        sizeSp = 16,
                        maxLines = 80,
                        trackingSp = BODY_TRACKING_SP,
                        lineHeightSp = 24,
                    ),
            )
        }
    }
}

@Composable
private fun LookupTrustRow(fromOfflineCache: Boolean) {
    val colors = AnastasiaTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnastasiaIcon(iconRes = AnastasiaIcons.ShieldCheck, sizeDp = 16, tint = colors.muted)
        Spacer(modifier = Modifier.width(6.dp))
        AnastasiaLabel(text = "Spoiler-free", color = colors.muted, style = AnastasiaLabelStyle(sizeSp = 12))
        Spacer(modifier = Modifier.width(15.dp))
        AnastasiaIcon(iconRes = AnastasiaIcons.Bookmark, sizeDp = 15, tint = colors.muted)
        Spacer(modifier = Modifier.width(6.dp))
        AnastasiaLabel(
            text = if (fromOfflineCache) "Loaded offline" else "Saved offline",
            color = colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 12),
        )
    }
}

@Composable
private fun LookupSheetHeader(onDismiss: () -> Unit) {
    val colors = AnastasiaTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AnastasiaMark(widthDp = 23)
        Spacer(modifier = Modifier.width(9.dp))
        AnastasiaLabel(text = "Anastasia", style = AnastasiaLabelStyle(sizeSp = 14, weight = FontWeight.SemiBold))
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier =
                Modifier
                    .background(colors.ink.copy(alpha = 0.065f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            AnastasiaLabel(
                text = "AI",
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 10, weight = FontWeight.Medium),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        AnastasiaCloseButton(onDismiss = onDismiss)
    }
}

@Composable
private fun LookupPrimaryExplanation(
    entry: LookupEntry,
    fromOfflineCache: Boolean,
) {
    val colors = AnastasiaTheme.colors
    val titleSizeSp =
        if (entry.selection.selectedText.length > LONG_SELECTION_THRESHOLD) {
            LONG_SELECTION_TITLE_SP
        } else {
            SHORT_SELECTION_TITLE_SP
        }
    Spacer(modifier = Modifier.height(18.dp))
    AnastasiaTitle(text = entry.selection.selectedText, sizeSp = titleSizeSp, maxLines = Int.MAX_VALUE)
    Spacer(modifier = Modifier.height(10.dp))
    AnastasiaLabel(
        text = entry.explanation.plainMeaning,
        style = AnastasiaLabelStyle(sizeSp = 16, maxLines = 80, trackingSp = BODY_TRACKING_SP, lineHeightSp = 24),
    )
    entry.explanation.literaryOrHistoricalNote?.let { note ->
        Spacer(modifier = Modifier.height(8.dp))
        AnastasiaLabel(
            text = note,
            color = colors.muted,
            style = AnastasiaLabelStyle(sizeSp = 14, maxLines = 20, lineHeightSp = 20),
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    LookupTrustRow(fromOfflineCache = fromOfflineCache)
}
