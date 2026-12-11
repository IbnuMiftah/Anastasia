package com.anastasia.core.ai

import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.SpoilerSafeContext
import com.anastasia.core.model.TextSelection
import com.anastasia.core.model.TurnRole
import com.anastasia.core.reader.SpoilerSafeContextExtractor
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class LookupOrchestratorTest {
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
                        body = "It was a wonderful night in Petersburg. Later she reveals her secret.",
                    ),
                ),
        )

    private val sampleSelection =
        TextSelection(
            chapterIndex = ChapterIndex(0),
            startOffset = CharacterOffset(28),
            endOffset = CharacterOffset(38),
            selectedText = "Petersburg",
        )

    @Test
    fun `lookup auto-saves explanation and serves subsequent calls from offline cache`() =
        runTest {
            val repo = FakeLookupRepository()
            var apiCalls = 0
            val engine =
                object : ExplanationEngine {
                    override suspend fun explain(context: SpoilerSafeContext): ExplanationResult {
                        apiCalls += 1
                        return ExplanationResult.Success(
                            QuickExplanation("Saint Petersburg, Russia.", "Setting of White Nights."),
                        )
                    }

                    override suspend fun followUp(
                        context: SpoilerSafeContext,
                        initialExplanation: QuickExplanation,
                        history: List<FollowUpTurn>,
                        question: String,
                    ): Result<String> = Result.success("Answer")
                }

            val orchestrator =
                LookupOrchestrator(
                    contextExtractor = SpoilerSafeContextExtractor(),
                    explanationEngine = engine,
                    lookupRepository = repo,
                    idGenerator = { LookupId("lookup-1") },
                    clockEpochMillis = { 1_700_000_000_000L },
                )

            val first = orchestrator.lookup(sampleBook, sampleSelection)
            val firstReady = first.shouldBeInstanceOf<LookupSheetState.Ready>()
            firstReady.fromOfflineCache shouldBe false
            apiCalls shouldBe 1

            val second = orchestrator.lookup(sampleBook, sampleSelection)
            val secondReady = second.shouldBeInstanceOf<LookupSheetState.Ready>()
            secondReady.fromOfflineCache shouldBe true
            apiCalls shouldBe 1
        }

    @Test
    fun `lookup returns OfflineUnavailable cleanly when engine is offline and uncached`() =
        runTest {
            val repo = FakeLookupRepository()
            val offlineEngine =
                object : ExplanationEngine {
                    override suspend fun explain(context: SpoilerSafeContext): ExplanationResult =
                        ExplanationResult.OfflineOrUnavailable("No internet connection.")

                    override suspend fun followUp(
                        context: SpoilerSafeContext,
                        initialExplanation: QuickExplanation,
                        history: List<FollowUpTurn>,
                        question: String,
                    ): Result<String> = Result.failure(IllegalStateException("Offline"))
                }

            val orchestrator =
                LookupOrchestrator(
                    contextExtractor = SpoilerSafeContextExtractor(),
                    explanationEngine = offlineEngine,
                    lookupRepository = repo,
                    idGenerator = { LookupId("lookup-2") },
                    clockEpochMillis = { 1_700_000_000_000L },
                )

            val result = orchestrator.lookup(sampleBook, sampleSelection)
            result.shouldBeInstanceOf<LookupSheetState.OfflineUnavailable>()
        }

    @Test
    fun `askFollowUp persists both reader and guide turns offline`() =
        runTest {
            val repo = FakeLookupRepository()
            val engine =
                object : ExplanationEngine {
                    override suspend fun explain(context: SpoilerSafeContext): ExplanationResult =
                        ExplanationResult.Success(
                            QuickExplanation("Saint Petersburg, Russia.", null),
                        )

                    override suspend fun followUp(
                        context: SpoilerSafeContext,
                        initialExplanation: QuickExplanation,
                        history: List<FollowUpTurn>,
                        question: String,
                    ): Result<String> = Result.success("It is famous for summer midnight sun.")
                }

            val orchestrator =
                LookupOrchestrator(
                    contextExtractor = SpoilerSafeContextExtractor(),
                    explanationEngine = engine,
                    lookupRepository = repo,
                    idGenerator = { LookupId("lookup-3") },
                    clockEpochMillis = { 1_700_000_000_000L },
                )

            val initial = orchestrator.lookup(sampleBook, sampleSelection).shouldBeInstanceOf<LookupSheetState.Ready>()
            val updated = orchestrator.askFollowUp(sampleBook, initial.entry, "Why is it famous?").getOrThrow()

            updated.followUpTurns.size shouldBe 2
            updated.followUpTurns[0].role shouldBe TurnRole.READER
            updated.followUpTurns[1].role shouldBe TurnRole.GUIDE
            repo.findCached(sampleBook.id, sampleSelection)?.followUpTurns?.size shouldBe 2
        }

    private class FakeLookupRepository : LookupRepository {
        private val entries = MutableStateFlow<List<LookupEntry>>(emptyList())

        override fun observeAll(): Flow<List<LookupEntry>> = entries

        override fun observeForBook(bookId: BookId): Flow<List<LookupEntry>> =
            entries.map { list ->
                list.filter {
                    it.bookId == bookId
                }
            }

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
