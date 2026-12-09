package com.anastasia.core.ai

import com.anastasia.core.model.Book
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.LookupRepository
import com.anastasia.core.model.LookupSheetState
import com.anastasia.core.model.TextSelection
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
}
