package com.anastasia.core.reader

import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubBookParserTest {
    @Test
    fun `parses valid minimal EPUB into chapters and metadata`() {
        val html =
            "<h1>First Night</h1>" +
                "<p>It was a wonderful night, such a night as is only possible when we are young.</p>"
        val epubBytes =
            buildMinimalEpub(
                title = "White Nights",
                author = "Fyodor Dostoyevsky",
                chapterTitle = "First Night",
                chapterHtml = html,
            )

        val book =
            EpubBookParser.parse(
                bookId = BookId("white-nights"),
                source = BookSource.LocalImport("white-nights.epub", BookFormat.EPUB),
                input = ByteArrayInputStream(epubBytes),
            )

        book.title shouldBe "White Nights"
        book.author shouldBe "Fyodor Dostoyevsky"
        book.chapters shouldHaveSize 1
        book.chapters.first().title shouldBe "First Night"
        book.chapters.first().body shouldContain "wonderful night"
    }

    @Test
    fun `normalizes underscored plain text filenames into clean book titles`() {
        val book =
            EpubBookParser.parsePlainText(
                bookId = BookId("pride-and-prejudice"),
                fileName = "Pride_and_Prejudice.txt",
                rawText = "It is a truth universally acknowledged.",
            )

        book.title shouldBe "Pride and Prejudice"
        book.chapters.first().title shouldBe "Pride and Prejudice"
    }

    @Test
    fun `rejects invalid EPUB without container xml`() {
        val badZip =
            ByteArrayOutputStream().apply {
                ZipOutputStream(this).use { zip ->
                    zip.putNextEntry(ZipEntry("hello.txt"))
                    zip.write("not an epub".toByteArray())
                    zip.closeEntry()
                }
            }.toByteArray()

        shouldThrow<BookImportException> {
            EpubBookParser.parse(
                bookId = BookId("bad"),
                source = BookSource.LocalImport("bad.epub", BookFormat.EPUB),
                input = ByteArrayInputStream(badZip),
            )
        }
    }

    private fun buildMinimalEpub(
        title: String,
        author: String,
        chapterTitle: String,
        chapterHtml: String,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("META-INF/container.xml"))
            zip.write(
                """
                <?xml version="1.0"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent().toByteArray(),
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zip.write(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <package xmlns="http://www.idpf.org/opf" version="3.0">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:title>$title</dc:title>
                    <dc:creator>$author</dc:creator>
                  </metadata>
                  <manifest>
                    <item id="ch1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine>
                    <itemref idref="ch1"/>
                  </spine>
                </package>
                """.trimIndent().toByteArray(),
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("OEBPS/chapter1.xhtml"))
            zip.write(
                """
                <html xmlns="http://www.w3.org/1999/xhtml">
                  <head><title>$chapterTitle</title></head>
                  <body>$chapterHtml</body>
                </html>
                """.trimIndent().toByteArray(),
            )
            zip.closeEntry()
        }
        return out.toByteArray()
    }
}
