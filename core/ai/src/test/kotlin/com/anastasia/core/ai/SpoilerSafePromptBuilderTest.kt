package com.anastasia.core.ai

import com.anastasia.core.model.ChapterIndex
import com.anastasia.core.model.CharacterOffset
import com.anastasia.core.model.PassageMetadata
import com.anastasia.core.model.ReadingPosition
import com.anastasia.core.model.SpoilerSafeContext
import com.anastasia.core.model.TextSelection
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test

class SpoilerSafePromptBuilderTest {
    @Test
    fun `prompt includes book metadata spoiler guard and selected passage`() {
        val context =
            SpoilerSafeContext.create(
                metadata = PassageMetadata("White Nights", "Fyodor Dostoyevsky", "First Night"),
                selection =
                    TextSelection(
                        chapterIndex = ChapterIndex(0),
                        startOffset = CharacterOffset(0),
                        endOffset = CharacterOffset(10),
                        selectedText = "Petersburg",
                    ),
                precedingExcerpt = "Petersburg",
                cutoffPosition = ReadingPosition(ChapterIndex(0), CharacterOffset(10)),
            )

        val prompt = SpoilerSafePromptBuilder.buildQuickPrompt(context)
        prompt shouldContain "White Nights"
        prompt shouldContain "STRICT RULE: Do NOT reveal or hint at plot events beyond the excerpt below."
        prompt shouldContain "\"Petersburg\""
    }

    @Test
    fun `gemini parser decodes fenced JSON into QuickExplanation`() {
        val raw =
            """
            ```json
            {
              "plainMeaning": "Saint Petersburg, Russia's imperial capital at the time.",
              "literaryOrHistoricalNote": "Its summer twilight gives White Nights its title."
            }
            ```
            """.trimIndent()

        val parsed = GeminiResponseParser.parseQuickExplanation(raw).getOrThrow()
        parsed.plainMeaning shouldBe "Saint Petersburg, Russia's imperial capital at the time."
        parsed.literaryOrHistoricalNote shouldBe "Its summer twilight gives White Nights its title."
    }
}
