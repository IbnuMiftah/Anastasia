package com.anastasia.feature.lookuphistory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.BookId
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.TurnRole
import com.anastasia.core.ui.AnastasiaBookJacket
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
import com.anastasia.core.ui.anastasiaPress

private const val LONG_SELECTION_THRESHOLD = 46
private const val LONG_SELECTION_TITLE_SP = 23
private const val SHORT_SELECTION_TITLE_SP = 32
private const val BODY_TRACKING_SP = -0.1f

@Composable
fun BoxScope.LookupHistorySheetHost(
    viewModel: LookupHistoryViewModel,
    onOpenBook: (BookId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val activeEntry = state.allEntries.firstOrNull { it.id == state.expandedLookupId }
    AnastasiaSheetOverlay(
        visible = activeEntry != null,
        onDismiss = {
            if (activeEntry != null) {
                viewModel.toggleExpanded(activeEntry.id)
            }
        },
        modifier = modifier,
    ) {
        if (activeEntry != null) {
            SavedLookupConversationSheet(
                entry = activeEntry,
                state = state,
                viewModel = viewModel,
                onOpenBook = { bookId ->
                    viewModel.toggleExpanded(activeEntry.id)
                    onOpenBook(bookId)
                },
            )
        }
    }
}

@Composable
private fun ColumnScope.SavedLookupConversationSheet(
    entry: LookupEntry,
    state: LookupHistoryUiState,
    viewModel: LookupHistoryViewModel,
    onOpenBook: (BookId) -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    LaunchedEffect(entry.followUpTurns.size) {
        if (entry.followUpTurns.isNotEmpty()) {
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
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
                text = "Saved",
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 10, weight = FontWeight.Medium),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        AnastasiaCloseButton(onDismiss = { viewModel.toggleExpanded(entry.id) })
    }
    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
        SavedLookupSheetBody(entry = entry, followUpError = state.followUpError, onOpenBook = onOpenBook)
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
                    viewModel.submitFollowUp(entry)
                },
            ),
    )
}

@Composable
private fun ColumnScope.SavedLookupSheetBody(
    entry: LookupEntry,
    followUpError: String?,
    onOpenBook: (BookId) -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Spacer(modifier = Modifier.height(18.dp))
    AnastasiaTitle(
        text = entry.selection.selectedText,
        sizeSp =
            if (entry.selection.selectedText.length > LONG_SELECTION_THRESHOLD) {
                LONG_SELECTION_TITLE_SP
            } else {
                SHORT_SELECTION_TITLE_SP
            },
        maxLines = Int.MAX_VALUE,
    )
    Spacer(modifier = Modifier.height(10.dp))
    AnastasiaLabel(
        text = entry.explanation.plainMeaning,
        style = AnastasiaLabelStyle(sizeSp = 16, maxLines = 80, trackingSp = BODY_TRACKING_SP, lineHeightSp = 24),
    )
    Spacer(modifier = Modifier.height(15.dp))
    ReturnToBookRow(entry = entry, onOpenBook = onOpenBook)
    SavedLookupFollowUpTurns(turns = entry.followUpTurns)
    if (followUpError != null) {
        Spacer(modifier = Modifier.height(10.dp))
        AnastasiaLabel(
            text = followUpError,
            color = colors.destructive,
            style = AnastasiaLabelStyle(sizeSp = 13, maxLines = 4),
        )
    }
    Spacer(modifier = Modifier.height(21.dp))
}

@Composable
private fun ReturnToBookRow(
    entry: LookupEntry,
    onOpenBook: (BookId) -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .anastasiaPress { onOpenBook(entry.bookId) }
                .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaBookJacket(
            bookKey = entry.bookId.value,
            title = entry.bookTitle,
            modifier = Modifier.width(28.dp),
            small = true,
        )
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaLabel(text = entry.bookTitle, style = AnastasiaLabelStyle(sizeSp = 14, weight = FontWeight.Medium))
            AnastasiaLabel(
                text = "Return to chapter ${entry.selection.chapterIndex.value + 1}",
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 12),
            )
        }
        AnastasiaIcon(iconRes = AnastasiaIcons.ArrowUpRight, sizeDp = 18, tint = colors.ink)
    }
}

@Composable
private fun ColumnScope.SavedLookupFollowUpTurns(turns: List<FollowUpTurn>) {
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
