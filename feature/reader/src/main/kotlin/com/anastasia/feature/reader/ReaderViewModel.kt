package com.anastasia.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anastasia.core.ai.LookupOrchestrator
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.TextSelection
import com.anastasia.core.reader.PassageSelectionResolver
import com.anastasia.core.reader.SelectionGranularity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReaderUtilitySheet {
    Chapters,
    Typography,
}

sealed interface ReaderAction {
    data object ToggleImmersive : ReaderAction

    data object PreviousChapter : ReaderAction

    data class SetUtilitySheet(val sheet: ReaderUtilitySheet?) : ReaderAction

    data class SetUseSerif(val useSerif: Boolean) : ReaderAction

    data class AdjustFontSize(val delta: Int) : ReaderAction

    data class AdjustLineSpacing(val deltaSteps: Int) : ReaderAction

    data class SelectChapter(val chapterIndex: Int) : ReaderAction

    data class TapWord(val charOffset: Int) : ReaderAction

    data class DoubleTapSentence(val charOffset: Int) : ReaderAction

    data class SelectPhrase(val startOffset: Int, val endOffset: Int) : ReaderAction

    data object DismissLookup : ReaderAction
}

internal data class ReaderProgressCallbacks(
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onOpenChapters: () -> Unit,
)

data class ReaderUiState(
    val book: Book? = null,
    val currentChapterIndex: ChapterIndex = ChapterIndex(0),
    val granularity: SelectionGranularity = SelectionGranularity.WORD,
    val activeSelection: TextSelection? = null,
    val lookupState: LookupSheetState = LookupSheetState.Hidden,
    val utilitySheet: ReaderUtilitySheet? = null,
    val isImmersive: Boolean = false,
    val useSerif: Boolean = true,
    val fontSizeSp: Int = 21,
    val lineSpacingPercent: Int = 155,
    val followUpDraft: String = "",
    val isSubmittingFollowUp: Boolean = false,
    val followUpError: String? = null,
    val loadError: String? = null,
)

class ReaderViewModel(
    private val bookRepository: BookRepository,
    private val lookupOrchestrator: LookupOrchestrator,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = mutableUiState.asStateFlow()

    fun loadBook(bookId: BookId) {
        viewModelScope.launch {
            val loaded = bookRepository.getBook(bookId)
            if (loaded == null) {
                mutableUiState.update { it.copy(loadError = "Book not found offline.") }
            } else {
                mutableUiState.update {
                    it.copy(
                        book = loaded,
                        currentChapterIndex = loaded.currentPosition.chapterIndex,
                        activeSelection = null,
                        lookupState = LookupSheetState.Hidden,
                        utilitySheet = null,
                        isImmersive = false,
                        loadError = null,
                    )
                }
            }
        }
    }

    fun onReaderAction(action: ReaderAction) {
        when (action) {
            ReaderAction.PreviousChapter -> goToChapter(mutableUiState.value.currentChapterIndex.value - 1)
            is ReaderAction.SelectChapter -> goToChapter(action.chapterIndex)
            else -> dispatchNonNavAction(action)
        }
    }

    private fun dispatchNonNavAction(action: ReaderAction) {
        val lookup = resolveLookupAction(mutableUiState.value, action)
        if (lookup != null) {
            triggerLookup(lookup.first, lookup.second)
        } else {
            mutableUiState.update { current -> applyUiStateAction(current, action) ?: current }
        }
    }

    fun nextChapter() {
        goToChapter(mutableUiState.value.currentChapterIndex.value + 1)
    }

    fun onTextTapped(charOffset: Int) {
        resolveChapterSelection(mutableUiState.value) { chapter ->
            PassageSelectionResolver.resolve(chapter, charOffset, mutableUiState.value.granularity)
        }?.let { (book, selection) -> triggerLookup(book, selection) }
    }

    fun onFollowUpDraftChange(draft: String) {
        mutableUiState.update { it.copy(followUpDraft = draft.take(MAX_FOLLOW_UP_CHARS), followUpError = null) }
    }

    fun submitFollowUp() {
        val state = mutableUiState.value
        val book = state.book
        val ready = state.lookupState as? LookupSheetState.Ready
        val question = state.followUpDraft.trim()
        val canSubmit = !state.isSubmittingFollowUp && question.isNotEmpty()
        if (!canSubmit || book == null || ready == null) return

        mutableUiState.update { it.copy(isSubmittingFollowUp = true, followUpError = null) }
        viewModelScope.launch {
            val result = lookupOrchestrator.askFollowUp(book, ready.entry, question)
            mutableUiState.update { current ->
                result.fold(
                    onSuccess = { updatedEntry ->
                        current.copy(
                            lookupState = LookupSheetState.Ready(updatedEntry, fromOfflineCache = false),
                            followUpDraft = "",
                            isSubmittingFollowUp = false,
                        )
                    },
                    onFailure = { error ->
                        current.copy(
                            isSubmittingFollowUp = false,
                            followUpError = error.message ?: "Unable to answer follow-up while offline.",
                        )
                    },
                )
            }
        }
    }

    private fun triggerLookup(
        book: Book,
        selection: TextSelection,
    ) {
        mutableUiState.update {
            it.copy(
                activeSelection = selection,
                utilitySheet = null,
                lookupState = LookupSheetState.Loading(selection.selectedText),
                followUpDraft = "",
                followUpError = null,
            )
        }
        viewModelScope.launch {
            val result = lookupOrchestrator.lookup(book, selection)
            mutableUiState.update { it.copy(lookupState = result) }
        }
    }

    private fun goToChapter(targetIndex: Int) {
        val book = mutableUiState.value.book ?: return
        if (targetIndex !in book.chapters.indices) return
        val index = ChapterIndex(targetIndex)
        val position = ReadingPosition(chapterIndex = index, characterOffset = CharacterOffset(0))
        mutableUiState.update {
            it.copy(
                currentChapterIndex = index,
                activeSelection = null,
                lookupState = LookupSheetState.Hidden,
                utilitySheet = null,
            )
        }
        viewModelScope.launch {
            bookRepository.updatePosition(book.id, position)
        }
    }

    private companion object {
        const val MAX_FOLLOW_UP_CHARS = 1600
    }
}

private const val MIN_FONT_SP = 16
private const val MAX_FONT_SP = 32
private const val MIN_LEADING_PCT = 125
private const val MAX_LEADING_PCT = 195
private const val LEADING_STEP_PCT = 10

private fun applyUiStateAction(
    state: ReaderUiState,
    action: ReaderAction,
): ReaderUiState? =
    when (action) {
        ReaderAction.ToggleImmersive -> state.copy(isImmersive = !state.isImmersive)
        is ReaderAction.SetUtilitySheet ->
            if (action.sheet != null) {
                state.copy(utilitySheet = action.sheet, lookupState = LookupSheetState.Hidden, activeSelection = null)
            } else {
                state.copy(utilitySheet = null)
            }
        is ReaderAction.SetUseSerif -> state.copy(useSerif = action.useSerif)
        is ReaderAction.AdjustFontSize ->
            state.copy(fontSizeSp = (state.fontSizeSp + action.delta).coerceIn(MIN_FONT_SP, MAX_FONT_SP))
        is ReaderAction.AdjustLineSpacing -> {
            val deltaPct = action.deltaSteps * LEADING_STEP_PCT
            val next = (state.lineSpacingPercent + deltaPct).coerceIn(MIN_LEADING_PCT, MAX_LEADING_PCT)
            state.copy(lineSpacingPercent = next)
        }
        ReaderAction.DismissLookup ->
            state.copy(
                activeSelection = null,
                lookupState = LookupSheetState.Hidden,
                followUpDraft = "",
                followUpError = null,
            )
        else -> null
    }

private fun resolveLookupAction(
    state: ReaderUiState,
    action: ReaderAction,
): Pair<Book, TextSelection>? =
    when (action) {
        is ReaderAction.TapWord ->
            resolveChapterSelection(state) {
                PassageSelectionResolver.resolve(it, action.charOffset, SelectionGranularity.WORD)
            }
        is ReaderAction.DoubleTapSentence ->
            resolveChapterSelection(state) {
                PassageSelectionResolver.resolve(it, action.charOffset, SelectionGranularity.SENTENCE)
            }
        is ReaderAction.SelectPhrase ->
            resolveChapterSelection(state) {
                PassageSelectionResolver.resolveRange(it, action.startOffset, action.endOffset)
            }
        else -> null
    }

private fun resolveChapterSelection(
    state: ReaderUiState,
    resolver: (Chapter) -> TextSelection?,
): Pair<Book, TextSelection>? =
    state.book?.let { book ->
        book.chapters.getOrNull(state.currentChapterIndex.value)?.let { chapter ->
            resolver(chapter)?.let { selection -> book to selection }
        }
    }
