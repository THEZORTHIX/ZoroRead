package com.zororead.app.data.books

import android.text.Html
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.StringReader
import java.util.zip.ZipFile

data class BookChapter(
    val index: Int,
    val title: String,
    val paragraphs: List<String>
)

data class ParsedBook(
    val title: String,
    val author: String,
    val chapters: List<BookChapter>
)

data class EpubMeta(
    val title: String?,
    val author: String?,
    val coverBytes: ByteArray? = null,
    val coverExt: String = "jpg"
)

/**
 * Pure Kotlin/Android EPUB (ZIP + OPF + XHTML) and plain-TXT parser.
 * Zero heavy SDK dependencies; extracts readable chapters and embedded covers.
 */
object EpubParser {

    // In-memory LRU cache of the last 3 parsed books for instant reopening
    private val parsedCache = object : LinkedHashMap<String, ParsedBook>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ParsedBook>?): Boolean = size > 3
    }

    fun parseMetadata(file: File): EpubMeta {
        return runCatching {
            ZipFile(file).use { zip ->
                val opfPath = findOpfPath(zip) ?: return@use EpubMeta(null, null)
                val opfDir = opfPath.substringBeforeLast("/", "")
                val opfXml = readEntryText(zip, opfPath) ?: return@use EpubMeta(null, null)
                val opf = parseOpf(opfXml)

                var coverHref: String? = null
                if (opf.coverId != null) {
                    coverHref = opf.manifest[opf.coverId]?.href
                }
                if (coverHref == null) {
                    coverHref = opf.manifest.values.firstOrNull {
                        it.properties?.contains("cover-image") == true ||
                            (it.mediaType?.startsWith("image/") == true && it.id.contains("cover", true))
                    }?.href
                }

                val coverBytes = coverHref?.let { href ->
                    val entryPath = resolvePath(opfDir, href)
                    zip.getEntry(entryPath)?.let { entry ->
                        zip.getInputStream(entry).use { it.readBytes() }
                    }
                }
                val ext = coverHref?.substringAfterLast(".", "jpg")?.lowercase()
                    ?.takeIf { it in setOf("jpg", "jpeg", "png", "webp") } ?: "jpg"

                EpubMeta(
                    title = opf.title?.takeIf { it.isNotBlank() },
                    author = opf.author?.takeIf { it.isNotBlank() },
                    coverBytes = coverBytes,
                    coverExt = ext
                )
            }
        }.getOrElse { EpubMeta(null, null) }
    }

    fun parseBook(file: File, format: String, fallbackTitle: String, fallbackAuthor: String): ParsedBook {
        val cacheKey = "${file.absolutePath}:${file.length()}:${file.lastModified()}"
        synchronized(parsedCache) {
            parsedCache[cacheKey]?.let { return it }
        }
        val parsed = if (format.equals("TXT", ignoreCase = true)) {
            parseTxt(file, fallbackTitle, fallbackAuthor)
        } else {
            runCatching {
                ZipFile(file).use { zip ->
                    val opfPath = findOpfPath(zip) ?: error("Missing container.xml / OPF")
                    val opfDir = opfPath.substringBeforeLast("/", "")
                    val opfXml = readEntryText(zip, opfPath) ?: error("Could not read OPF")
                    val opf = parseOpf(opfXml)

                    val chapters = mutableListOf<BookChapter>()
                    for (idref in opf.spine) {
                        val item = opf.manifest[idref] ?: continue
                        val fullPath = resolvePath(opfDir, item.href)
                        val xhtml = readEntryText(zip, fullPath) ?: continue
                        val (extractedTitle, paragraphs) = htmlToParagraphs(xhtml)
                        if (paragraphs.isEmpty()) continue
                        val chTitle = extractedTitle?.takeIf { it.isNotBlank() && it.length <= 90 }
                            ?: "Section ${chapters.size + 1}"
                        chapters.add(
                            BookChapter(
                                index = chapters.size,
                                title = chTitle,
                                paragraphs = paragraphs
                            )
                        )
                    }

                    if (chapters.isEmpty()) {
                        error("No readable chapters found in EPUB")
                    }

                    ParsedBook(
                        title = opf.title?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                        author = opf.author?.takeIf { it.isNotBlank() } ?: fallbackAuthor,
                        chapters = chapters
                    )
                }
            }.getOrElse {
                parseTxt(file, fallbackTitle, fallbackAuthor)
            }
        }
        synchronized(parsedCache) {
            parsedCache[cacheKey] = parsed
        }
        return parsed
    }

    private fun parseTxt(file: File, fallbackTitle: String, fallbackAuthor: String): ParsedBook {
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrElse { "" }
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
        val blocks = normalized.split(Regex("\n\\s*\n"))
            .map { it.replace("\n", " ").trim() }
            .filter { it.isNotBlank() }

        val chunkSize = 40
        val chapters = if (blocks.isEmpty()) {
            listOf(BookChapter(0, "Chapter 1", listOf("This file appears empty or unreadable.")))
        } else {
            blocks.chunked(chunkSize).mapIndexed { idx, paras ->
                BookChapter(
                    index = idx,
                    title = "Part ${idx + 1}",
                    paragraphs = paras
                )
            }
        }
        return ParsedBook(fallbackTitle, fallbackAuthor, chapters)
    }

    private fun findOpfPath(zip: ZipFile): String? {
        val containerXml = readEntryText(zip, "META-INF/container.xml") ?: return null
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(containerXml))
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name.endsWith("rootfile")) {
                val fullPath = parser.getAttributeValue(null, "full-path")
                if (!fullPath.isNullOrBlank()) return fullPath
            }
            event = parser.next()
        }
        return null
    }

    private data class ManifestItem(
        val id: String,
        val href: String,
        val mediaType: String?,
        val properties: String?
    )

    private data class OpfData(
        val title: String?,
        val author: String?,
        val coverId: String?,
        val manifest: Map<String, ManifestItem>,
        val spine: List<String>
    )

    private fun parseOpf(xml: String): OpfData {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var title: String? = null
        var author: String? = null
        var coverId: String? = null
        val manifest = linkedMapOf<String, ManifestItem>()
        val spine = mutableListOf<String>()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val tag = parser.name.substringAfter(":")
                when (tag) {
                    "title" -> if (title == null) {
                        title = runCatching { parser.nextText().trim() }.getOrNull()
                    }
                    "creator" -> if (author == null) {
                        author = runCatching { parser.nextText().trim() }.getOrNull()
                    }
                    "meta" -> {
                        val name = parser.getAttributeValue(null, "name")
                        val content = parser.getAttributeValue(null, "content")
                        if (name == "cover" && !content.isNullOrBlank()) {
                            coverId = content
                        }
                    }
                    "item" -> {
                        val id = parser.getAttributeValue(null, "id")
                        val href = parser.getAttributeValue(null, "href")
                        if (!id.isNullOrBlank() && !href.isNullOrBlank()) {
                            manifest[id] = ManifestItem(
                                id = id,
                                href = href,
                                mediaType = parser.getAttributeValue(null, "media-type"),
                                properties = parser.getAttributeValue(null, "properties")
                            )
                        }
                    }
                    "itemref" -> {
                        val idref = parser.getAttributeValue(null, "idref")
                        if (!idref.isNullOrBlank()) spine.add(idref)
                    }
                }
            }
            event = parser.next()
        }
        return OpfData(title, author, coverId, manifest, spine)
    }

    private fun htmlToParagraphs(rawHtml: String): Pair<String?, List<String>> {
        val cleaned = rawHtml
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), "")
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), "")
            .replace(Regex("(?is)<head[^>]*>.*?</head>"), "")

        val headingRegex = Regex("(?is)<h[1-3][^>]*>(.*?)</h[1-3]>")
        val extractedTitle = headingRegex.find(cleaned)?.groupValues?.getOrNull(1)
            ?.let { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() }
            ?.replace(Regex("\\s+"), " ")
            ?.takeIf { it.isNotBlank() }

        val withBreaks = cleaned
            .replace(Regex("(?i)</(p|div|h[1-6]|li|blockquote|br\\s*/?)>"), "\n\n")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")

        val plain = Html.fromHtml(withBreaks, Html.FROM_HTML_MODE_LEGACY).toString()
        val paragraphs = plain
            .split(Regex("\n\\s*\n"))
            .map { it.replace(Regex("[ \\t\\r\\n]+"), " ").trim() }
            .filter { it.isNotBlank() }

        return extractedTitle to paragraphs
    }

    private fun readEntryText(zip: ZipFile, path: String): String? {
        val entry = zip.getEntry(path)
            ?: zip.getEntry(path.replace("%20", " "))
            ?: return null
        return zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun resolvePath(baseDir: String, href: String): String {
        val cleanHref = href.substringBefore("#").replace("%20", " ")
        if (baseDir.isEmpty()) return cleanHref.trimStart('/')
        val combined = "$baseDir/$cleanHref"
        val parts = mutableListOf<String>()
        for (p in combined.split("/")) {
            when (p) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(p)
            }
        }
        return parts.joinToString("/")
    }
}
