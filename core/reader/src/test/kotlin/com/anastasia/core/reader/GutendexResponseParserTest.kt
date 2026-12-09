package com.anastasia.core.reader

import com.anastasia.core.model.BookFormat
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GutendexResponseParserTest {
    @Test
    fun `filters out copyrighted works and non-https links`() {
        val fixture =
            """
            {
              "results": [
                {
                  "id": 36034,
                  "title": "White Nights and Other Stories",
                  "authors": [{"name": "Dostoyevsky, Fyodor"}],
                  "copyright": false,
                  "formats": {
                    "application/epub+zip": "https://www.gutenberg.org/ebooks/36034.epub3.images"
                  }
                },
                {
                  "id": 99999,
                  "title": "Copyrighted Novel",
                  "authors": [{"name": "Modern Author"}],
                  "copyright": true,
                  "formats": {
                    "application/epub+zip": "https://example.com/modern.epub"
                  }
                },
                {
                  "id": 88888,
                  "title": "Insecure Link Classic",
                  "authors": [{"name": "Old Author"}],
                  "copyright": false,
                  "formats": {
                    "application/epub+zip": "http://insecure.example.com/old.epub"
                  }
                }
              ]
            }
            """.trimIndent()

        val books = GutendexResponseParser.parsePublicDomainOnly(fixture)
        books shouldHaveSize 1
        books.first().remoteId shouldBe "36034"
        books.first().title shouldBe "White Nights and Other Stories"
        books.first().format shouldBe BookFormat.EPUB
    }
}
