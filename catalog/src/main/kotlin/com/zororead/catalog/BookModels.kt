package com.zororead.catalog

import kotlinx.serialization.Serializable

@Serializable
enum class BookFormat { EPUB, PDF, TXT }

@Serializable
enum class CatalogSource { LOCAL, GUTENDEX, OPEN_LIBRARY }

@Serializable
data class CatalogBook(
    val id: String,
    val title: String,
    val author: String,
    val coverUrl: String? = null,
    val summary: String? = null,
    val subjects: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val downloadCount: Int = 0,
    val epubUrl: String? = null,
    val txtUrl: String? = null,
    val source: CatalogSource = CatalogSource.GUTENDEX,
    val publishYear: Int? = null
) {
    val bestDownloadUrl: String?
        get() = epubUrl ?: txtUrl

    val bestFormat: BookFormat
        get() = if (epubUrl != null) BookFormat.EPUB else BookFormat.TXT

    val chatRoomId: String
        get() {
            val slug = "$title-$author"
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(40)
            return "${source.name.lowercase()}-${slug.ifBlank { id }}"
        }
}

@Serializable
data class CatalogPage(
    val books: List<CatalogBook> = emptyList(),
    val nextPage: Int? = null,
    val totalCount: Int = 0,
    val error: String? = null
)
