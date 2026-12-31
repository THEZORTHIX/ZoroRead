package com.zororead.app.data.chat

import com.zororead.app.data.db.ChatMessageEntity
import com.zororead.app.data.db.ChatRoomEntity
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URLEncoder

@Serializable
data class SbRoomRow(
    val id: String,
    val title: String,
    @SerialName("is_private") val isPrivate: Boolean = false,
    @SerialName("invite_code") val inviteCode: String? = null,
    @SerialName("is_ephemeral") val isEphemeral: Boolean = false,
    @SerialName("host_name") val hostName: String = "Reader",
    @SerialName("host_device_id") val hostDeviceId: String = "",
    @SerialName("book_id") val bookId: String? = null,
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis(),
    @SerialName("closed_at") val closedAt: Long? = null
)

@Serializable
data class SbMessageRow(
    val id: String,
    @SerialName("room_id") val roomId: String,
    @SerialName("room_title") val roomTitle: String,
    val author: String,
    val text: String,
    @SerialName("is_spoiler") val isSpoiler: Boolean = false,
    @SerialName("is_system_event") val isSystemEvent: Boolean = false,
    @SerialName("reply_to_id") val replyToId: String? = null,
    @SerialName("reply_preview") val replyPreview: String? = null,
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class SbReportRow(
    @SerialName("room_id") val roomId: String,
    @SerialName("message_id") val messageId: String,
    val reason: String = "user_report",
    val reporter: String = "Reader"
)

data class ChatConnectionStatus(
    val connected: Boolean = false,
    val isLiveMode: Boolean = false,
    val activeRoomId: String? = null,
    val statusText: String = "Local mode (add Supabase keys to go live)"
)

/**
 * Lightweight Supabase REST client for ZoroRead inbuilt book chat rooms.
 * Zero heavy SDK overhead; dev sees/moderates every message directly in Supabase Dashboard.
 */
class SupabaseChatClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 8_000
            requestTimeoutMillis = 12_000
        }
    }

    private val _status = MutableStateFlow(ChatConnectionStatus())
    val status: StateFlow<ChatConnectionStatus> = _status.asStateFlow()

    fun setLocalStatus(roomId: String?) {
        _status.value = ChatConnectionStatus(
            connected = false,
            isLiveMode = false,
            activeRoomId = roomId,
            statusText = "Local mode — add Supabase keys in Settings for live chat"
        )
    }

    fun setLiveStatus(roomId: String, connected: Boolean, text: String) {
        _status.value = ChatConnectionStatus(
            connected = connected,
            isLiveMode = true,
            activeRoomId = roomId,
            statusText = text
        )
    }

    private fun io.ktor.client.request.HttpRequestBuilder.supabaseAuth(anonKey: String) {
        header("apikey", anonKey)
        if (!anonKey.startsWith("sb_publishable_")) {
            header("Authorization", "Bearer $anonKey")
        }
    }

    suspend fun upsertRoom(baseUrl: String, anonKey: String, room: ChatRoomEntity): Boolean {
        return runCatching {
            val row = SbRoomRow(
                id = room.roomId,
                title = room.title,
                isPrivate = room.isPrivate,
                inviteCode = room.inviteCode,
                isEphemeral = room.isEphemeral,
                hostName = room.hostName,
                hostDeviceId = room.hostDeviceId,
                bookId = room.bookId,
                createdAt = room.createdAt
            )
            val resp = client.post("$baseUrl/rest/v1/chat_rooms") {
                supabaseAuth(anonKey)
                header("Prefer", "return=minimal")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(row))
            }
            // 201 = created new room, 409 = room already exists (both mean ready for messages!)
            resp.status.value in 200..299 || resp.status.value == 409
        }.getOrDefault(false)
    }

    suspend fun fetchPublicRooms(baseUrl: String, anonKey: String): List<ChatRoomEntity> {
        return runCatching {
            val text = client.get("$baseUrl/rest/v1/chat_rooms?is_private=eq.false&closed_at=is.null&order=created_at.desc&limit=40") {
                supabaseAuth(anonKey)
            }.bodyAsText()
            json.decodeFromString<List<SbRoomRow>>(text).map {
                ChatRoomEntity(
                    roomId = it.id,
                    title = it.title,
                    isPrivate = it.isPrivate,
                    inviteCode = it.inviteCode,
                    isEphemeral = it.isEphemeral,
                    isHost = false,
                    hostName = it.hostName,
                    hostDeviceId = it.hostDeviceId,
                    bookId = it.bookId,
                    createdAt = it.createdAt
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun findRoomByInviteCode(baseUrl: String, anonKey: String, code: String): ChatRoomEntity? {
        val clean = code.trim().uppercase()
        if (clean.isEmpty()) return null
        return runCatching {
            val enc = URLEncoder.encode(clean, "UTF-8")
            val text = client.get("$baseUrl/rest/v1/chat_rooms?invite_code=eq.$enc&closed_at=is.null&limit=1") {
                supabaseAuth(anonKey)
            }.bodyAsText()
            json.decodeFromString<List<SbRoomRow>>(text).firstOrNull()?.let {
                ChatRoomEntity(
                    roomId = it.id,
                    title = it.title,
                    isPrivate = it.isPrivate,
                    inviteCode = it.inviteCode,
                    isEphemeral = it.isEphemeral,
                    isHost = false,
                    hostName = it.hostName,
                    hostDeviceId = it.hostDeviceId,
                    bookId = it.bookId,
                    createdAt = it.createdAt
                )
            }
        }.getOrNull()
    }

    suspend fun fetchMessages(baseUrl: String, anonKey: String, roomId: String, limit: Int = 200): Result<List<ChatMessageEntity>> {
        return runCatching {
            val enc = URLEncoder.encode(roomId, "UTF-8")
            val resp = client.get("$baseUrl/rest/v1/chat_messages?room_id=eq.$enc&order=created_at.asc&limit=$limit") {
                supabaseAuth(anonKey)
            }
            if (resp.status.value !in 200..299) {
                error("HTTP ${resp.status.value}")
            }
            val rows = json.decodeFromString<List<SbMessageRow>>(resp.bodyAsText())
            rows.map { r ->
                ChatMessageEntity(
                    id = r.id,
                    roomId = r.roomId,
                    roomTitle = r.roomTitle,
                    author = r.author,
                    text = r.text,
                    isSpoiler = r.isSpoiler,
                    isSystemEvent = r.isSystemEvent,
                    replyToId = r.replyToId,
                    replyPreview = r.replyPreview,
                    createdAt = r.createdAt,
                    isLocalOnly = false
                )
            }
        }
    }

    suspend fun fetchRecentMessagesSince(
        baseUrl: String,
        anonKey: String,
        sinceMs: Long,
        limit: Int = 40
    ): Result<List<ChatMessageEntity>> {
        return runCatching {
            val resp = client.get("$baseUrl/rest/v1/chat_messages?created_at=gt.$sinceMs&is_system_event=eq.false&order=created_at.desc&limit=$limit") {
                supabaseAuth(anonKey)
            }
            if (resp.status.value !in 200..299) {
                error("HTTP ${resp.status.value}")
            }
            val rows = json.decodeFromString<List<SbMessageRow>>(resp.bodyAsText())
            rows.map { r ->
                ChatMessageEntity(
                    id = r.id,
                    roomId = r.roomId,
                    roomTitle = r.roomTitle,
                    author = r.author,
                    text = r.text,
                    isSpoiler = r.isSpoiler,
                    isSystemEvent = r.isSystemEvent,
                    replyToId = r.replyToId,
                    replyPreview = r.replyPreview,
                    createdAt = r.createdAt,
                    isLocalOnly = false
                )
            }
        }
    }

    suspend fun sendMessage(baseUrl: String, anonKey: String, msg: ChatMessageEntity): Result<Unit> {
        return runCatching {
            val row = SbMessageRow(
                id = msg.id,
                roomId = msg.roomId,
                roomTitle = msg.roomTitle,
                author = msg.author,
                text = msg.text,
                isSpoiler = msg.isSpoiler,
                isSystemEvent = msg.isSystemEvent,
                replyToId = msg.replyToId,
                replyPreview = msg.replyPreview,
                createdAt = msg.createdAt
            )
            val resp = client.post("$baseUrl/rest/v1/chat_messages") {
                supabaseAuth(anonKey)
                header("Prefer", "return=minimal")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(row))
            }
            if (resp.status.value !in 200..299) {
                error("HTTP ${resp.status.value}: ${resp.bodyAsText().take(120)}")
            }
        }
    }

    suspend fun deleteEphemeralRoom(baseUrl: String, anonKey: String, roomId: String): Boolean {
        return runCatching {
            val enc = URLEncoder.encode(roomId, "UTF-8")
            val resp = client.delete("$baseUrl/rest/v1/chat_rooms?id=eq.$enc") {
                supabaseAuth(anonKey)
            }
            resp.status.value in 200..299
        }.getOrDefault(false)
    }

    suspend fun isBanned(baseUrl: String, anonKey: String, deviceId: String): Boolean {
        val enc = URLEncoder.encode(deviceId, "UTF-8")
        return runCatching {
            val resp = client.get("$baseUrl/rest/v1/banned_users?device_id=eq.$enc&select=device_id&limit=1") {
                supabaseAuth(anonKey)
            }
            if (resp.status.value !in 200..299) false
            else resp.bodyAsText().contains(deviceId)
        }.getOrDefault(false)
    }

    suspend fun reportMessage(baseUrl: String, anonKey: String, roomId: String, messageId: String, reason: String, reporter: String): Boolean {
        return runCatching {
            val row = SbReportRow(roomId = roomId, messageId = messageId, reason = reason, reporter = reporter)
            val resp = client.post("$baseUrl/rest/v1/chat_reports") {
                supabaseAuth(anonKey)
                header("Prefer", "return=minimal")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(row))
            }
            resp.status.value in 200..299
        }.getOrDefault(false)
    }
}
