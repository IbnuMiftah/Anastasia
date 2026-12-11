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

data class ReaderUiState(
    val book: Book? = null,
    val currentChapterIndex: ChapterIndex = ChapterIndex(0),
    val granularity: SelectionGranularity = SelectionGranularity.WORD,
    val activeSelection: TextSelection? = null,
    val lookupState: LookupSheetState = LookupSheetState.Hidden,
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
                        loadError = null,
                    )
                }
            }
        }
    }

    fun setGranularity(granularity: SelectionGranularity) {
        mutableUiState.update { it.copy(granularity = granularity) }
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
        val state = mutableUiState.value
        val book = state.book
        val chapter = book?.chapters?.getOrNull(state.currentChapterIndex.value)
        val selection =
            if (chapter != null) {
                PassageSelectionResolver.resolve(chapter, charOffset, state.granularity)
            } else {
                null
            }
        if (book == null || selection == null) return

        mutableUiState.update {
            it.copy(
                activeSelection = selection,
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

    fun onFollowUpDraftChange(draft: String) {
        mutableUiState.update { it.copy(followUpDraft = draft, followUpError = null) }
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

    private fun goToChapter(index: ChapterIndex) {
        val book = mutableUiState.value.book ?: return
        val position = ReadingPosition(chapterIndex = index, characterOffset = CharacterOffset(0))
        mutableUiState.update {
            it.copy(
                currentChapterIndex = index,
                activeSelection = null,
                lookupState = LookupSheetState.Hidden,
            )
        }
        viewModelScope.launch {
            bookRepository.updatePosition(book.id, position)
        }
    }
}
