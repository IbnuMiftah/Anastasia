package com.anastasia.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.CatalogBook
import com.anastasia.core.reader.EpubBookParser
import com.anastasia.core.reader.PublicDomainCatalogService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.util.UUID

sealed interface CatalogLoadState {
    data object Idle : CatalogLoadState

    data object Loading : CatalogLoadState

    data class Loaded(val books: List<CatalogBook>) : CatalogLoadState

    data class OfflineError(val message: String) : CatalogLoadState
}

data class LibraryUiState(
    val offlineBooks: List<Book> = emptyList(),
    val searchQuery: String = "",
    val catalogState: CatalogLoadState = CatalogLoadState.Idle,
    val downloadingRemoteId: String? = null,
    val errorMessage: String? = null,
)

class LibraryViewModel(
    private val bookRepository: BookRepository,
    private val catalogService: PublicDomainCatalogService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val idGenerator: () -> BookId = { BookId("local-${UUID.randomUUID()}") },
) : ViewModel() {
    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            bookRepository.observeLibrary().collect { books ->
                _uiState.update { it.copy(offlineBooks = books) }
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun searchCatalog(query: String = _uiState.value.searchQuery) {
        _uiState.update { it.copy(searchQuery = query, catalogState = CatalogLoadState.Loading) }
        viewModelScope.launch {
            val result = runCatching { withContext(ioDispatcher) { catalogService.search(query) } }
            result
                .onSuccess { books ->
                    _uiState.update { it.copy(catalogState = CatalogLoadState.Loaded(books)) }
                }
                .onFailure { error ->
                    val message = error.message ?: "Unable to reach public-domain catalog."
                    _uiState.update { it.copy(catalogState = CatalogLoadState.OfflineError(message)) }
                }
        }
    }

    fun downloadBook(catalogBook: CatalogBook) {
        _uiState.update { it.copy(downloadingRemoteId = catalogBook.remoteId, errorMessage = null) }
        viewModelScope.launch {
            val result =
                runCatching {
                    val book = withContext(ioDispatcher) { catalogService.download(catalogBook) }
                    bookRepository.saveBook(book)
                }
            result.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "Failed to download ${catalogBook.title}.")
                }
            }
            _uiState.update { it.copy(downloadingRemoteId = null) }
        }
    }

    fun importLocalFile(
        fileName: String,
        bytes: ByteArray,
    ) {
        viewModelScope.launch {
            val result =
                runCatching {
                    val book =
                        withContext(ioDispatcher) {
                            val bookId = idGenerator()
                            if (fileName.lowercase().endsWith(".epub")) {
                                EpubBookParser.parse(
                                    bookId = bookId,
                                    source = BookSource.LocalImport(fileName, BookFormat.EPUB),
                                    input = ByteArrayInputStream(bytes),
                                )
                            } else {
                                EpubBookParser.parsePlainText(
                                    bookId = bookId,
                                    fileName = fileName,
                                    rawText = bytes.toString(Charsets.UTF_8),
                                )
                            }
                        }
                    bookRepository.saveBook(book)
                }
            result.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "Could not import $fileName.")
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
