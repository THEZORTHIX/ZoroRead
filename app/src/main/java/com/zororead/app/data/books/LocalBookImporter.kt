package com.zororead.app.data.books

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.zororead.app.data.db.BookEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copies user-selected PDF, EPUB, or TXT files into app-private storage
 * so they remain permanently readable offline without losing URI permissions.
 */
object LocalBookImporter {

    suspend fun importUri(context: Context, uri: Uri): Result<BookEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            val coversDir = File(context.filesDir, "covers").apply { mkdirs() }

            val displayName = resolveDisplayName(context, uri) ?: "Imported Book"
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            val ext = displayName.substringAfterLast(".", "").lowercase()

            val format = when {
                ext == "pdf" || mime.contains("pdf") -> "PDF"
                ext == "epub" || mime.contains("epub") -> "EPUB"
                else -> "TXT"
            }

            val id = "local_${UUID.randomUUID().toString().take(12)}"
            val destFile = File(booksDir, "$id.${format.lowercase()}")

            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Could not read selected file")

            if (!destFile.exists() || destFile.length() == 0L) {
                error("Selected file is empty")
            }

            var title = displayName.substringBeforeLast(".").replace("_", " ").trim().ifBlank { "Untitled Book" }
            var author = "Local Library"
            var coverPath: String? = null

            if (format == "EPUB") {
                val meta = EpubParser.parseMetadata(destFile)
                meta.title?.let { title = it }
                meta.author?.let { author = it }
                meta.coverBytes?.let { bytes ->
                    val coverFile = File(coversDir, "$id.${meta.coverExt}")
                    coverFile.writeBytes(bytes)
                    coverPath = coverFile.absolutePath
                }
            }

            val slug = "$title-$author"
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(40)

            BookEntity(
                id = id,
                title = title,
                author = author,
                coverPathOrUrl = coverPath,
                filePath = destFile.absolutePath,
                format = format,
                source = "LOCAL",
                chatRoomId = "book-${slug.ifBlank { id }}"
            )
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
