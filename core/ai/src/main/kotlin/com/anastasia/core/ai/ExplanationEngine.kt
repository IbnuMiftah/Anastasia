package com.anastasia.core.ai

import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.SpoilerSafeContext

sealed interface ExplanationResult {
    data class Success(val explanation: QuickExplanation) : ExplanationResult

    data class OfflineOrUnavailable(val reason: String) : ExplanationResult

    data class RateLimited(val retryAfterSeconds: Int?) : ExplanationResult
}

interface ExplanationEngine {
    suspend fun explain(context: SpoilerSafeContext): ExplanationResult

    suspend fun followUp(
        context: SpoilerSafeContext,
        initialExplanation: QuickExplanation,
        history: List<FollowUpTurn>,
        question: String,
    ): Result<String>
}

object SpoilerSafePromptBuilder {
    fun buildQuickPrompt(context: SpoilerSafeContext): String =
        buildString {
            appendLine("You are a concise literary reading companion.")
            appendLine("Book: ${context.metadata.bookTitle} by ${context.metadata.author}")
            appendLine("Chapter: ${context.metadata.chapterTitle}")
            appendLine("STRICT RULE: Do NOT reveal or hint at plot events beyond the excerpt below.")
            appendLine("Target passage: \"${context.selection.selectedText}\"")
            appendLine("Preceding excerpt up to reader's position:")
            appendLine(context.precedingExcerpt)
            appendLine()
            appendLine("Return strict JSON with keys 'plainMeaning' and 'literaryOrHistoricalNote' (nullable).")
            appendLine("Keep 'plainMeaning' readable in 5 seconds for a reader new to classic literature.")
        }.trim()

    fun buildFollowUpPrompt(
        context: SpoilerSafeContext,
        initialExplanation: QuickExplanation,
        history: List<FollowUpTurn>,
        question: String,
    ): String =
        buildString {
            appendLine("Continue helping the reader understand \"${context.selection.selectedText}\"")
            appendLine("in ${context.metadata.bookTitle} (${context.metadata.chapterTitle}).")
            appendLine("STRICT RULE: Do NOT reveal or hint at plot events beyond the excerpt below.")
            appendLine("Preceding excerpt: ${context.precedingExcerpt}")
            appendLine("Initial explanation: ${initialExplanation.plainMeaning}")
            history.forEach { turn ->
                appendLine("${turn.role.name}: ${turn.message}")
            }
            appendLine("READER: $question")
        }.trim()
}
