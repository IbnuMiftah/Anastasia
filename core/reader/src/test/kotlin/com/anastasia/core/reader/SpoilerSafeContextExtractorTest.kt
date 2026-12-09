package com.anastasia.core.reader

import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.SelectionKind
import com.anastasia.core.model.TextSelection
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

class SpoilerSafeContextExtractorTest {
    private val extractor = SpoilerSafeContextExtractor(maxPrecedingChars = 120)

    @Test
    fun `extracted context never contains characters after selection endOffset`() =
        runBlocking {
            checkAll(Arb.string(minSize = 10, maxSize = 80), Arb.int(1..20)) { prefix, _ ->
                val cleanPrefix = prefix.replace("SPOILER_SENTINEL", "x").ifBlank { "word" }
                val futureText = " SPOILER_SENTINEL Nastenka leaves at dawn."
                val body = "$cleanPrefix$futureText"
                val book =
                    Book(
                        id = BookId("white-nights"),
                        title = "White Nights",
                        author = "Fyodor Dostoyevsky",
                        source = BookSource.LocalImport("white-nights.txt", BookFormat.PLAIN_TEXT),
                        chapters = listOf(Chapter(ChapterIndex(0), "First Night", body)),
                    )
                val selection =
                    TextSelection(
                        chapterIndex = ChapterIndex(0),
                        startOffset = CharacterOffset(0),
                        endOffset = CharacterOffset(cleanPrefix.length),
                        selectedText = cleanPrefix,
                    )

                val context = extractor.extract(book, selection)
                context.precedingExcerpt shouldNotContain "SPOILER_SENTINEL"
                context.cutoffPosition.characterOffset.value shouldBe cleanPrefix.length
            }
        }

    @Test
    fun `selection classifier distinguishes word phrase and sentence`() {
        extractor.classifySelection("dreamer") shouldBe SelectionKind.WORD
        extractor.classifySelection("my dear Nastenka") shouldBe SelectionKind.PHRASE
        val sentence = "It was a wonderful night, such a night as is only possible when we are young."
        extractor.classifySelection(sentence) shouldBe SelectionKind.SENTENCE
    }
}
