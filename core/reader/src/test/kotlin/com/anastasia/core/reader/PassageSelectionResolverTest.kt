package com.anastasia.core.reader

import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PassageSelectionResolverTest {
    private val chapter =
        Chapter(
            index = ChapterIndex(0),
            title = "First Night",
            body = "It was a wonderful night in Petersburg. Was it really Nastenka's dream?",
        )

    @Test
    fun `word granularity resolves tapped word and strips trailing period`() {
        val offsetInPetersburg = chapter.body.indexOf("Petersburg") + 4
        val selection =
            PassageSelectionResolver.resolve(
                chapter = chapter,
                charOffset = offsetInPetersburg,
                granularity = SelectionGranularity.WORD,
            ).shouldNotBeNull()

        selection.selectedText shouldBe "Petersburg"
        chapter.body.substring(selection.startOffset.value, selection.endOffset.value) shouldBe "Petersburg"
    }

    @Test
    fun `word granularity preserves internal apostrophe`() {
        val offset = chapter.body.indexOf("Nastenka's") + 2
        val selection =
            PassageSelectionResolver.resolve(
                chapter = chapter,
                charOffset = offset,
                granularity = SelectionGranularity.WORD,
            ).shouldNotBeNull()

        selection.selectedText shouldBe "Nastenka's"
    }

    @Test
    fun `sentence granularity resolves complete surrounding sentence`() {
        val offset = chapter.body.indexOf("wonderful")
        val selection =
            PassageSelectionResolver.resolve(
                chapter = chapter,
                charOffset = offset,
                granularity = SelectionGranularity.SENTENCE,
            ).shouldNotBeNull()

        selection.selectedText shouldBe "It was a wonderful night in Petersburg."
        chapter.body.substring(selection.startOffset.value, selection.endOffset.value) shouldBe
            "It was a wonderful night in Petersburg."
    }

    @Test
    fun `range resolution expands to full word boundaries in either drag direction`() {
        val start = chapter.body.indexOf("wonderful") + 2
        val end = chapter.body.indexOf("night") + 2
        val forward = PassageSelectionResolver.resolveRange(chapter, start, end).shouldNotBeNull()
        val backward = PassageSelectionResolver.resolveRange(chapter, end, start).shouldNotBeNull()

        forward.selectedText shouldBe "wonderful night"
        backward shouldBe forward
    }

    @Test
    fun `blank chapter returns null cleanly`() {
        val emptyChapter = Chapter(index = ChapterIndex(0), title = "Empty", body = "   ")
        PassageSelectionResolver.resolve(emptyChapter, 0, SelectionGranularity.WORD).shouldBeNull()
        PassageSelectionResolver.resolveRange(emptyChapter, 0, 1).shouldBeNull()
    }
}
