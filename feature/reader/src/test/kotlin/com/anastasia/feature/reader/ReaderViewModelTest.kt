package com.anastasia.feature.reader

import com.anastasia.core.ai.ExplanationEngine
import com.anastasia.core.ai.ExplanationResult
import com.anastasia.core.ai.LookupOrchestrator
import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookRepository
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SpoilerSafeContext
import com.anastasia.core.model.TextSelection
import com.anastasia.core.reader.SpoilerSafeContextExtractor
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private val sampleBook =
        Book(
            id = BookId("white-nights"),
            title = "White Nights",
            author = "Fyodor Dostoyevsky",
            source = BookSource.LocalImport("white-nights.txt", BookFormat.PLAIN_TEXT),
            chapters =
                listOf(
                    Chapter(ChapterIndex(0), "First Night", "It was a wonderful night in Petersburg."),
                    Chapter(ChapterIndex(1), "Second Night", "Nastenka met the dreamer by the canal."),
                ),
        )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `nextChapter persists reading position and tap triggers spoiler-free lookup`() =
        runTest(dispatcher) {
            val bookRepo = FakeBookRepository(sampleBook)
            val lookupRepo = FakeLookupRepository()
            val orchestrator =
                LookupOrchestrator(
                    contextExtractor = SpoilerSafeContextExtractor(),
                    explanationEngine = FakeEngine(),
                    lookupRepository = lookupRepo,
                    idGenerator = { LookupId("lookup-1") },
                    clockEpochMillis = { 1_700_000_000_000L },
                )
            val viewModel = ReaderViewModel(bookRepo, orchestrator)

            viewModel.loadBook(sampleBook.id)
            advanceUntilIdle()
            viewModel.uiState.value.book?.title shouldBe "White Nights"

            val offset = sampleBook.chapters[0].body.indexOf("Petersburg") + 2
            viewModel.onTextTapped(offset)
            advanceUntilIdle()

            val ready = viewModel.uiState.value.lookupState.shouldBeInstanceOf<LookupSheetState.Ready>()
            ready.entry.selection.selectedText shouldBe "Petersburg"
            ready.fromOfflineCache shouldBe false

            viewModel.onFollowUpDraftChange("Why is it bright at night?")
            viewModel.submitFollowUp()
            advanceUntilIdle()

            val afterFollowUp = viewModel.uiState.value.lookupState.shouldBeInstanceOf<LookupSheetState.Ready>()
            afterFollowUp.entry.followUpTurns.size shouldBe 2

            viewModel.nextChapter()
            advanceUntilIdle()
            viewModel.uiState.value.currentChapterIndex shouldBe ChapterIndex(1)
            bookRepo.lastSavedPosition?.chapterIndex shouldBe ChapterIndex(1)
        }

    private class FakeEngine : ExplanationEngine {
        override suspend fun explain(context: SpoilerSafeContext): ExplanationResult =
            ExplanationResult.Success(QuickExplanation("Saint Petersburg, Russia.", "Imperial capital."))

        override suspend fun followUp(
            context: SpoilerSafeContext,
            initialExplanation: QuickExplanation,
            history: List<FollowUpTurn>,
            question: String,
        ): Result<String> = Result.success("High northern latitude produces summer twilight.")
    }

    private class FakeBookRepository(initial: Book) : BookRepository {
        private val books = MutableStateFlow(listOf(initial))
        var lastSavedPosition: ReadingPosition? = null

        override fun observeLibrary(): Flow<List<Book>> = books

        override suspend fun getBook(bookId: BookId): Book? = books.value.firstOrNull { it.id == bookId }

        override suspend fun saveBook(book: Book) {
            books.value = books.value.filterNot { it.id == book.id } + book
        }

        override suspend fun updatePosition(
            bookId: BookId,
            position: ReadingPosition,
        ) {
            lastSavedPosition = position
            books.value = books.value.map { if (it.id == bookId) it.copy(currentPosition = position) else it }
        }
    }

    private class FakeLookupRepository : LookupRepository {
        private val entries = MutableStateFlow<List<LookupEntry>>(emptyList())

        override fun observeAll(): Flow<List<LookupEntry>> = entries

        override fun observeForBook(bookId: BookId): Flow<List<LookupEntry>> =
            entries.map { list -> list.filter { it.bookId == bookId } }

        override suspend fun findCached(
            bookId: BookId,
            selection: TextSelection,
        ): LookupEntry? = entries.value.firstOrNull { it.bookId == bookId && it.selection == selection }

        override suspend fun save(entry: LookupEntry) {
            entries.value = entries.value + entry
        }

        override suspend fun appendFollowUp(
            lookupId: LookupId,
            turn: FollowUpTurn,
        ) {
            entries.value =
                entries.value.map { existing ->
                    if (existing.id == lookupId) {
                        existing.copy(followUpTurns = existing.followUpTurns + turn)
                    } else {
                        existing
                    }
                }
        }
    }
}
