package com.anastasia.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SpoilerSafeContext
import com.anastasia.core.model.TextSelection
import com.anastasia.core.reader.SpoilerSafeContextExtractor
import com.anastasia.core.ui.AnastasiaTheme
import com.anastasia.core.ui.ThemeMode
import com.anastasia.feature.lookuphistory.LookupHistoryScreen
import com.anastasia.feature.lookuphistory.LookupHistorySheetHost
import com.anastasia.feature.lookuphistory.LookupHistoryViewModel
import com.anastasia.feature.reader.ReaderScreen
import com.anastasia.feature.reader.ReaderViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val LAUNCH_WAIT_TIMEOUT_MS = 5_000L
private const val UI_WAIT_TIMEOUT_MS = 3_000L

@RunWith(AndroidJUnit4::class)
class AnastasiaEndToEndUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun libraryScreenRendersSwitchesTabsAndTogglesTheme() {
        composeRule.waitUntil(timeoutMillis = LAUNCH_WAIT_TIMEOUT_MS) {
            runCatching { composeRule.onNodeWithText("My library").assertIsDisplayed() }.isSuccess
        }
        composeRule.onNodeWithText("Anastasia").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Switch theme").performClick()

        composeRule.onNodeWithText("Discover").performClick()
        composeRule.onNodeWithText("Free to read").assertIsDisplayed()

        composeRule.onNodeWithText("Saved").performClick()
        composeRule.onNodeWithText("Saved lookups").assertIsDisplayed()

        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithText("My library").assertIsDisplayed()
    }
}

@RunWith(AndroidJUnit4::class)
class ReaderAndHistoryFlowUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBook =
        Book(
            id = BookId("white-nights"),
            title = "White Nights",
            author = "Fyodor Dostoyevsky",
            source = BookSource.LocalImport("white-nights.txt", BookFormat.PLAIN_TEXT),
            chapters =
                listOf(
                    Chapter(
                        index = ChapterIndex(0),
                        title = "First Night",
                        body = "It was a wonderful night in Petersburg.",
                    ),
                ),
        )

    @Test
    fun readerTapExplainsPassageAndPersistsFollowUpToLookupHistory() {
        val bookRepo = FakeBookRepository(sampleBook)
        val lookupRepo = FakeLookupRepository()
        val orchestrator =
            LookupOrchestrator(
                contextExtractor = SpoilerSafeContextExtractor(),
                explanationEngine = FakeExplanationEngine(),
                lookupRepository = lookupRepo,
                idGenerator = { LookupId("lookup-ui-1") },
                clockEpochMillis = { FIXED_EPOCH_MS },
            )
        val readerViewModel = ReaderViewModel(bookRepo, orchestrator)
        val historyViewModel = LookupHistoryViewModel(bookRepo, lookupRepo, orchestrator)
        var showHistory by mutableStateOf(false)

        composeRule.setContent {
            if (!showHistory) {
                AnastasiaTheme(themeMode = ThemeMode.DARK, stillPreview = true) {
                    ReaderScreen(
                        bookId = sampleBook.id,
                        viewModel = readerViewModel,
                        onBack = { showHistory = true },
                        onToggleTheme = {},
                    )
                }
            } else {
                AnastasiaTheme(themeMode = ThemeMode.LIGHT, stillPreview = true) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LookupHistoryScreen(viewModel = historyViewModel, onToggleTheme = {})
                        LookupHistorySheetHost(viewModel = historyViewModel, onOpenBook = {})
                    }
                }
            }
        }

        composeRule.onNodeWithText("First Night").assertIsDisplayed()
        composeRule.onNodeWithText("It was a wonderful night in Petersburg.").performClick()

        composeRule.waitUntil(timeoutMillis = UI_WAIT_TIMEOUT_MS) {
            runCatching { composeRule.onNodeWithText("Saint Petersburg, Russia.").assertIsDisplayed() }.isSuccess
        }
        composeRule.onNodeWithContentDescription("Ask a follow-up…").performTextInput("Why white nights?")
        composeRule.onNodeWithContentDescription("Send question").performClick()
        composeRule.waitUntil(timeoutMillis = UI_WAIT_TIMEOUT_MS) {
            runCatching {
                composeRule.onNodeWithText("High northern latitude twilight.").assertIsDisplayed()
            }.isSuccess
        }

        composeRule.runOnIdle { showHistory = true }
        composeRule.onNodeWithText("Saved lookups").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = UI_WAIT_TIMEOUT_MS) {
            runCatching { composeRule.onNodeWithText("Saint Petersburg, Russia.").assertIsDisplayed() }.isSuccess
        }
    }

    private companion object {
        const val FIXED_EPOCH_MS = 1_700_000_000_000L
    }

    private class FakeExplanationEngine : ExplanationEngine {
        override suspend fun explain(context: SpoilerSafeContext): ExplanationResult =
            ExplanationResult.Success(QuickExplanation("Saint Petersburg, Russia.", "Imperial capital."))

        override suspend fun followUp(
            context: SpoilerSafeContext,
            initialExplanation: QuickExplanation,
            history: List<FollowUpTurn>,
            question: String,
        ): Result<String> = Result.success("High northern latitude twilight.")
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
