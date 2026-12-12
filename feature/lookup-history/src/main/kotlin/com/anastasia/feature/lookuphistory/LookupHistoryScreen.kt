package com.anastasia.feature.lookuphistory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.TurnRole
import com.anastasia.core.ui.AnastasiaBookJacket
import com.anastasia.core.ui.AnastasiaDivider
import com.anastasia.core.ui.AnastasiaEmptyState
import com.anastasia.core.ui.AnastasiaIcon
import com.anastasia.core.ui.AnastasiaIcons
import com.anastasia.core.ui.AnastasiaLabel
import com.anastasia.core.ui.AnastasiaLabelStyle
import com.anastasia.core.ui.AnastasiaSearchField
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.AnastasiaThemeAction
import com.anastasia.core.ui.AnastasiaTitle
import com.anastasia.core.ui.anastasiaPress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
fun LookupHistoryScreen(
    viewModel: LookupHistoryViewModel,
    onToggleTheme: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH) }
    val todayLabel = remember(dateFormat) { dateFormat.format(Date()) }
    val yesterdayLabel = remember(dateFormat) { dateFormat.format(Date(System.currentTimeMillis() - MILLIS_PER_DAY)) }
    val grouped =
        remember(state.filteredEntries) {
            state.filteredEntries.groupBy { entry -> dateFormat.format(Date(entry.createdAtEpochMillis)) }
        }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 120.dp),
    ) {
        item {
            LookupHistoryHeader(
                state = state,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onSelectBook = viewModel::selectBookFilter,
                onToggleTheme = onToggleTheme,
            )
        }
        if (state.filteredEntries.isEmpty()) {
            item {
                LookupHistoryEmptyState(
                    hasActiveFilter = state.searchQuery.isNotBlank() || state.selectedBookId != null,
                )
            }
        }
        grouped.forEach { (dateKey, entries) ->
            item { DateGroupHeader(dateKey = dateKey, today = todayLabel, yesterday = yesterdayLabel) }
            items(entries, key = { it.id.value }) { entry ->
                SavedLookupRow(entry = entry, onClick = { viewModel.toggleExpanded(entry.id) })
                AnastasiaDivider()
            }
        }
    }
}

@Composable
private fun LookupHistoryHeader(
    state: LookupHistoryUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectBook: (BookId?) -> Unit,
    onToggleTheme: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AnastasiaTitle(text = "Saved lookups", sizeSp = 35, modifier = Modifier.weight(1f).offset(y = 3.dp))
        AnastasiaThemeAction(onToggleTheme = onToggleTheme)
    }
    Spacer(modifier = Modifier.height(22.dp))
    AnastasiaSearchField(
        value = state.searchQuery,
        hint = "Search saved lookups",
        onValueChange = onSearchQueryChange,
    )
    Spacer(modifier = Modifier.height(17.dp))
    BookFilterRow(
        books = state.books,
        selectedBookId = state.selectedBookId,
        onSelectBook = onSelectBook,
    )
}

@Composable
private fun LookupHistoryEmptyState(hasActiveFilter: Boolean) {
    if (hasActiveFilter) {
        AnastasiaEmptyState(title = "No matches", body = "Try another word or clear your search.")
    } else {
        AnastasiaEmptyState(
            title = "No lookups yet",
            body = "Tap a word or sentence in the reader to save its explanation here.",
        )
    }
}

@Composable
private fun BookFilterRow(
    books: List<Book>,
    selectedBookId: BookId?,
    onSelectBook: (BookId?) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        FilterChipPill(
            label = "All books",
            selected = selectedBookId == null,
            onClick = { onSelectBook(null) },
        )
        books.forEach { book ->
            FilterChipPill(
                label = book.title,
                selected = selectedBookId == book.id,
                onClick = { onSelectBook(book.id) },
            )
        }
    }
    Spacer(modifier = Modifier.height(if (books.isEmpty()) 4.dp else 2.dp))
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    Box(
        modifier =
            Modifier
                .height(37.dp)
                .background(if (selected) colors.ink else colors.soft, CircleShape)
                .anastasiaPress(onClick = onClick)
                .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnastasiaLabel(
            text = label,
            color = if (selected) colors.canvas else colors.ink,
            style = AnastasiaLabelStyle(sizeSp = 13, weight = FontWeight.Medium),
        )
    }
}

@Composable
private fun DateGroupHeader(
    dateKey: String,
    today: String,
    yesterday: String,
) {
    val label =
        when (dateKey) {
            today -> "TODAY"
            yesterday -> "YESTERDAY"
            else -> dateKey.uppercase(Locale.ENGLISH)
        }
    Spacer(modifier = Modifier.height(27.dp))
    AnastasiaLabel(
        text = label,
        color = AnastasiaTheme.colors.muted,
        style = AnastasiaLabelStyle(sizeSp = 11, weight = FontWeight.SemiBold, trackingSp = 1.25f),
    )
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun SavedLookupRow(
    entry: LookupEntry,
    onClick: () -> Unit,
) {
    val colors = AnastasiaTheme.colors
    val followUpCount = entry.followUpTurns.count { it.role == TurnRole.READER }
    Row(
        modifier = Modifier.fillMaxWidth().anastasiaPress(onClick = onClick).padding(vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnastasiaBookJacket(
            bookKey = entry.bookId.value,
            title = entry.bookTitle,
            modifier = Modifier.width(48.dp),
            small = true,
        )
        Spacer(modifier = Modifier.width(15.dp))
        Column(modifier = Modifier.weight(1f)) {
            AnastasiaTitle(text = entry.selection.selectedText, sizeSp = 22, maxLines = 2)
            Spacer(modifier = Modifier.height(3.dp))
            AnastasiaLabel(
                text = "${entry.bookTitle}  ·  Ch. ${entry.selection.chapterIndex.value + 1}",
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 12),
            )
            Spacer(modifier = Modifier.height(6.dp))
            AnastasiaLabel(
                text = entry.explanation.plainMeaning,
                color = colors.muted,
                style = AnastasiaLabelStyle(sizeSp = 13, maxLines = 2, lineHeightSp = 18),
            )
            if (followUpCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnastasiaIcon(iconRes = AnastasiaIcons.Message, sizeDp = 14, tint = colors.ink)
                    Spacer(modifier = Modifier.width(5.dp))
                    AnastasiaLabel(
                        text = if (followUpCount == 1) "1 follow-up" else "$followUpCount follow-ups",
                        style = AnastasiaLabelStyle(sizeSp = 11, weight = FontWeight.Medium),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        AnastasiaIcon(iconRes = AnastasiaIcons.ChevronRight, sizeDp = 18, tint = colors.muted)
    }
}
