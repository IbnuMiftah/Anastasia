package com.anastasia.feature.lookuphistory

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
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SelectionKind
import com.anastasia.core.model.SpoilerSafeContext
import com.anastasia.core.model.TextSelection
import com.anastasia.core.reader.SpoilerSafeContextExtractor
import io.kotest.matchers.shouldBe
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
class LookupHistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private val book =
        Book(
            id = BookId("white-nights"),
            title = "White Nights",
            author = "Fyodor Dostoyevsky",
            source = BookSource.LocalImport("white-nights.txt", BookFormat.PLAIN_TEXT),
            chapters = listOf(Chapter(ChapterIndex(0), "First Night", "It was a wonderful night in Petersburg.")),
        )

    private val wordEntry =
        LookupEntry(
            id = LookupId("lookup-1"),
            bookId = book.id,
            bookTitle = book.title,
            selection =
                TextSelection(
                    chapterIndex = ChapterIndex(0),
                    startOffset = CharacterOffset(28),
                    endOffset = CharacterOffset(38),
                    selectedText = "Petersburg",
                ),
            kind = SelectionKind.WORD,
            explanation = QuickExplanation("Saint Petersburg, Russia.", "Imperial capital."),
            createdAtEpochMillis = 1_700_000_000_000L,
        )

    private val sentenceEntry =
        LookupEntry(
            id = LookupId("lookup-2"),
            bookId = book.id,
            bookTitle = book.title,
            selection =
                TextSelection(
                    chapterIndex = ChapterIndex(0),
                    startOffset = CharacterOffset(0),
                    endOffset = CharacterOffset(39),
                    selectedText = "It was a wonderful night in Petersburg.",
                ),
            kind = SelectionKind.SENTENCE,
            explanation = QuickExplanation("Opening line setting a dreamy summer mood.", null),
            createdAtEpochMillis = 1_700_000_001_000L,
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
    fun `filters saved lookups offline and persists follow-up continuation`() =
        runTest(dispatcher) {
            val bookRepo = FakeBookRepository(book)
            val lookupRepo = FakeLookupRepository(listOf(wordEntry, sentenceEntry))
            val orchestrator =
                LookupOrchestrator(
                    contextExtractor = SpoilerSafeContextExtractor(),
                    explanationEngine = FakeEngine(),
                    lookupRepository = lookupRepo,
                    idGenerator = { LookupId("unused") },
                    clockEpochMillis = { 1_700_000_002_000L },
                )
            val viewModel = LookupHistoryViewModel(bookRepo, lookupRepo, orchestrator)
            advanceUntilIdle()

            viewModel.uiState.value.filteredEntries.size shouldBe 2

            viewModel.selectKindFilter(SelectionKind.SENTENCE)
            viewModel.uiState.value.filteredEntries.map { it.id } shouldBe listOf(sentenceEntry.id)

            viewModel.selectKindFilter(null)
            viewModel.onSearchQueryChange("dreamy")
            viewModel.uiState.value.filteredEntries.map { it.id } shouldBe listOf(sentenceEntry.id)

            viewModel.onSearchQueryChange("")
            viewModel.toggleExpanded(wordEntry.id)
            viewModel.onFollowUpDraftChange("Why was it called Petersburg?")
            viewModel.submitFollowUp(wordEntry)
            advanceUntilIdle()

            val updated = viewModel.uiState.value.allEntries.first { it.id == wordEntry.id }
            updated.followUpTurns.size shouldBe 2
        }

    private class FakeEngine : ExplanationEngine {
        override suspend fun explain(context: SpoilerSafeContext): ExplanationResult =
            ExplanationResult.Success(QuickExplanation("Meaning", null))

        override suspend fun followUp(
            context: SpoilerSafeContext,
            initialExplanation: QuickExplanation,
            history: List<FollowUpTurn>,
            question: String,
        ): Result<String> = Result.success("Founded by Peter the Great in 1703.")
    }

    private class FakeBookRepository(initial: Book) : BookRepository {
        private val books = MutableStateFlow(listOf(initial))

        override fun observeLibrary(): Flow<List<Book>> = books

        override suspend fun getBook(bookId: BookId): Book? = books.value.firstOrNull { it.id == bookId }

        override suspend fun saveBook(book: Book) {
            books.value = books.value.filterNot { it.id == book.id } + book
        }

        override suspend fun updatePosition(
            bookId: BookId,
            position: ReadingPosition,
        ) = Unit
    }

    private class FakeLookupRepository(initial: List<LookupEntry>) : LookupRepository {
        private val entries = MutableStateFlow(initial)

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
