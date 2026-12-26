package com.zororead.catalog

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Fast, reliable primary catalog client powered by Open Library.
 * Supports instant search, cached topic/subject browsing, and free public-domain
 * Project Gutenberg / Internet Archive EPUB downloads.
 */
class OpenLibraryClient(
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true },
    private val client: HttpClient = HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 8_000
            requestTimeoutMillis = 12_000
            socketTimeoutMillis = 12_000
        }
    }
) {
    suspend fun browseSubject(topic: String, limit: Int = 24, offset: Int = 0): CatalogPage {
        val slug = when (topic.trim().lowercase()) {
            "", "all" -> "classic_literature"
            "sci-fi", "scifi", "science fiction" -> "science_fiction"
            "fantasy" -> "fantasy"
            "mystery" -> "mystery"
            "romance" -> "romance"
            "history" -> "history"
            "philosophy" -> "philosophy"
            "horror" -> "horror"
            else -> topic.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_")
        }

        return runCatching {
            val raw = client.get("https://openlibrary.org/subjects/$slug.json") {
                header("User-Agent", "ZoroRead/0.2 (Android)")
                parameter("limit", limit)
                parameter("offset", offset)
                parameter("ebooks", true)
            }.bodyAsText()

            val root = json.parseToJsonElement(raw).jsonObject
            val total = root["work_count"]?.jsonPrimitive?.intOrNull ?: 0
            val works = root["works"]?.jsonArray.orEmpty()
            val books = works.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                parseSubjectWork(obj)
            }

            CatalogPage(
                books = books.sortedByDescending { it.bestDownloadUrl != null },
                nextPage = if (books.size >= limit && offset + limit < total) (offset / limit) + 2 else null,
                totalCount = total
            )
        }.getOrElse { err ->
            CatalogPage(error = "Could not load $topic (${err.message ?: "network error"})")
        }
    }

    suspend fun search(query: String, limit: Int = 24): CatalogPage {
        val clean = query.trim()
        if (clean.isEmpty()) return CatalogPage()
        return runCatching {
            val raw = client.get(SEARCH_URL) {
                header("User-Agent", "ZoroRead/0.2 (Android)")
                parameter("q", clean)
                parameter("limit", limit)
                parameter(
                    "fields",
                    "key,title,author_name,first_publish_year,cover_i,subject,id_gutenberg,ia,ebook_access,edition_count"
                )
            }.bodyAsText()

            val root = json.parseToJsonElement(raw).jsonObject
            val docs = root["docs"]?.jsonArray.orEmpty()
            val total = root["numFound"]?.jsonPrimitive?.intOrNull ?: docs.size
            val books = docs.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                parseSearchDoc(obj)
            }.sortedByDescending { it.bestDownloadUrl != null }

            CatalogPage(
                books = books,
                nextPage = null,
                totalCount = total
            )
        }.getOrElse { err ->
            CatalogPage(error = "Search failed (${err.message ?: "network error"})")
        }
    }

    private fun parseSubjectWork(obj: JsonObject): CatalogBook? {
        val key = obj["key"]?.jsonPrimitive?.content ?: return null
        val title = obj["title"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val author = obj["authors"]?.jsonArray
            ?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content }
            ?.take(2)
            ?.joinToString(", ")
            .orEmpty()
            .ifBlank { "Unknown Author" }
        val coverId = obj["cover_id"]?.jsonPrimitive?.intOrNull
        val coverUrl = coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }
        val year = obj["first_publish_year"]?.jsonPrimitive?.intOrNull
        val editions = obj["edition_count"]?.jsonPrimitive?.intOrNull ?: 0
        val subjects = obj["subject"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content }
            ?.take(4)
            .orEmpty()

        val avail = obj["availability"]?.jsonObject
        val status = avail?.get("status")?.jsonPrimitive?.content
        val isPublic = status == "open" || obj["public_scan"]?.jsonPrimitive?.content == "true"
        val iaId = obj["ia"]?.jsonPrimitive?.content
            ?: avail?.get("identifier")?.jsonPrimitive?.content

        val epubUrl = if (isPublic && !iaId.isNullOrBlank()) {
            "https://archive.org/download/$iaId/$iaId.epub"
        } else null
        val pdfUrl = if (isPublic && !iaId.isNullOrBlank()) {
            "https://archive.org/download/$iaId/$iaId.pdf"
        } else null
        val txtUrl = if (isPublic && !iaId.isNullOrBlank()) {
            "https://archive.org/download/$iaId/${iaId}_djvu.txt"
        } else null

        return CatalogBook(
            id = "ol_${key.removePrefix("/works/")}",
            title = title,
            author = author,
            coverUrl = coverUrl,
            subjects = subjects,
            downloadCount = editions,
            epubUrl = epubUrl,
            pdfUrl = pdfUrl,
            txtUrl = txtUrl,
            source = CatalogSource.OPEN_LIBRARY,
            publishYear = year
        )
    }

    private fun parseSearchDoc(obj: JsonObject): CatalogBook? {
        val key = obj["key"]?.jsonPrimitive?.content ?: return null
        val title = obj["title"]?.jsonPrimitive?.content?.trim() ?: return null
        val author = obj["author_name"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content }
            ?.take(2)
            ?.joinToString(", ")
            .orEmpty()
            .ifBlank { "Unknown Author" }
        val coverId = obj["cover_i"]?.jsonPrimitive?.intOrNull
        val coverUrl = coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }
        val gutenbergId = obj["id_gutenberg"]?.jsonArray
            ?.firstOrNull()?.jsonPrimitive?.content?.toIntOrNull()
        val ebookAccess = obj["ebook_access"]?.jsonPrimitive?.content
        val iaId = obj["ia"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.content
        val year = obj["first_publish_year"]?.jsonPrimitive?.intOrNull
        val editions = obj["edition_count"]?.jsonPrimitive?.intOrNull ?: 0
        val subjects = obj["subject"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content }
            ?.take(4)
            .orEmpty()

        val epubUrl = when {
            gutenbergId != null -> "https://www.gutenberg.org/ebooks/$gutenbergId.epub3.images"
            ebookAccess == "public" && !iaId.isNullOrBlank() -> "https://archive.org/download/$iaId/$iaId.epub"
            else -> null
        }
        val pdfUrl = when {
            ebookAccess == "public" && !iaId.isNullOrBlank() -> "https://archive.org/download/$iaId/$iaId.pdf"
            else -> null
        }
        val txtUrl = when {
            gutenbergId != null -> "https://www.gutenberg.org/ebooks/$gutenbergId.txt.utf-8"
            ebookAccess == "public" && !iaId.isNullOrBlank() -> "https://archive.org/download/$iaId/${iaId}_djvu.txt"
            else -> null
        }

        return CatalogBook(
            id = gutenbergId?.let { "gutenberg_$it" } ?: "ol_${key.removePrefix("/works/")}",
            title = title,
            author = author,
            coverUrl = coverUrl,
            subjects = subjects,
            downloadCount = editions,
            epubUrl = epubUrl,
            pdfUrl = pdfUrl,
            txtUrl = txtUrl,
            source = if (gutenbergId != null) CatalogSource.GUTENDEX else CatalogSource.OPEN_LIBRARY,
            publishYear = year
        )
    }

    fun close() {
        client.close()
    }

    companion object {
        private const val SEARCH_URL = "https://openlibrary.org/search.json"
    }
}
