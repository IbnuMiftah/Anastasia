package com.anastasia.core.reader

import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.CatalogBook
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder

interface HttpsFetcher {
    fun getText(url: String): String

    fun getBytes(url: String): ByteArray
}

class UrlConnectionHttpsFetcher(
    private val connectTimeoutMs: Int = DEFAULT_TIMEOUT_MS,
    private val readTimeoutMs: Int = DEFAULT_TIMEOUT_MS,
) : HttpsFetcher {
    override fun getText(url: String): String = getBytes(url).toString(Charsets.UTF_8)

    override fun getBytes(url: String): ByteArray {
        require(url.startsWith("https://")) { "Only HTTPS URLs are allowed: $url" }
        val connection = URI.create(url).toURL().openConnection() as HttpURLConnection
        return try {
            connection.instanceFollowRedirects = true
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "*/*")
            val status = connection.responseCode
            if (status !in HTTP_OK_START..HTTP_OK_END) {
                throw BookImportException("Download failed with HTTP $status for $url")
            }
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 15_000
        const val HTTP_OK_START = 200
        const val HTTP_OK_END = 299
    }
}

interface PublicDomainCatalogService {
    fun search(query: String): List<CatalogBook>

    fun download(book: CatalogBook): Book
}

class GutendexCatalogService(
    private val fetcher: HttpsFetcher = UrlConnectionHttpsFetcher(),
) : PublicDomainCatalogService {
    override fun search(query: String): List<CatalogBook> {
        val trimmed = query.trim()
        val url =
            if (trimmed.isEmpty()) {
                "$BASE_URL?copyright=false"
            } else {
                val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name())
                "$BASE_URL?copyright=false&search=$encoded"
            }
        val rawJson = fetcher.getText(url)
        return GutendexResponseParser.parsePublicDomainOnly(rawJson)
    }

    override fun download(book: CatalogBook): Book {
        val bytes = fetcher.getBytes(book.downloadUrl)
        val bookId = BookId("${book.provider.name.lowercase()}-${book.remoteId}")
        val source =
            BookSource.PublicDomainCatalog(
                provider = book.provider,
                remoteId = book.remoteId,
                downloadUrl = book.downloadUrl,
            )
        return when (book.format) {
            BookFormat.EPUB -> EpubBookParser.parse(bookId, source, ByteArrayInputStream(bytes))
            BookFormat.PLAIN_TEXT -> {
                val parsed = EpubBookParser.parsePlainText(bookId, "${book.title}.txt", bytes.toString(Charsets.UTF_8))
                parsed.copy(title = book.title, author = book.author, source = source)
            }
        }
    }

    private companion object {
        const val BASE_URL = "https://gutendex.com/books/"
    }
}
