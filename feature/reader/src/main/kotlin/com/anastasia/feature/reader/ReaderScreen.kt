package com.anastasia.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.TextSelection
import com.anastasia.core.model.TurnRole
import com.anastasia.core.reader.SelectionGranularity
import com.anastasia.core.ui.AnastasiaBackdrop
import com.anastasia.core.ui.AnastasiaGhostButton
import com.anastasia.core.ui.AnastasiaGlassBar
import com.anastasia.core.ui.AnastasiaGlassCard
import com.anastasia.core.ui.AnastasiaGlassSheet
import com.anastasia.core.ui.AnastasiaPillBadge
import com.anastasia.core.ui.AnastasiaPrimaryButton
import com.anastasia.core.ui.AnastasiaSpacing
import com.anastasia.core.ui.AnastasiaTextField
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.ThemeToggleButton

private data class ReaderActions(
    val onBack: () -> Unit,
    val onToggleTheme: () -> Unit,
    val onSelectGranularity: (SelectionGranularity) -> Unit,
    val onPreviousChapter: () -> Unit,
    val onNextChapter: () -> Unit,
    val onTapOffset: (Int) -> Unit,
    val onFollowUpDraftChange: (String) -> Unit,
    val onSubmitFollowUp: () -> Unit,
    val onDismissLookup: () -> Unit,
)

@Composable
fun ReaderScreen(
    bookId: BookId,
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    LaunchedEffect(bookId) {
        viewModel.loadBook(bookId)
    }

    val state by viewModel.uiState.collectAsState()
    val actions =
        ReaderActions(
            onBack = onBack,
            onToggleTheme = onToggleTheme,
            onSelectGranularity = viewModel::setGranularity,
            onPreviousChapter = viewModel::previousChapter,
            onNextChapter = viewModel::nextChapter,
            onTapOffset = viewModel::onTextTapped,
            onFollowUpDraftChange = viewModel::onFollowUpDraftChange,
            onSubmitFollowUp = viewModel::submitFollowUp,
            onDismissLookup = viewModel::dismissLookup,
        )

    AnastasiaBackdrop {
        val book = state.book
        when {
            state.loadError != null -> ReaderErrorState(state.loadError.orEmpty(), actions.onBack)
            book == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            else -> ReaderBody(book = book, state = state, actions = actions)
        }
    }
}

@Composable
private fun ReaderErrorState(
    message: String,
    onBack: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().padding(AnastasiaSpacing.Screen), contentAlignment = Alignment.Center) {
        AnastasiaGlassCard {
            Text(text = message, color = AnastasiaTheme.colors.destructive)
            Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
            AnastasiaGhostButton(text = "Back to Library", onClick = onBack)
        }
    }
}

@Composable
private fun ReaderBody(
    book: Book,
    state: ReaderUiState,
    actions: ReaderActions,
) {
    val chapter = book.chapters.getOrNull(state.currentChapterIndex.value) ?: return
    val scrollState = rememberScrollState()
    LaunchedEffect(chapter.index) { scrollState.scrollTo(0) }

    Box(modifier = Modifier.fillMaxSize().padding(AnastasiaSpacing.Screen)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ReaderTopBar(book = book, chapterIndex = chapter.index.value, actions = actions)
            Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
            Column(
                modifier = Modifier.weight(1f).verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Medium),
            ) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AnastasiaTheme.colors.textPrimary,
                )
                Text(
                    text = "Tap any ${state.granularity.name.lowercase()} for a spoiler-free explanation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnastasiaTheme.colors.textMuted,
                )
                TappableChapterText(
                    chapter = chapter,
                    activeSelection = state.activeSelection,
                    onTapOffset = actions.onTapOffset,
                )
            }
            Spacer(modifier = Modifier.height(AnastasiaSpacing.Medium))
            ReaderBottomBar(
                chapterIndex = chapter.index.value,
                totalChapters = book.chapters.size,
                granularity = state.granularity,
                actions = actions,
            )
        }

        if (state.lookupState !is LookupSheetState.Hidden) {
            QuickLookupOverlay(
                state = state,
                actions = actions,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun ReaderTopBar(
    book: Book,
    chapterIndex: Int,
    actions: ReaderActions,
) {
    val colors = AnastasiaTheme.colors
    AnastasiaGlassBar(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaGhostButton(text = "Library", onClick = actions.onBack)
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = AnastasiaSpacing.Small),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = book.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(
                    text = "Chapter ${chapterIndex + 1} of ${book.chapters.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            ThemeToggleButton(isDark = colors.isDark, onToggle = actions.onToggleTheme)
        }
    }
}

@Composable
private fun TappableChapterText(
    chapter: Chapter,
    activeSelection: TextSelection?,
    onTapOffset: (Int) -> Unit,
) {
    val colors = AnastasiaTheme.colors
    var layoutResult by remember(chapter.index) { mutableStateOf<TextLayoutResult?>(null) }
    val annotated =
        remember(chapter.body, activeSelection, colors.highlightSelection) {
            buildAnnotatedString {
                append(chapter.body)
                if (activeSelection != null && activeSelection.chapterIndex == chapter.index) {
                    val start = activeSelection.startOffset.value.coerceIn(0, chapter.body.length)
                    val end = activeSelection.endOffset.value.coerceIn(start, chapter.body.length)
                    addStyle(SpanStyle(background = colors.highlightSelection), start, end)
                }
            }
        }

    BasicText(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
        onTextLayout = { layoutResult = it },
        modifier =
            Modifier
                .fillMaxWidth()
                .pointerInput(chapter.index, chapter.body) {
                    detectTapGestures { position ->
                        val offset = layoutResult?.getOffsetForPosition(position) ?: return@detectTapGestures
                        onTapOffset(offset)
                    }
                },
    )
}

@Composable
private fun ReaderBottomBar(
    chapterIndex: Int,
    totalChapters: Int,
    granularity: SelectionGranularity,
    actions: ReaderActions,
) {
    AnastasiaGlassBar(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnastasiaGhostButton(
                text = "Prev",
                onClick = actions.onPreviousChapter,
                enabled = chapterIndex > 0,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small)) {
                AnastasiaPillBadge(
                    text = "Word",
                    active = granularity == SelectionGranularity.WORD,
                    modifier = Modifier.clickable { actions.onSelectGranularity(SelectionGranularity.WORD) },
                )
                AnastasiaPillBadge(
                    text = "Sentence",
                    active = granularity == SelectionGranularity.SENTENCE,
                    modifier = Modifier.clickable { actions.onSelectGranularity(SelectionGranularity.SENTENCE) },
                )
            }
            AnastasiaGhostButton(
                text = "Next",
                onClick = actions.onNextChapter,
                enabled = chapterIndex + 1 < totalChapters,
            )
        }
    }
}

@Composable
private fun QuickLookupOverlay(
    state: ReaderUiState,
    actions: ReaderActions,
    modifier: Modifier,
) {
    val colors = AnastasiaTheme.colors
    AnastasiaGlassSheet(modifier = modifier.fillMaxWidth()) {
        when (val lookup = state.lookupState) {
            LookupSheetState.Hidden -> Unit
            is LookupSheetState.Loading -> {
                Text(text = "\"${lookup.selectedText}\"", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(AnastasiaSpacing.Small))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AnastasiaSpacing.Small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Text(text = "Explaining without spoilers...", color = colors.textMuted)
                }
            }
            is LookupSheetState.OfflineUnavailable -> {
                LookupSheetHeader(title = lookup.selectedText, badge = "Offline", onDismiss = actions.onDismissLookup)
                Spacer(modifier = Modifier.height(AnastasiaSpacing.Small))
                Text(text = lookup.message, color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
            }
            is LookupSheetState.Ready ->
                ReadyLookupContent(
                    entry = lookup.entry,
                    fromOfflineCache = lookup.fromOfflineCache,
                    state = state,
                    actions = actions,
                )
        }
    }
}

@Composable
private fun ReadyLookupContent(
    entry: LookupEntry,
    fromOfflineCache: Boolean,
    state: ReaderUiState,
    actions: ReaderActions,
) {
    val colors = AnastasiaTheme.colors
    val badge = if (fromOfflineCache) "Offline Saved" else "Gemini"
    LookupSheetHeader(title = entry.selection.selectedText, badge = badge, onDismiss = actions.onDismissLookup)
    Spacer(modifier = Modifier.height(AnastasiaSpacing.Small))
    Text(
        text = entry.explanation.plainMeaning,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textPrimary,
    )
    val note = entry.explanation.literaryOrHistoricalNote
    if (note != null) {
        Spacer(modifier = Modifier.height(AnastasiaSpacing.Small))
        Text(text = note, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
    FollowUpSection(entry = entry, state = state, actions = actions)
}

@Composable
private fun LookupSheetHeader(
    title: String,
    badge: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = AnastasiaSpacing.Small)) {
            AnastasiaPillBadge(text = badge)
            Spacer(modifier = Modifier.height(AnastasiaSpacing.ExtraSmall))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AnastasiaTheme.colors.textPrimary,
            )
        }
        AnastasiaGhostButton(text = "Close", onClick = onDismiss)
    }
}

@Composable
private fun FollowUpSection(
    entry: LookupEntry,
    state: ReaderUiState,
    actions: ReaderActions,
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
            onClick = actions.onSubmitFollowUp,
            enabled = !state.isSubmittingFollowUp && state.followUpDraft.isNotBlank(),
        )
    }
}
