package com.anastasia.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anastasia.core.ai.LookupOrchestrator
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookRepository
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

    fun setGranularity(granularity: SelectionGranularity) {
        mutableUiState.update { it.copy(granularity = granularity) }
    }

    fun toggleImmersive() {
        mutableUiState.update { it.copy(isImmersive = !it.isImmersive) }
    }

    fun openUtilitySheet(sheet: ReaderUtilitySheet) {
        mutableUiState.update {
            it.copy(
                utilitySheet = sheet,
                lookupState = LookupSheetState.Hidden,
                activeSelection = null,
            )
        }
    }

    fun dismissUtilitySheet() {
        mutableUiState.update { it.copy(utilitySheet = null) }
    }

    fun setUseSerif(useSerif: Boolean) {
        mutableUiState.update { it.copy(useSerif = useSerif) }
    }

    fun adjustFontSize(delta: Int) {
        mutableUiState.update {
            it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(MIN_FONT_SP, MAX_FONT_SP))
        }
    }

    fun adjustLineSpacing(deltaSteps: Int) {
        mutableUiState.update {
            val next = (it.lineSpacingPercent + deltaSteps * 10).coerceIn(MIN_LEADING_PCT, MAX_LEADING_PCT)
            it.copy(lineSpacingPercent = next)
        }
    }

    fun selectChapter(chapterIndex: Int) {
        val book = mutableUiState.value.book ?: return
        if (chapterIndex in book.chapters.indices) {
            goToChapter(ChapterIndex(chapterIndex))
        }
    }

    fun nextChapter() {
        val state = mutableUiState.value
        val book = state.book ?: return
        val nextIndex = state.currentChapterIndex.value + 1
        if (nextIndex < book.chapters.size) {
            goToChapter(ChapterIndex(nextIndex))
        }
    }

    fun previousChapter() {
        val state = mutableUiState.value
        val prevIndex = state.currentChapterIndex.value - 1
        if (prevIndex >= 0) {
            goToChapter(ChapterIndex(prevIndex))
        }
    }

    fun onTextTapped(charOffset: Int) {
        resolveAndExplain(charOffset, mutableUiState.value.granularity)
    }

    fun onWordTapped(charOffset: Int) {
        resolveAndExplain(charOffset, SelectionGranularity.WORD)
    }

    fun onSentenceDoubleTapped(charOffset: Int) {
        resolveAndExplain(charOffset, SelectionGranularity.SENTENCE)
    }

    fun onPhraseSelected(
        startOffset: Int,
        endOffset: Int,
    ) {
        val state = mutableUiState.value
        val book = state.book ?: return
        val chapter = book.chapters.getOrNull(state.currentChapterIndex.value) ?: return
        val selection = PassageSelectionResolver.resolveRange(chapter, startOffset, endOffset) ?: return
        triggerLookup(book, selection)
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

    fun dismissLookup() {
        mutableUiState.update {
            it.copy(
                activeSelection = null,
                lookupState = LookupSheetState.Hidden,
                followUpDraft = "",
                followUpError = null,
            )
        }
    }

    private fun resolveAndExplain(
        charOffset: Int,
        granularity: SelectionGranularity,
    ) {
        val state = mutableUiState.value
        val book = state.book ?: return
        val chapter = book.chapters.getOrNull(state.currentChapterIndex.value) ?: return
        val selection = PassageSelectionResolver.resolve(chapter, charOffset, granularity) ?: return
        triggerLookup(book, selection)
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

    private fun goToChapter(index: ChapterIndex) {
        val book = mutableUiState.value.book ?: return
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
        const val MIN_FONT_SP = 16
        const val MAX_FONT_SP = 32
        const val MIN_LEADING_PCT = 125
        const val MAX_LEADING_PCT = 195
        const val MAX_FOLLOW_UP_CHARS = 1600
    }
}
