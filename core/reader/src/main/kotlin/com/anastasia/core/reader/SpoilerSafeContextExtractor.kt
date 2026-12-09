package com.anastasia.core.reader

import com.anastasia.core.model.Book
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.PassageMetadata
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SelectionKind
import com.anastasia.core.model.SpoilerSafeContext
import com.anastasia.core.model.TextSelection

class SpoilerSafeContextExtractor(
    private val maxPrecedingChars: Int = DEFAULT_MAX_PRECEDING_CHARS,
) {
    init {
        require(maxPrecedingChars > 0) { "maxPrecedingChars must be positive." }
    }

    fun extract(
        book: Book,
        selection: TextSelection,
    ): SpoilerSafeContext {
        val chapter =
            book.chapters.getOrNull(selection.chapterIndex.value)
                ?: error("Chapter index ${selection.chapterIndex.value} out of bounds.")

        val safeCutoffOffset = minOf(selection.endOffset.value, chapter.body.length)
        val windowStart = maxOf(0, safeCutoffOffset - maxPrecedingChars)
        val precedingExcerpt = chapter.body.substring(windowStart, safeCutoffOffset)

        val clampedSelection =
            TextSelection(
                chapterIndex = selection.chapterIndex,
                startOffset = CharacterOffset(minOf(selection.startOffset.value, safeCutoffOffset - 1)),
                endOffset = CharacterOffset(safeCutoffOffset),
                selectedText = selection.selectedText,
            )

        return SpoilerSafeContext.create(
            metadata =
                PassageMetadata(
                    bookTitle = book.title,
                    author = book.author,
                    chapterTitle = chapter.title,
                ),
            selection = clampedSelection,
            precedingExcerpt = precedingExcerpt,
            cutoffPosition =
                ReadingPosition(
                    chapterIndex = selection.chapterIndex,
                    characterOffset = CharacterOffset(safeCutoffOffset),
                ),
        )
    }

    fun classifySelection(selectedText: String): SelectionKind {
        val normalized = selectedText.trim()
        val hasSentencePunctuation = normalized.any { it == '.' || it == '!' || it == '?' || it == ';' }
        val wordCount = normalized.split(Regex("""\s+""")).count { it.isNotEmpty() }
        return when {
            hasSentencePunctuation || wordCount >= SENTENCE_WORD_THRESHOLD -> SelectionKind.SENTENCE
            wordCount > 1 -> SelectionKind.PHRASE
            else -> SelectionKind.WORD
        }
    }

    private companion object {
        const val DEFAULT_MAX_PRECEDING_CHARS = 800
        const val SENTENCE_WORD_THRESHOLD = 8
    }
}
