package com.zororead.app.data.transfer

import android.content.Context
import com.zororead.app.data.db.BookEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class BookTransferRow(
    val id: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("sender_handle") val senderHandle: String,
    @SerialName("sender_name") val senderName: String,
    @SerialName("recipient_handle") val recipientHandle: String,
    val title: String,
    val author: String = "Shared Book",
    val format: String = "PDF",
    @SerialName("storage_path") val storagePath: String,
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis()
)

/**
 * Temporary server PDF/EPUB drop backed by Supabase Storage bucket "book-drops".
 * Sender uploads -> Recipient downloads into offline shelf -> File & metadata row
 * are immediately deleted from the server.
 */
class BookTransferClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private fun Request.Builder.sbAuth(key: String): Request.Builder {
        header("apikey", key)
        if (!key.startsWith("sb_publishable_")) {
            header("Authorization", "Bearer $key")
        }
        return this
    }

    suspend fun uploadBookDrop(
        baseUrl: String,
        anonKey: String,
        book: BookEntity,
        senderId: String,
        senderHandle: String,
        senderName: String,
        recipientHandle: String
    ): Result<BookTransferRow> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(book.filePath)
            require(file.exists() && file.length() > 0L) { "Book file not found on device" }
            require(file.length() <= MAX_DROP_BYTES) {
                "File is too large for temporary drop (max 25 MB)"
            }
            val cleanRecipient = recipientHandle.trim().lowercase().removePrefix("@")
            require(cleanRecipient.length >= 2) { "Enter the friend's @handle" }

            val transferId = UUID.randomUUID().toString()
            val ext = book.format.lowercase().takeIf { it in setOf("pdf", "epub", "txt") } ?: "pdf"
            val storagePath = "$transferId.$ext"
            val mime = when (ext) {
                "pdf" -> "application/pdf"
                "epub" -> "application/epub+zip"
                else -> "text/plain"
            }

            // 1) Upload file bytes to temporary Supabase Storage bucket
            val uploadReq = Request.Builder()
                .url("$baseUrl/storage/v1/object/$BUCKET/$storagePath")
                .sbAuth(anonKey)
                .header("x-upsert", "true")
                .post(file.asRequestBody(mime.toMediaType()))
                .build()

            client.newCall(uploadReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Upload failed (HTTP ${resp.code}): make sure you ran v09_transfers_schema.sql in Supabase")
                }
            }

            // 2) Insert transfer metadata addressed to recipient_handle
            val row = BookTransferRow(
                id = transferId,
                senderId = senderId,
                senderHandle = senderHandle,
                senderName = senderName,
                recipientHandle = cleanRecipient,
                title = book.title,
                author = book.author,
                format = book.format.uppercase(),
                storagePath = storagePath,
                sizeBytes = file.length()
            )
            val metaReq = Request.Builder()
                .url("$baseUrl/rest/v1/book_transfers")
                .sbAuth(anonKey)
                .header("Prefer", "return=minimal")
                .post(json.encodeToString(row).toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(metaReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    // Roll back storage upload if metadata insert fails
                    deleteServerDrop(baseUrl, anonKey, row)
                    error("Could not notify @$cleanRecipient (HTTP ${resp.code})")
                }
            }
            row
        }
    }

    suspend fun fetchIncoming(
        baseUrl: String,
        anonKey: String,
        myHandle: String
    ): List<BookTransferRow> = withContext(Dispatchers.IO) {
        val clean = myHandle.trim().lowercase().removePrefix("@")
        if (clean.isEmpty()) return@withContext emptyList()
        runCatching {
            val enc = URLEncoder.encode(clean, "UTF-8")
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/book_transfers?recipient_handle=eq.$enc&order=created_at.desc&limit=20")
                .sbAuth(anonKey)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) emptyList()
                else json.decodeFromString<List<BookTransferRow>>(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Downloads the shared book into offline storage and immediately deletes BOTH
     * the storage file AND database row from the server.
     */
    suspend fun downloadAndAutoDelete(
        context: Context,
        baseUrl: String,
        anonKey: String,
        transfer: BookTransferRow,
        onProgress: (Float) -> Unit
    ): Result<BookEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            val ext = transfer.format.lowercase().takeIf { it in setOf("pdf", "epub", "txt") } ?: "pdf"
            val localId = "drop_${transfer.id.take(12)}"
            val destFile = File(booksDir, "$localId.$ext")

            val dlReq = Request.Builder()
                .url("$baseUrl/storage/v1/object/$BUCKET/${transfer.storagePath}")
                .sbAuth(anonKey)
                .get()
                .build()

            client.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("File is no longer on the server (HTTP ${resp.code})")
                }
                val body = resp.body ?: error("Empty transfer")
                val total = body.contentLength().takeIf { it > 0L } ?: transfer.sizeBytes
                var done = 0L
                val buf = ByteArray(16 * 1024)
                destFile.outputStream().use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            out.write(buf, 0, r)
                            done += r
                            if (total > 0L) onProgress((done.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }

            if (!destFile.exists() || destFile.length() == 0L) {
                error("Downloaded file was empty")
            }

            // Immediately auto-delete from Supabase Storage + table!
            deleteServerDrop(baseUrl, anonKey, transfer)

            val slug = "${transfer.title}-${transfer.author}"
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(40)

            BookEntity(
                id = localId,
                title = transfer.title,
                author = "${transfer.author} (from @${transfer.senderHandle})",
                filePath = destFile.absolutePath,
                format = transfer.format.uppercase(),
                source = "LOCAL",
                chatRoomId = "book-${slug.ifBlank { localId }}"
            )
        }
    }

    private fun deleteServerDrop(baseUrl: String, anonKey: String, transfer: BookTransferRow) {
        runCatching {
            val delFileReq = Request.Builder()
                .url("$baseUrl/storage/v1/object/$BUCKET/${transfer.storagePath}")
                .sbAuth(anonKey)
                .delete()
                .build()
            client.newCall(delFileReq).execute().close()
        }
        runCatching {
            val enc = URLEncoder.encode(transfer.id, "UTF-8")
            val delRowReq = Request.Builder()
                .url("$baseUrl/rest/v1/book_transfers?id=eq.$enc")
                .sbAuth(anonKey)
                .delete()
                .build()
            client.newCall(delRowReq).execute().close()
        }
    }

    companion object {
        private const val BUCKET = "book-drops"
        const val MAX_DROP_BYTES = 25L * 1024L * 1024L // 25 MB
    }
}
