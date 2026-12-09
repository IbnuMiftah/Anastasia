package com.anastasia.core.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

class BookModelsTest {
    @Test
    fun `negative chapter index or offset is rejected`() {
        shouldThrow<IllegalArgumentException> { ChapterIndex(-1) }
        shouldThrow<IllegalArgumentException> { CharacterOffset(-1) }
    }

    @Test
    fun `selection requires startOffset strictly less than endOffset and non-blank text`() {
        shouldThrow<IllegalArgumentException> {
            TextSelection(
                chapterIndex = ChapterIndex(0),
                startOffset = CharacterOffset(5),
                endOffset = CharacterOffset(5),
                selectedText = "word",
            )
        }
        shouldThrow<IllegalArgumentException> {
            TextSelection(
                chapterIndex = ChapterIndex(0),
                startOffset = CharacterOffset(0),
                endOffset = CharacterOffset(3),
                selectedText = "   ",
            )
        }
    }

    @Test
    fun `book rejects non-contiguous chapter indices`() {
        shouldThrow<IllegalArgumentException> {
            Book(
                id = BookId("white-nights"),
                title = "White Nights",
                author = "Fyodor Dostoyevsky",
                source = BookSource.LocalImport("white-nights.txt", BookFormat.PLAIN_TEXT),
                chapters =
                    listOf(
                        Chapter(ChapterIndex(0), "First Night", "Text 1"),
                        Chapter(ChapterIndex(2), "Third Night", "Text 3"),
                    ),
            )
        }
    }

    @Test
    fun `catalog book rejects non-https download URLs`() {
        shouldThrow<IllegalArgumentException> {
            CatalogBook(
                provider = CatalogProvider.PROJECT_GUTENBERG,
                remoteId = "36034",
                title = "White Nights",
                author = "Fyodor Dostoyevsky",
                downloadUrl = "http://insecure.example/book.epub",
                format = BookFormat.EPUB,
            )
        }
    }

    @Test
    fun `spoiler-safe context rejects selections past cutoff offset`() =
        runBlocking {
            val metadata = PassageMetadata("White Nights", "Fyodor Dostoyevsky", "First Night")
            checkAll(Arb.int(1..500), Arb.int(1..100)) { cutoff, extra ->
                val selection =
                    TextSelection(
                        chapterIndex = ChapterIndex(0),
                        startOffset = CharacterOffset(0),
                        endOffset = CharacterOffset(cutoff + extra),
                        selectedText = "passage",
                    )
                shouldThrow<IllegalArgumentException> {
                    SpoilerSafeContext.create(
                        metadata = metadata,
                        selection = selection,
                        precedingExcerpt = "passage",
                        cutoffPosition = ReadingPosition(ChapterIndex(0), CharacterOffset(cutoff)),
                    )
                }
            }
        }

    @Test
    fun `valid reading position compares chapter before offset`() {
        val earlier = ReadingPosition(ChapterIndex(0), CharacterOffset(999))
        val later = ReadingPosition(ChapterIndex(1), CharacterOffset(0))
        (earlier < later) shouldBe true
    }
}
