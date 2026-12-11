package com.anastasia.core.ai

import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.SpoilerSafeContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URI

data class GeminiHttpResponse(
    val statusCode: Int,
    val body: String,
    val retryAfterSeconds: Int? = null,
)

interface GeminiHttpClient {
    suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        jsonBody: String,
    ): GeminiHttpResponse
}

class UrlConnectionGeminiHttpClient(
    private val connectTimeoutMillis: Int = DEFAULT_CONNECT_TIMEOUT_MS,
    private val readTimeoutMillis: Int = DEFAULT_READ_TIMEOUT_MS,
) : GeminiHttpClient {
    override suspend fun postJson(
        url: String,
        headers: Map<String, String>,
        jsonBody: String,
    ): GeminiHttpResponse =
        withContext(Dispatchers.IO) {
            require(url.startsWith("https://")) { "Gemini endpoint must use HTTPS: $url" }
            val connection =
                (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = connectTimeoutMillis
                    readTimeout = readTimeoutMillis
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    headers.forEach { (key, value) -> setRequestProperty(key, value) }
                }
            try {
                connection.outputStream.use { stream ->
                    stream.write(jsonBody.toByteArray(Charsets.UTF_8))
                }
                val status = connection.responseCode
                val stream =
                    if (status in HTTP_OK_START..HTTP_OK_END) {
                        connection.inputStream
                    } else {
                        connection.errorStream
                    }
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val retryAfter = connection.getHeaderField("Retry-After")?.trim()?.toIntOrNull()
                GeminiHttpResponse(statusCode = status, body = body, retryAfterSeconds = retryAfter)
            } finally {
                connection.disconnect()
            }
        }

    private companion object {
        const val DEFAULT_CONNECT_TIMEOUT_MS = 10_000
        const val DEFAULT_READ_TIMEOUT_MS = 20_000
        const val HTTP_OK_START = 200
        const val HTTP_OK_END = 299
    }
}

class GeminiExplanationEngine(
    private val apiKeyProvider: () -> String,
    private val httpClient: GeminiHttpClient = UrlConnectionGeminiHttpClient(),
    private val model: String = DEFAULT_MODEL,
) : ExplanationEngine {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun explain(context: SpoilerSafeContext): ExplanationResult {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            return ExplanationResult.OfflineOrUnavailable(MISSING_KEY_MESSAGE)
        }

        val prompt = SpoilerSafePromptBuilder.buildQuickPrompt(context)
        val requestPayload =
            GeminiGenerateRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GeminiGenerationConfig(responseMimeType = "application/json"),
            )

        return when (val call = executeRequest(apiKey, requestPayload)) {
            is ApiCallResult.Success -> parseQuickResult(call.text)
            is ApiCallResult.RateLimited -> ExplanationResult.RateLimited(call.retryAfterSeconds)
            is ApiCallResult.Unavailable -> ExplanationResult.OfflineOrUnavailable(call.reason)
        }
    }

    override suspend fun followUp(
        context: SpoilerSafeContext,
        initialExplanation: QuickExplanation,
        history: List<FollowUpTurn>,
        question: String,
    ): Result<String> {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            return Result.failure(IllegalStateException(MISSING_KEY_MESSAGE))
        }

        val prompt = SpoilerSafePromptBuilder.buildFollowUpPrompt(context, initialExplanation, history, question)
        val requestPayload =
            GeminiGenerateRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            )

        return when (val call = executeRequest(apiKey, requestPayload)) {
            is ApiCallResult.Success -> Result.success(call.text.trim())
            is ApiCallResult.RateLimited ->
                Result.failure(IllegalStateException("Free-tier rate limit reached. Try again shortly."))
            is ApiCallResult.Unavailable -> Result.failure(IllegalStateException(call.reason))
        }
    }

    private suspend fun executeRequest(
        apiKey: String,
        payload: GeminiGenerateRequest,
    ): ApiCallResult {
        val endpoint = "$BASE_ENDPOINT/$model:generateContent"
        val response =
            runCatching {
                httpClient.postJson(
                    url = endpoint,
                    headers = mapOf("x-goog-api-key" to apiKey),
                    jsonBody = json.encodeToString(payload),
                )
            }.getOrElse { error ->
                return ApiCallResult.Unavailable(error.message ?: "Unable to reach Gemini API.")
            }

        return when {
            response.statusCode == HTTP_TOO_MANY_REQUESTS ->
                ApiCallResult.RateLimited(response.retryAfterSeconds)
            response.statusCode !in HTTP_OK_START..HTTP_OK_END ->
                ApiCallResult.Unavailable("Gemini API error (HTTP ${response.statusCode}).")
            else -> extractCandidateText(response.body)
        }
    }

    private fun extractCandidateText(rawBody: String): ApiCallResult {
        val decoded =
            runCatching { json.decodeFromString<GeminiGenerateResponse>(rawBody) }
                .getOrElse { return ApiCallResult.Unavailable("Malformed Gemini response.") }
        val text =
            decoded.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.mapNotNull { it.text }
                ?.joinToString(separator = "\n")
                ?.trim()
        return if (text.isNullOrBlank()) {
            ApiCallResult.Unavailable("Gemini returned an empty explanation.")
        } else {
            ApiCallResult.Success(text)
        }
    }

    private fun parseQuickResult(rawText: String): ExplanationResult =
        GeminiResponseParser
            .parseQuickExplanation(rawText)
            .fold(
                onSuccess = { ExplanationResult.Success(it) },
                onFailure = { ExplanationResult.OfflineOrUnavailable("Could not parse explanation response.") },
            )

    private sealed interface ApiCallResult {
        data class Success(val text: String) : ApiCallResult

        data class RateLimited(val retryAfterSeconds: Int?) : ApiCallResult

        data class Unavailable(val reason: String) : ApiCallResult
    }

    @Serializable
    private data class GeminiGenerateRequest(
        val contents: List<GeminiContent>,
        val generationConfig: GeminiGenerationConfig? = null,
    )

    @Serializable
    private data class GeminiGenerationConfig(
        val responseMimeType: String,
    )

    @Serializable
    private data class GeminiContent(
        val parts: List<GeminiPart>,
    )

    @Serializable
    private data class GeminiPart(
        val text: String? = null,
    )

    @Serializable
    private data class GeminiGenerateResponse(
        val candidates: List<GeminiCandidate> = emptyList(),
    )

    @Serializable
    private data class GeminiCandidate(
        val content: GeminiContent? = null,
    )

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        private const val BASE_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val HTTP_OK_START = 200
        private const val HTTP_OK_END = 299
        private const val HTTP_TOO_MANY_REQUESTS = 429
        private const val MISSING_KEY_MESSAGE =
            "Offline or API key missing. Add GEMINI_API_KEY in local.properties for online explanations."
    }
}
