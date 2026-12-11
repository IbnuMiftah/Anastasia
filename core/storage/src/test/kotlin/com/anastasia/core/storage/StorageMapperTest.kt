package com.anastasia.core.storage

import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.CatalogProvider
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.FollowUpTurn
import com.anastasia.core.model.LookupEntry
import com.anastasia.core.model.LookupId
import com.anastasia.core.model.QuickExplanation
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SelectionKind
import com.anastasia.core.model.TextSelection
import com.anastasia.core.model.TurnRole
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StorageMapperTest {
    @Test
    fun `book round-trips losslessly through BookEntity`() {
        val book =
            Book(
                id = BookId("gutenberg-36034"),
                title = "White Nights",
                author = "Fyodor Dostoyevsky",
                source =
                    BookSource.PublicDomainCatalog(
                        provider = CatalogProvider.PROJECT_GUTENBERG,
                        remoteId = "36034",
                        downloadUrl = "https://www.gutenberg.org/ebooks/36034.epub3.images",
                    ),
                chapters = listOf(Chapter(ChapterIndex(0), "First Night", "It was a wonderful night.")),
                currentPosition = ReadingPosition(ChapterIndex(0), CharacterOffset(12)),
            )

        val restored = StorageMapper.toDomain(StorageMapper.toEntity(book))
        restored shouldBe book
    }

    @Test
    fun `lookup entry with follow-up turns round-trips losslessly through LookupEntryEntity`() {
        val entry =
            LookupEntry(
                id = LookupId("lookup-1"),
                bookId = BookId("local-1"),
                bookTitle = "White Nights",
                selection =
                    TextSelection(
                        chapterIndex = ChapterIndex(0),
                        startOffset = CharacterOffset(0),
                        endOffset = CharacterOffset(10),
                        selectedText = "Petersburg",
                    ),
                kind = SelectionKind.WORD,
                explanation = QuickExplanation("Saint Petersburg, Russia.", "Imperial capital."),
                followUpTurns =
                    listOf(
                        FollowUpTurn(TurnRole.READER, "Why white nights?", 1_700_000_000_100L),
                        FollowUpTurn(TurnRole.GUIDE, "Summer twilight lasts all night.", 1_700_000_000_200L),
                    ),
                createdAtEpochMillis = 1_700_000_000_000L,
            )

        val restored = StorageMapper.toDomain(StorageMapper.toEntity(entry))
        restored shouldBe entry
    }

    @Test
    fun `local import book source round-trips cleanly`() {
        val book =
            Book(
                id = BookId("local-2"),
                title = "Notes",
                author = "Local Import",
                source = BookSource.LocalImport("notes.epub", BookFormat.EPUB),
                chapters = listOf(Chapter(ChapterIndex(0), "Chapter 1", "Body text.")),
            )
        StorageMapper.toDomain(StorageMapper.toEntity(book)) shouldBe book
    }
}
