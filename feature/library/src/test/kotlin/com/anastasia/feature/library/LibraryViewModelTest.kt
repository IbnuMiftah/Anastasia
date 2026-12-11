package com.anastasia.feature.library

import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.CatalogBook
import com.anastasia.core.model.CatalogProvider
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.reader.PublicDomainCatalogService
import com.anastasia.core.storage.InMemoryBookRepository
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `search and download persists public domain book to offline library`() =
        runTest(testDispatcher) {
            val repo = InMemoryBookRepository()
            val sampleCatalog =
                CatalogBook(
                    provider = CatalogProvider.PROJECT_GUTENBERG,
                    remoteId = "36034",
                    title = "White Nights",
                    author = "Fyodor Dostoyevsky",
                    downloadUrl = "https://www.gutenberg.org/files/36034/36034-0.txt",
                    format = BookFormat.PLAIN_TEXT,
                )
            val service =
                object : PublicDomainCatalogService {
                    override fun search(query: String): List<CatalogBook> = listOf(sampleCatalog)

                    override fun download(book: CatalogBook): Book =
                        Book(
                            id = BookId("project_gutenberg-36034"),
                            title = book.title,
                            author = book.author,
                            source = BookSource.PublicDomainCatalog(book.provider, book.remoteId, book.downloadUrl),
                            chapters = listOf(Chapter(ChapterIndex(0), "First Night", "It was a wonderful night.")),
                        )
                }

            val viewModel = LibraryViewModel(repo, service, ioDispatcher = testDispatcher)
            viewModel.searchCatalog("White Nights")
            advanceUntilIdle()

            val loaded = viewModel.uiState.value.catalogState.shouldBeInstanceOf<CatalogLoadState.Loaded>()
            loaded.books shouldHaveSize 1

            viewModel.downloadBook(sampleCatalog)
            advanceUntilIdle()

            viewModel.uiState.value.offlineBooks shouldHaveSize 1
            viewModel.uiState.value.offlineBooks.first().title shouldBe "White Nights"
        }

    @Test
    fun `local text import saves book offline and offline catalog error preserves offline books`() =
        runTest(testDispatcher) {
            val repo = InMemoryBookRepository()
            val failingService =
                object : PublicDomainCatalogService {
                    override fun search(query: String): List<CatalogBook> = error("Offline")

                    override fun download(book: CatalogBook): Book = error("Offline")
                }

            val viewModel =
                LibraryViewModel(
                    bookRepository = repo,
                    catalogService = failingService,
                    ioDispatcher = testDispatcher,
                    idGenerator = { BookId("local-1") },
                )

            viewModel.importLocalFile("notes.txt", "My personal classic notes.".toByteArray())
            advanceUntilIdle()
            viewModel.uiState.value.offlineBooks shouldHaveSize 1

            viewModel.searchCatalog("Dostoyevsky")
            advanceUntilIdle()
            viewModel.uiState.value.catalogState.shouldBeInstanceOf<CatalogLoadState.OfflineError>()
            viewModel.uiState.value.offlineBooks shouldHaveSize 1
        }
}
