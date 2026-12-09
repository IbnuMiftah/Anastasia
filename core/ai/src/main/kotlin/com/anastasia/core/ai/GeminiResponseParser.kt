package com.anastasia.core.ai

import com.anastasia.core.model.QuickExplanation
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object GeminiResponseParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseQuickExplanation(rawModelText: String): Result<QuickExplanation> =
        runCatching {
            val cleaned =
                rawModelText
                    .trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
            val payload = json.decodeFromString<QuickExplanationPayload>(cleaned)
            QuickExplanation(
                plainMeaning = payload.plainMeaning.trim(),
                literaryOrHistoricalNote = payload.literaryOrHistoricalNote?.trim()?.ifBlank { null },
            )
        }

    @Serializable
    private data class QuickExplanationPayload(
        val plainMeaning: String,
        val literaryOrHistoricalNote: String? = null,
    )
}
