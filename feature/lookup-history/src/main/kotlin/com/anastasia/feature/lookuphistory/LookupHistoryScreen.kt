package com.anastasia.feature.lookuphistory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.anastasia.core.model.BookId
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.SelectionKind
import com.anastasia.core.model.TurnRole
import com.anastasia.core.ui.AnastasiaBackdrop
import com.anastasia.core.ui.AnastasiaGhostButton
import com.anastasia.core.ui.AnastasiaGlassBar
import com.anastasia.core.ui.AnastasiaGlassCard
import com.anastasia.core.ui.AnastasiaPillBadge
import com.anastasia.core.ui.AnastasiaPrimaryButton
import com.anastasia.core.ui.AnastasiaSpacing
import com.anastasia.core.ui.AnastasiaTextField
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.ThemeToggleButton

private data class LookupHistoryActions(
    val onBack: () -> Unit,
    val onOpenBook: (BookId) -> Unit,
    val onToggleTheme: () -> Unit,
    val onSearchChange: (String) -> Unit,
    val onSelectBook: (BookId?) -> Unit,
    val onSelectKind: (SelectionKind?) -> Unit,
    val onToggleExpanded: (LookupId) -> Unit,
    val onFollowUpDraftChange: (String) -> Unit,
    val onSubmitFollowUp: (LookupEntry) -> Unit,
)

@Composable
fun LookupHistoryScreen(
    viewModel: LookupHistoryViewModel,
    onBack: () -> Unit,
    onOpenBook: (BookId) -> Unit,
    onToggleTheme: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val actions =
        LookupHistoryActions(
            onBack = onBack,
            onOpenBook = onOpenBook,
            onToggleTheme = onToggleTheme,
            onSearchChange = viewModel::onSearchQueryChange,
            onSelectBook = viewModel::selectBookFilter,
            onSelectKind = viewModel::selectKindFilter,
            onToggleExpanded = viewModel::toggleExpanded,
            onFollowUpDraftChange = viewModel::onFollowUpDraftChange,
            onSubmitFollowUp = viewModel::submitFollowUp,
        )

    AnastasiaBackdrop {
        Column(modifier = Modifier.fillMaxSize().padding(AnastasiaSpacing.Screen)) {
            LookupHistoryTopBar(totalCount = state.allEntries.size, actions = actions)
            Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
            LookupFilterSection(state = state, actions = actions)
            Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
            LookupHistoryList(state = state, actions = actions, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun LookupHistoryTopBar(
    totalCount: Int,
    actions: LookupHistoryActions,
) {
    val colors = AnastasiaTheme.colors
    AnastasiaGlassBar(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaGhostButton(text = "Library", onClick = actions.onBack)
            Row(
                horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Saved Lookups", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                AnastasiaPillBadge(text = totalCount.toString())
            }
            ThemeToggleButton(isDark = colors.isDark, onToggle = actions.onToggleTheme)
        }
    }
}

@Composable
private fun LookupFilterSection(
    state: LookupHistoryUiState,
    actions: LookupHistoryActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small)) {
        AnastasiaTextField(
            value = state.searchQuery,
            onValueChange = actions.onSearchChange,
            placeholder = "Search saved words, sentences, or books",
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small),
        ) {
            AnastasiaPillBadge(
                text = "All Types",
                active = state.selectedKind == null,
                modifier = Modifier.clickable { actions.onSelectKind(null) },
            )
            SelectionKind.entries.forEach { kind ->
                AnastasiaPillBadge(
                    text = kind.name.lowercase().replaceFirstChar { it.uppercase() },
                    active = state.selectedKind == kind,
                    modifier = Modifier.clickable { actions.onSelectKind(kind) },
                )
            }
        }
        if (state.books.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small),
            ) {
                AnastasiaPillBadge(
                    text = "All Books",
                    active = state.selectedBookId == null,
                    modifier = Modifier.clickable { actions.onSelectBook(null) },
                )
                state.books.forEach { book ->
                    AnastasiaPillBadge(
                        text = book.title,
                        active = state.selectedBookId == book.id,
                        modifier = Modifier.clickable { actions.onSelectBook(book.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LookupHistoryList(
    state: LookupHistoryUiState,
    actions: LookupHistoryActions,
    modifier: Modifier,
) {
    val colors = AnastasiaTheme.colors
    if (state.filteredEntries.isEmpty()) {
        AnastasiaGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text =
                    if (state.allEntries.isEmpty()) {
                        "No saved lookups yet. Tap any word or sentence while reading to save it offline."
                    } else {
                        "No saved lookups match your current filter."
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
    } else {
        LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Medium)) {
            items(state.filteredEntries, key = { it.id.value }) { entry ->
                LookupEntryCard(
                    entry = entry,
                    expanded = state.expandedLookupId == entry.id,
                    state = state,
                    actions = actions,
                )
            }
        }
    }
}

@Composable
private fun LookupEntryCard(
    entry: LookupEntry,
    expanded: Boolean,
    state: LookupHistoryUiState,
    actions: LookupHistoryActions,
) {
    val colors = AnastasiaTheme.colors
    AnastasiaGlassCard(
        modifier = Modifier.fillMaxWidth().clickable { actions.onToggleExpanded(entry.id) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = entry.bookTitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            AnastasiaPillBadge(text = entry.kind.name.lowercase().replaceFirstChar { it.uppercase() })
        }
        Spacer(modifier = Modifier.height(AnastasiaSpacing.ExtraSmall))
        Text(
            text = entry.selection.selectedText,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(AnastasiaSpacing.ExtraSmall))
        Text(
            text = entry.explanation.plainMeaning,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )
        val note = entry.explanation.literaryOrHistoricalNote
        if (note != null) {
            Spacer(modifier = Modifier.height(AnastasiaSpacing.ExtraSmall))
            Text(text = note, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        if (expanded) {
            LookupFollowUpSection(entry = entry, state = state, actions = actions)
        }
    }
}

@Composable
private fun LookupFollowUpSection(
    entry: LookupEntry,
    state: LookupHistoryUiState,
    actions: LookupHistoryActions,
) {
    val colors = AnastasiaTheme.colors
    if (entry.followUpTurns.isNotEmpty()) {
        Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
        Column(verticalArrangement = Arrangement.spacedBy(AnastasiaSpacing.ExtraSmall)) {
            entry.followUpTurns.forEach { turn ->
                val prefix = if (turn.role == TurnRole.READER) "You: " else "Guide: "
                Text(
                    text = prefix + turn.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (turn.role == TurnRole.READER) colors.textPrimary else colors.textMuted,
                )
            }
        }
    }
    if (state.followUpError != null) {
        Spacer(modifier = Modifier.height(AnastasiaSpacing.ExtraSmall))
        Text(text = state.followUpError, style = MaterialTheme.typography.bodySmall, color = colors.destructive)
    }
    Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaTextField(
            value = state.followUpDraft,
            onValueChange = actions.onFollowUpDraftChange,
            placeholder = "Ask follow-up...",
            modifier = Modifier.weight(1f),
        )
        AnastasiaPrimaryButton(
            text = if (state.isSubmittingFollowUp) "..." else "Ask",
            onClick = { actions.onSubmitFollowUp(entry) },
            enabled = !state.isSubmittingFollowUp && state.followUpDraft.isNotBlank(),
        )
    }
    Spacer(modifier = Modifier.height(AnastasiaSpacing.Small))
    AnastasiaGhostButton(text = "Open Book", onClick = { actions.onOpenBook(entry.bookId) })
}
