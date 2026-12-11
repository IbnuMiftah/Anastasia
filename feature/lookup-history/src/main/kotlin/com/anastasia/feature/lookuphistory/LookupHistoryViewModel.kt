package com.anastasia.feature.lookuphistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anastasia.core.ai.LookupOrchestrator
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.model.SelectionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LookupHistoryUiState(
    val allEntries: List<LookupEntry> = emptyList(),
    val filteredEntries: List<LookupEntry> = emptyList(),
    val books: List<Book> = emptyList(),
    val selectedBookId: BookId? = null,
    val selectedKind: SelectionKind? = null,
    val searchQuery: String = "",
    val expandedLookupId: LookupId? = null,
    val followUpDraft: String = "",
    val isSubmittingFollowUp: Boolean = false,
    val followUpError: String? = null,
)

class LookupHistoryViewModel(
    private val bookRepository: BookRepository,
    private val lookupRepository: LookupRepository,
    private val lookupOrchestrator: LookupOrchestrator,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(LookupHistoryUiState())
    val uiState: StateFlow<LookupHistoryUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                lookupRepository.observeAll(),
                bookRepository.observeLibrary(),
            ) { entries, books -> entries to books }.collect { (entries, books) ->
                mutableUiState.update { current ->
                    current.copy(
                        allEntries = entries,
                        books = books,
                        filteredEntries =
                            applyFilters(
                                entries = entries,
                                bookId = current.selectedBookId,
                                kind = current.selectedKind,
                                query = current.searchQuery,
                            ),
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        mutableUiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredEntries =
                    applyFilters(
                        entries = current.allEntries,
                        bookId = current.selectedBookId,
                        kind = current.selectedKind,
                        query = query,
                    ),
            )
        }
    }

    fun selectBookFilter(bookId: BookId?) {
        mutableUiState.update { current ->
            current.copy(
                selectedBookId = bookId,
                filteredEntries =
                    applyFilters(
                        entries = current.allEntries,
                        bookId = bookId,
                        kind = current.selectedKind,
                        query = current.searchQuery,
                    ),
            )
        }
    }

    fun selectKindFilter(kind: SelectionKind?) {
        mutableUiState.update { current ->
            current.copy(
                selectedKind = kind,
                filteredEntries =
                    applyFilters(
                        entries = current.allEntries,
                        bookId = current.selectedBookId,
                        kind = kind,
                        query = current.searchQuery,
                    ),
            )
        }
    }

    fun toggleExpanded(lookupId: LookupId) {
        mutableUiState.update { current ->
            val nextId = if (current.expandedLookupId == lookupId) null else lookupId
            current.copy(
                expandedLookupId = nextId,
                followUpDraft = "",
                followUpError = null,
            )
        }
    }

    fun onFollowUpDraftChange(draft: String) {
        mutableUiState.update { it.copy(followUpDraft = draft, followUpError = null) }
    }

    fun submitFollowUp(entry: LookupEntry) {
        val state = mutableUiState.value
        val question = state.followUpDraft.trim()
        val canSubmit = !state.isSubmittingFollowUp && question.isNotEmpty()
        if (!canSubmit) return

        mutableUiState.update { it.copy(isSubmittingFollowUp = true, followUpError = null) }
        viewModelScope.launch {
            val book = bookRepository.getBook(entry.bookId)
            if (book == null) {
                mutableUiState.update {
                    it.copy(
                        isSubmittingFollowUp = false,
                        followUpError = "Book is no longer saved offline.",
                    )
                }
            } else {
                val result = lookupOrchestrator.askFollowUp(book, entry, question)
                mutableUiState.update { current ->
                    result.fold(
                        onSuccess = {
                            current.copy(
                                followUpDraft = "",
                                isSubmittingFollowUp = false,
                                followUpError = null,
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
    }

    private fun applyFilters(
        entries: List<LookupEntry>,
        bookId: BookId?,
        kind: SelectionKind?,
        query: String,
    ): List<LookupEntry> {
        val normalizedQuery = query.trim().lowercase()
        return entries.filter { entry ->
            val matchesBook = bookId == null || entry.bookId == bookId
            val matchesKind = kind == null || entry.kind == kind
            val matchesQuery =
                normalizedQuery.isEmpty() ||
                    entry.selection.selectedText.lowercase().contains(normalizedQuery) ||
                    entry.explanation.plainMeaning.lowercase().contains(normalizedQuery) ||
                    entry.bookTitle.lowercase().contains(normalizedQuery)
            matchesBook && matchesKind && matchesQuery
        }
    }
}
