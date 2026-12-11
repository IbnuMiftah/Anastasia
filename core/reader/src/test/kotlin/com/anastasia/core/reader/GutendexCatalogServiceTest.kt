package com.anastasia.core.reader

import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.CatalogBook
import com.anastasia.core.model.CatalogProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

class GutendexCatalogServiceTest {
    @Test
    fun `search encodes query enforces copyright false and returns only public domain books`() {
        var requestedUrl = ""
        val fakeFetcher =
            object : HttpsFetcher {
                override fun getText(url: String): String {
                    requestedUrl = url
                    return """
                        {
                          "results": [
                            {
                              "id": 36034,
                              "title": "White Nights",
                              "authors": [{"name": "Dostoyevsky, Fyodor"}],
                              "copyright": false,
                              "formats": {
                                "text/plain; charset=utf-8": "https://www.gutenberg.org/files/36034/36034-0.txt"
                              }
                            },
                            {
                              "id": 99999,
                              "title": "Modern Copyrighted",
                              "authors": [{"name": "Someone"}],
                              "copyright": true,
                              "formats": {
                                "application/epub+zip": "https://example.com/modern.epub"
                              }
                            }
                          ]
                        }
                        """.trimIndent()
                }

                override fun getBytes(url: String): ByteArray = ByteArray(0)
            }

        val service = GutendexCatalogService(fakeFetcher)
        val results = service.search("White Nights")

        requestedUrl shouldContain "copyright=false"
        requestedUrl shouldContain "search=White+Nights"
        results shouldHaveSize 1
        results.first().title shouldBe "White Nights"
    }

    @Test
    fun `download parses plain text catalog book and preserves public domain source`() {
        val fakeFetcher =
            object : HttpsFetcher {
                override fun getText(url: String): String = ""

                override fun getBytes(url: String): ByteArray =
                    "It was a wonderful night, such a night as is only possible when we are young.".toByteArray()
            }

        val catalogBook =
            CatalogBook(
                provider = CatalogProvider.PROJECT_GUTENBERG,
                remoteId = "36034",
                title = "White Nights",
                author = "Fyodor Dostoyevsky",
                downloadUrl = "https://www.gutenberg.org/files/36034/36034-0.txt",
                format = BookFormat.PLAIN_TEXT,
            )

        val downloaded = GutendexCatalogService(fakeFetcher).download(catalogBook)
        downloaded.title shouldBe "White Nights"
        downloaded.author shouldBe "Fyodor Dostoyevsky"
        downloaded.source.shouldBeInstanceOf<BookSource.PublicDomainCatalog>()
        downloaded.chapters.first().body shouldContain "wonderful night"
    }

    @Test
    fun `https fetcher rejects non-https URLs deterministically`() {
        shouldThrow<IllegalArgumentException> {
            UrlConnectionHttpsFetcher().getBytes("http://insecure.example.com/book.epub")
        }
    }
}
