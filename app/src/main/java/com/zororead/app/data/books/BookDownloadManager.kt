package com.zororead.app.data.books

import android.content.Context
import com.zororead.app.data.db.BookEntity
import com.zororead.catalog.CatalogBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Downloads free catalog books (EPUB/TXT/PDF) from Project Gutenberg or Internet Archive
 * into app-private storage with automatic fallback URLs and live progress reporting.
 */
object BookDownloadManager {

    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun download(
        context: Context,
        book: CatalogBook,
        preferredFormat: String? = null,
        onProgress: (Float) -> Unit
    ): Result<BookEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = buildList {
                when (preferredFormat?.uppercase()) {
                    "PDF" -> {
                        book.pdfUrl?.let { add(it to "PDF") }
                        book.epubUrl?.let { add(it to "EPUB") }
                        book.txtUrl?.let { add(it to "TXT") }
                    }
                    "EPUB" -> {
                        book.epubUrl?.let { add(it to "EPUB") }
                        book.pdfUrl?.let { add(it to "PDF") }
                        book.txtUrl?.let { add(it to "TXT") }
                    }
                    else -> {
                        book.epubUrl?.let { add(it to "EPUB") }
                        book.pdfUrl?.let { add(it to "PDF") }
                        book.txtUrl?.let { add(it to "TXT") }
                    }
                }
            }.distinctBy { it.first }
            if (candidates.isEmpty()) {
                error("No free download available for this edition")
            }

            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            var lastErr: String = "Download failed"

            for ((url, fmt) in candidates) {
                val destFile = File(booksDir, "${book.id}.${fmt.lowercase()}")
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "ZoroRead/0.2 (Android)")
                    .build()

                val ok = runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            lastErr = "HTTP ${resp.code}"
                            return@use false
                        }
                        val body = resp.body ?: return@use false
                        val total = body.contentLength()
                        var downloaded = 0L
                        val buf = ByteArray(16 * 1024)
                        destFile.outputStream().use { out ->
                            body.byteStream().use { input ->
                                while (true) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    out.write(buf, 0, read)
                                    downloaded += read
                                    if (total > 0L) {
                                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }
                        destFile.exists() && destFile.length() > 512L
                    }
                }.onFailure { err ->
                    lastErr = err.message ?: "network error"
                }.getOrDefault(false)

                if (ok) {
                    return@runCatching BookEntity(
                        id = book.id,
                        title = book.title,
                        author = book.author,
                        description = book.summary,
                        coverPathOrUrl = book.coverUrl,
                        filePath = destFile.absolutePath,
                        format = fmt,
                        source = book.source.name,
                        chatRoomId = book.chatRoomId
                    )
                }
            }
            error(lastErr)
        }
    }
}
