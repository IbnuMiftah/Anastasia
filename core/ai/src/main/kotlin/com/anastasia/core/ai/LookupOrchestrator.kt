package com.anastasia.core.ai

import com.anastasia.core.model.Book
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.TextSelection
import com.anastasia.core.model.TurnRole
import com.anastasia.core.reader.SpoilerSafeContextExtractor

class LookupOrchestrator(
    private val contextExtractor: SpoilerSafeContextExtractor,
    private val explanationEngine: ExplanationEngine,
    private val lookupRepository: LookupRepository,
    private val idGenerator: () -> LookupId,
    private val clockEpochMillis: () -> Long,
) {
    suspend fun lookup(
        book: Book,
        selection: TextSelection,
    ): LookupSheetState {
        val cached = lookupRepository.findCached(book.id, selection)
        if (cached != null) {
            return LookupSheetState.Ready(entry = cached, fromOfflineCache = true)
        }

        val safeContext = contextExtractor.extract(book, selection)
        return when (val result = explanationEngine.explain(safeContext)) {
            is ExplanationResult.Success -> {
                val entry =
                    LookupEntry(
                        id = idGenerator(),
                        bookId = book.id,
                        bookTitle = book.title,
                        selection = safeContext.selection,
                        kind = contextExtractor.classifySelection(safeContext.selection.selectedText),
                        explanation = result.explanation,
                        createdAtEpochMillis = clockEpochMillis(),
                    )
                lookupRepository.save(entry)
                LookupSheetState.Ready(entry = entry, fromOfflineCache = false)
            }
            is ExplanationResult.OfflineOrUnavailable ->
                LookupSheetState.OfflineUnavailable(
                    selectedText = selection.selectedText,
                    message = result.reason,
                )
            is ExplanationResult.RateLimited ->
                LookupSheetState.OfflineUnavailable(
                    selectedText = selection.selectedText,
                    message = "Free-tier rate limit reached. Try again shortly.",
                )
        }
    }

    suspend fun askFollowUp(
        book: Book,
        entry: LookupEntry,
        question: String,
    ): Result<LookupEntry> {
        val trimmedQuestion = question.trim()
        if (trimmedQuestion.isEmpty()) {
            return Result.failure(IllegalArgumentException("Follow-up question must not be blank."))
        }

        val safeContext = contextExtractor.extract(book, entry.selection)
        val answerResult =
            explanationEngine.followUp(
                context = safeContext,
                initialExplanation = entry.explanation,
                history = entry.followUpTurns,
                question = trimmedQuestion,
            )

        return answerResult.map { answer ->
            val readerTurn =
                FollowUpTurn(
                    role = TurnRole.READER,
                    message = trimmedQuestion,
                    timestampEpochMillis = clockEpochMillis(),
                )
            val guideTurn =
                FollowUpTurn(
                    role = TurnRole.GUIDE,
                    message = answer.trim(),
                    timestampEpochMillis = clockEpochMillis(),
                )
            lookupRepository.appendFollowUp(entry.id, readerTurn)
            lookupRepository.appendFollowUp(entry.id, guideTurn)
            entry.copy(followUpTurns = entry.followUpTurns + readerTurn + guideTurn)
        }
    }
}
