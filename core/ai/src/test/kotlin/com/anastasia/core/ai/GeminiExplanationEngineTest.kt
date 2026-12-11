package com.anastasia.core.ai

import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.PassageMetadata
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SpoilerSafeContext
import com.anastasia.core.model.TextSelection
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class GeminiExplanationEngineTest {
    private val sampleContext =
        SpoilerSafeContext.create(
            metadata = PassageMetadata("White Nights", "Fyodor Dostoyevsky", "First Night"),
            selection =
                TextSelection(
                    chapterIndex = ChapterIndex(0),
                    startOffset = CharacterOffset(28),
                    endOffset = CharacterOffset(38),
                    selectedText = "Petersburg",
                ),
            precedingExcerpt = "It was a wonderful night in Petersburg",
            cutoffPosition = ReadingPosition(ChapterIndex(0), CharacterOffset(38)),
        )

    @Test
    fun `blank API key returns OfflineOrUnavailable without network call`() =
        runTest {
            var networkCalls = 0
            val client =
                object : GeminiHttpClient {
                    override suspend fun postJson(
                        url: String,
                        headers: Map<String, String>,
                        jsonBody: String,
                    ): GeminiHttpResponse {
                        networkCalls += 1
                        return GeminiHttpResponse(200, "{}")
                    }
                }
            val engine = GeminiExplanationEngine(apiKeyProvider = { "   " }, httpClient = client)

            val result = engine.explain(sampleContext)
            result.shouldBeInstanceOf<ExplanationResult.OfflineOrUnavailable>()
            networkCalls shouldBe 0
        }

    @Test
    fun `valid Gemini response parses into QuickExplanation and passes api key in header`() =
        runTest {
            var capturedUrl = ""
            var capturedKeyHeader = ""
            val innerText =
                "{\\\"plainMeaning\\\":\\\"Saint Petersburg, Russia.\\\"," +
                    "\\\"literaryOrHistoricalNote\\\":\\\"19th-century imperial capital.\\\"}"
            val client =
                object : GeminiHttpClient {
                    override suspend fun postJson(
                        url: String,
                        headers: Map<String, String>,
                        jsonBody: String,
                    ): GeminiHttpResponse {
                        capturedUrl = url
                        capturedKeyHeader = headers["x-goog-api-key"].orEmpty()
                        return GeminiHttpResponse(
                            statusCode = 200,
                            body =
                                """
                                {
                                  "candidates": [
                                    {
                                      "content": {
                                        "parts": [
                                          {
                                            "text": "$innerText"
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                                """.trimIndent(),
                        )
                    }
                }
            val engine = GeminiExplanationEngine(apiKeyProvider = { "test-key" }, httpClient = client)

            val result = engine.explain(sampleContext).shouldBeInstanceOf<ExplanationResult.Success>()
            capturedUrl shouldContain "https://generativelanguage.googleapis.com/v1beta/models/"
            capturedKeyHeader shouldBe "test-key"
            result.explanation.plainMeaning shouldBe "Saint Petersburg, Russia."
            result.explanation.literaryOrHistoricalNote shouldBe "19th-century imperial capital."
        }

    @Test
    fun `HTTP 429 maps to RateLimited with retry-after`() =
        runTest {
            val client =
                object : GeminiHttpClient {
                    override suspend fun postJson(
                        url: String,
                        headers: Map<String, String>,
                        jsonBody: String,
                    ): GeminiHttpResponse = GeminiHttpResponse(statusCode = 429, body = "{}", retryAfterSeconds = 30)
                }
            val engine = GeminiExplanationEngine(apiKeyProvider = { "test-key" }, httpClient = client)

            val result = engine.explain(sampleContext).shouldBeInstanceOf<ExplanationResult.RateLimited>()
            result.retryAfterSeconds shouldBe 30
        }

    @Test
    fun `followUp returns assistant answer cleanly`() =
        runTest {
            val client =
                object : GeminiHttpClient {
                    override suspend fun postJson(
                        url: String,
                        headers: Map<String, String>,
                        jsonBody: String,
                    ): GeminiHttpResponse =
                        GeminiHttpResponse(
                            statusCode = 200,
                            body =
                                """
                                {
                                  "candidates": [
                                    {
                                      "content": {
                                        "parts": [
                                          { "text": "Because summer twilight lasts all night." }
                                        ]
                                      }
                                    }
                                  ]
                                }
                                """.trimIndent(),
                        )
                }
            val engine = GeminiExplanationEngine(apiKeyProvider = { "test-key" }, httpClient = client)

            val answer =
                engine.followUp(
                    context = sampleContext,
                    initialExplanation = QuickExplanation("Saint Petersburg.", null),
                    history = emptyList(),
                    question = "Why are the nights white?",
                )

            answer.isSuccess shouldBe true
            answer.getOrNull() shouldBe "Because summer twilight lasts all night."
        }
}
