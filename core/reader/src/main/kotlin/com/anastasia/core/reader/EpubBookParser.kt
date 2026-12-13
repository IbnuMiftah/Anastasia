package com.anastasia.core.reader

import com.anastasia.core.model.Book
import com.anastasia.core.model.BookFormat
import com.anastasia.core.model.BookId
import com.anastasia.core.model.BookSource
import com.anastasia.core.model.Chapter
import com.anastasia.core.model.ChapterIndex
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class BookImportException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

object EpubBookParser {
    private val scriptRegex =
        Regex("""<script[^>]*>.*?</script>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val styleRegex =
        Regex("""<style[^>]*>.*?</style>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val blockTagRegex = Regex("""</(p|div|h[1-6]|li|br\s*/?)>""", RegexOption.IGNORE_CASE)
    private val tagRegex = Regex("""<[^>]+>""")
    private val headingRegex =
        Regex("""<h[1-3][^>]*>(.*?)</h[1-3]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val whitespaceRegex = Regex("""\s+""")

    fun parse(
        bookId: BookId,
        source: BookSource,
        input: InputStream,
    ): Book {
        val entries = readZipEntries(input)
        val containerXml = requireEntry(entries, "META-INF/container.xml")
        val opfPath = extractRootFilePath(containerXml)
        val opfBytes = requireEntry(entries, opfPath)
        val opfDir = opfPath.substringBeforeLast('/', missingDelimiterValue = "")

        val parsedPackage = parseOpf(opfBytes)
        val chapters = extractChapters(entries, opfDir, parsedPackage.spineHrefs)

        return Book(
            id = bookId,
            title = parsedPackage.title.ifBlank { "Untitled Book" },
            author = parsedPackage.author.ifBlank { "Unknown Author" },
            source = source,
            chapters = chapters,
        )
    }

    fun parsePlainText(
        bookId: BookId,
        fileName: String,
        rawText: String,
    ): Book {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            throw BookImportException("Imported text file '$fileName' is empty.")
        }
        val title =
            fileName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace(whitespaceRegex, " ")
                .trim()
                .ifBlank { "Imported Book" }
        return Book(
            id = bookId,
            title = title,
            author = "Local Import",
            source = BookSource.LocalImport(fileName, BookFormat.PLAIN_TEXT),
            chapters = listOf(Chapter(ChapterIndex(0), title, trimmed)),
        )
    }

    private fun requireEntry(
        entries: Map<String, ByteArray>,
        path: String,
    ): ByteArray = entries[path] ?: throw BookImportException("Invalid EPUB: missing '$path'.")

    private fun extractChapters(
        entries: Map<String, ByteArray>,
        opfDir: String,
        spineHrefs: List<String>,
    ): List<Chapter> {
        val chapters =
            spineHrefs.mapIndexedNotNull { idx, href ->
                val resolvedPath = if (opfDir.isEmpty()) href else "$opfDir/$href"
                val htmlBytes = entries[resolvedPath] ?: return@mapIndexedNotNull null
                val html = htmlBytes.toString(Charsets.UTF_8)
                val plainBody = stripHtmlToText(html)
                if (plainBody.isBlank()) return@mapIndexedNotNull null
                Chapter(
                    index = ChapterIndex(idx),
                    title = extractHeading(html) ?: "Section ${idx + 1}",
                    body = plainBody,
                )
            }.mapIndexed { normalizedIdx, chapter ->
                chapter.copy(index = ChapterIndex(normalizedIdx))
            }

        if (chapters.isEmpty()) {
            throw BookImportException("EPUB contains no readable text chapters.")
        }
        return chapters
    }

    private fun readZipEntries(input: InputStream): Map<String, ByteArray> {
        val map = linkedMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    map[entry.name] = zip.readBytes()
                }
                entry = zip.nextEntry
            }
        }
        return map
    }

    private fun extractRootFilePath(containerXml: ByteArray): String {
        val doc = newXmlBuilder().parse(ByteArrayInputStream(containerXml))
        val rootFiles = doc.getElementsByTagName("rootfile")
        for (i in 0 until rootFiles.length) {
            val element = rootFiles.item(i) as? Element ?: continue
            val path = element.getAttribute("full-path")
            if (path.isNotBlank()) return path
        }
        throw BookImportException("Invalid EPUB container.xml: no rootfile full-path.")
    }

    private fun parseOpf(opfBytes: ByteArray): OpfPackage {
        val doc = newXmlBuilder().parse(ByteArrayInputStream(opfBytes))
        val title = doc.getElementsByTagName("dc:title").item(0)?.textContent?.trim().orEmpty()
        val author = doc.getElementsByTagName("dc:creator").item(0)?.textContent?.trim().orEmpty()

        val manifestById = mutableMapOf<String, String>()
        val items = doc.getElementsByTagName("item")
        for (i in 0 until items.length) {
            val el = items.item(i) as? Element ?: continue
            val id = el.getAttribute("id")
            val href = el.getAttribute("href")
            if (id.isNotBlank() && href.isNotBlank()) {
                manifestById[id] = href
            }
        }

        val spineHrefs = mutableListOf<String>()
        val itemRefs = doc.getElementsByTagName("itemref")
        for (i in 0 until itemRefs.length) {
            val el = itemRefs.item(i) as? Element ?: continue
            val idRef = el.getAttribute("idref")
            manifestById[idRef]?.let { spineHrefs += it }
        }

        return OpfPackage(title = title, author = author, spineHrefs = spineHrefs)
    }

    private fun newXmlBuilder() =
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }.newDocumentBuilder()

    private fun extractHeading(html: String): String? {
        val match = headingRegex.find(html)
        return match?.groupValues?.getOrNull(1)?.let(::stripHtmlToText)?.takeIf { it.isNotBlank() }
    }

    private fun stripHtmlToText(html: String): String =
        html
            .replace(scriptRegex, " ")
            .replace(styleRegex, " ")
            .replace(blockTagRegex, "\n")
            .replace(tagRegex, "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("""[ \t]+"""), " ")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()

    private data class OpfPackage(
        val title: String,
        val author: String,
        val spineHrefs: List<String>,
    )
}
