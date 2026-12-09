package com.anastasia.core.reader

import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.CatalogBook
import com.anastasia.core.model.CatalogProvider
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object GutendexResponseParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parsePublicDomainOnly(rawJson: String): List<CatalogBook> {
        val response = json.decodeFromString<GutendexPage>(rawJson)
        return response.results
            .filter { it.copyright == false }
            .mapNotNull(::toCatalogBook)
    }

    private fun toCatalogBook(item: GutendexItem): CatalogBook? {
        val download = resolveHttpsDownload(item.formats)
        val cleanTitle = item.title.trim()
        return if (download == null || cleanTitle.isEmpty()) {
            null
        } else {
            val authorName = item.authors.firstOrNull()?.name?.ifBlank { null } ?: "Unknown Author"
            CatalogBook(
                provider = CatalogProvider.PROJECT_GUTENBERG,
                remoteId = item.id.toString(),
                title = cleanTitle,
                author = authorName,
                downloadUrl = download.first,
                format = download.second,
            )
        }
    }

    private fun resolveHttpsDownload(formats: Map<String, String>): Pair<String, BookFormat>? {
        val epubUrl = formats["application/epub+zip"]?.takeIf { it.startsWith("https://") }
        val textUrl =
            formats.entries
                .firstOrNull { (mime, url) -> mime.startsWith("text/plain") && url.startsWith("https://") }
                ?.value
        return when {
            epubUrl != null -> epubUrl to BookFormat.EPUB
            textUrl != null -> textUrl to BookFormat.PLAIN_TEXT
            else -> null
        }
    }

    @Serializable
    private data class GutendexPage(
        val results: List<GutendexItem> = emptyList(),
    )

    @Serializable
    private data class GutendexItem(
        val id: Int,
        val title: String,
        val authors: List<GutendexAuthor> = emptyList(),
        val copyright: Boolean? = null,
        val formats: Map<String, String> = emptyMap(),
    )

    @Serializable
    private data class GutendexAuthor(
        val name: String = "",
    )
}
