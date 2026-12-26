package com.zororead.catalog

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Fetches free, legal, auto-updating public domain books (79,000+ titles)
 * from Project Gutenberg via the Gutendex JSON API (tight timeouts so slow searches never hang).
 */
class GutendexClient(
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true },
    private val client: HttpClient = HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 6_000
            requestTimeoutMillis = 8_000
            socketTimeoutMillis = 8_000
        }
    }
) {
    suspend fun browse(
        query: String? = null,
        topic: String? = null,
        page: Int = 1,
        sort: String = "popular"
    ): CatalogPage {
        return runCatching {
            val raw = client.get(BASE_URL) {
                parameter("page", page)
                parameter("sort", sort)
                query?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("search", it) }
                topic?.trim()?.takeIf { it.isNotEmpty() && !it.equals("All", true) }?.let {
                    parameter("topic", it.lowercase())
                }
            }.bodyAsText()

            val root = json.parseToJsonElement(raw).jsonObject
            val count = root["count"]?.jsonPrimitive?.intOrNull ?: 0
            val nextUrl = root["next"]?.jsonPrimitive?.content
            val results = root["results"]?.jsonArray.orEmpty()

            val books = results.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                parseBook(obj)
            }

            CatalogPage(
                books = books,
                nextPage = if (!nextUrl.isNullOrBlank()) page + 1 else null,
                totalCount = count
            )
        }.getOrElse { err ->
            CatalogPage(error = err.message ?: "Free library timed out — try again")
        }
    }

    private fun parseBook(obj: JsonObject): CatalogBook? {
        val rawId = obj["id"]?.jsonPrimitive?.intOrNull ?: return null
        val title = obj["title"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotBlank() }
            ?: return null

        val authors = obj["authors"]?.jsonArray
            ?.mapNotNull { a ->
                val rawName = a.jsonObject["name"]?.jsonPrimitive?.content?.trim()
                if (rawName.isNullOrBlank()) null else flipAuthorName(rawName)
            }
            .orEmpty()

        val formats = obj["formats"]?.jsonObject
        val epubUrl = formats?.get("application/epub+zip")?.jsonPrimitive?.content
        val txtUrl = formats?.entries?.firstOrNull { (k, _) ->
            k.startsWith("text/plain") && !k.contains("iso-8859")
        }?.value?.jsonPrimitive?.content
            ?: formats?.entries?.firstOrNull { (k, _) -> k.startsWith("text/plain") }?.value?.jsonPrimitive?.content
        val coverUrl = formats?.get("image/jpeg")?.jsonPrimitive?.content

        val subjects = obj["subjects"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content.substringBefore(" -- ").trim() }
            ?.distinct()
            ?.take(6)
            .orEmpty()

        val summary = obj["summaries"]?.jsonArray
            ?.firstOrNull()?.jsonPrimitive?.content?.trim()

        val languages = obj["languages"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content }
            .orEmpty()

        val downloadCount = obj["download_count"]?.jsonPrimitive?.intOrNull ?: 0

        if (epubUrl.isNullOrBlank() && txtUrl.isNullOrBlank()) return null

        return CatalogBook(
            id = "gutenberg_$rawId",
            title = title,
            author = authors.joinToString(", ").ifBlank { "Unknown Author" },
            coverUrl = coverUrl,
            summary = summary,
            subjects = subjects,
            languages = languages,
            downloadCount = downloadCount,
            epubUrl = epubUrl,
            txtUrl = txtUrl,
            source = CatalogSource.GUTENDEX
        )
    }

    private fun flipAuthorName(name: String): String {
        val parts = name.split(",")
        return if (parts.size == 2) "${parts[1].trim()} ${parts[0].trim()}" else name
    }

    fun close() {
        client.close()
    }

    companion object {
        private const val BASE_URL = "https://gutendex.com/books/"
    }
}
