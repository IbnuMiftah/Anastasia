package com.anastasia.core.model

import kotlinx.serialization.Serializable

@JvmInline
@Serializable
value class BookId(val value: String) {
    init {
        require(value.isNotBlank()) { "BookId must not be blank." }
    }
}

@JvmInline
@Serializable
value class ChapterIndex(val value: Int) {
    init {
        require(value >= 0) { "ChapterIndex must be non-negative, was $value." }
    }
}

@JvmInline
@Serializable
value class CharacterOffset(val value: Int) : Comparable<CharacterOffset> {
    init {
        require(value >= 0) { "CharacterOffset must be non-negative, was $value." }
    }

    override fun compareTo(other: CharacterOffset): Int = value.compareTo(other.value)
}

@Serializable
data class ReadingPosition(
    val chapterIndex: ChapterIndex,
    val characterOffset: CharacterOffset,
) : Comparable<ReadingPosition> {
    override fun compareTo(other: ReadingPosition): Int {
        val chapterCmp = chapterIndex.value.compareTo(other.chapterIndex.value)
        return if (chapterCmp != 0) chapterCmp else characterOffset.compareTo(other.characterOffset)
    }
}

@Serializable
data class TextSelection(
    val chapterIndex: ChapterIndex,
    val startOffset: CharacterOffset,
    val endOffset: CharacterOffset,
    val selectedText: String,
) {
    init {
        require(startOffset < endOffset) {
            "TextSelection requires startOffset (${startOffset.value}) < endOffset (${endOffset.value})."
        }
        require(selectedText.isNotBlank()) {
            "TextSelection.selectedText must not be blank."
        }
    }
}

@Serializable
sealed interface BookSource {
    @Serializable
    data class PublicDomainCatalog(
        val provider: CatalogProvider,
        val remoteId: String,
        val downloadUrl: String,
    ) : BookSource

    @Serializable
    data class LocalImport(
        val originalFileName: String,
        val format: BookFormat,
    ) : BookSource
}

@Serializable
enum class CatalogProvider {
    STANDARD_EBOOKS,
    PROJECT_GUTENBERG,
}

@Serializable
enum class BookFormat {
    EPUB,
    PLAIN_TEXT,
}

@Serializable
data class CatalogBook(
    val provider: CatalogProvider,
    val remoteId: String,
    val title: String,
    val author: String,
    val downloadUrl: String,
    val format: BookFormat,
) {
    init {
        require(remoteId.isNotBlank()) { "CatalogBook.remoteId must not be blank." }
        require(title.isNotBlank()) { "CatalogBook.title must not be blank." }
        require(downloadUrl.startsWith("https://")) {
            "CatalogBook.downloadUrl must use HTTPS: $downloadUrl"
        }
    }
}

@Serializable
data class Chapter(
    val index: ChapterIndex,
    val title: String,
    val body: String,
)

@Serializable
data class Book(
    val id: BookId,
    val title: String,
    val author: String,
    val source: BookSource,
    val chapters: List<Chapter>,
    val currentPosition: ReadingPosition = ReadingPosition(ChapterIndex(0), CharacterOffset(0)),
) {
    init {
        require(title.isNotBlank()) { "Book.title must not be blank." }
        require(chapters.isNotEmpty()) { "Book must contain at least one chapter." }
        chapters.forEachIndexed { expectedIdx, chapter ->
            require(chapter.index.value == expectedIdx) {
                "Chapter at position $expectedIdx has mismatched index ${chapter.index.value}."
            }
        }
        require(currentPosition.chapterIndex.value < chapters.size) {
            "ReadingPosition chapterIndex (${currentPosition.chapterIndex.value}) " +
                "exceeds chapters size (${chapters.size})."
        }
    }
}
