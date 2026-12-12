package com.anastasia.core.reader

import com.anastasia.core.model.Chapter
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.TextSelection

enum class SelectionGranularity {
    WORD,
    SENTENCE,
}

object PassageSelectionResolver {
    fun resolve(
        chapter: Chapter,
        charOffset: Int,
        granularity: SelectionGranularity,
    ): TextSelection? {
        val body = chapter.body
        if (body.isBlank()) return null

        val clampedOffset = charOffset.coerceIn(0, body.lastIndex)
        val range =
            when (granularity) {
                SelectionGranularity.WORD -> findWordRange(body, clampedOffset)
                SelectionGranularity.SENTENCE -> findSentenceRange(body, clampedOffset)
            }
        return range?.let { buildSelection(chapter, it) }
    }

    fun resolveRange(
        chapter: Chapter,
        startOffset: Int,
        endOffset: Int,
    ): TextSelection? {
        val body = chapter.body
        if (body.isBlank()) return null

        val clampedStart = startOffset.coerceIn(0, body.lastIndex)
        val clampedEnd = endOffset.coerceIn(0, body.lastIndex)
        val low = minOf(clampedStart, clampedEnd)
        val high = maxOf(clampedStart, clampedEnd)
        val startRange = findWordRange(body, low)
        val endRange = findWordRange(body, high)
        val mergedStart = startRange?.first ?: low
        val mergedEnd = endRange?.last ?: high
        return buildSelection(chapter, mergedStart..mergedEnd)
    }

    private fun buildSelection(
        chapter: Chapter,
        range: IntRange,
    ): TextSelection? {
        val body = chapter.body
        val rawText = body.substring(range.first, range.last + 1)
        val leadingTrim = rawText.indexOfFirst { !it.isWhitespace() }
        val lastNonWhitespace = rawText.indexOfLast { !it.isWhitespace() }
        if (leadingTrim < 0 || lastNonWhitespace < leadingTrim) return null

        val start = range.first + leadingTrim
        val endExclusive = range.first + lastNonWhitespace + 1
        return TextSelection(
            chapterIndex = chapter.index,
            startOffset = CharacterOffset(start),
            endOffset = CharacterOffset(endExclusive),
            selectedText = body.substring(start, endExclusive),
        )
    }

    private fun findWordRange(
        body: String,
        offset: Int,
    ): IntRange? {
        val anchor = findWordAnchor(body, offset) ?: return null
        var start = anchor
        while (start > 0 && isWordChar(body[start - 1])) {
            start -= 1
        }
        var end = anchor
        while (end < body.lastIndex && isWordChar(body[end + 1])) {
            end += 1
        }
        return trimWordEdgePunctuation(body, start, end)
    }

    private fun findWordAnchor(
        body: String,
        offset: Int,
    ): Int? =
        when {
            isWordChar(body[offset]) -> offset
            offset > 0 && isWordChar(body[offset - 1]) -> offset - 1
            offset < body.lastIndex && isWordChar(body[offset + 1]) -> offset + 1
            else -> null
        }

    private fun trimWordEdgePunctuation(
        body: String,
        initialStart: Int,
        initialEnd: Int,
    ): IntRange? {
        var start = initialStart
        var end = initialEnd
        while (start <= end && !body[start].isLetterOrDigit()) {
            start += 1
        }
        while (end >= start && !body[end].isLetterOrDigit()) {
            end -= 1
        }
        return if (start <= end) start..end else null
    }

    private fun findSentenceRange(
        body: String,
        offset: Int,
    ): IntRange {
        var start = offset
        while (start > 0 && !isSentenceBoundary(body[start - 1])) {
            start -= 1
        }
        var end = offset
        while (end < body.lastIndex && !isSentenceBoundary(body[end])) {
            end += 1
        }
        if (body[end] == '\n' && end > start) {
            end -= 1
        }
        return start..end
    }

    private fun isWordChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '\'' || ch == '\u2019' || ch == '-'

    private fun isSentenceBoundary(ch: Char): Boolean = ch == '.' || ch == '!' || ch == '?' || ch == '\n'
}
