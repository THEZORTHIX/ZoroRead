package com.zororead.app.data.social

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URLEncoder

@Serializable
data class UserProfileRow(
    @SerialName("device_id") val deviceId: String,
    val handle: String,
    @SerialName("display_name") val displayName: String,
    val bio: String = "",
    @SerialName("is_private") val isPrivate: Boolean = true,
    @SerialName("currently_reading") val currentlyReading: String? = null,
    @SerialName("reading_progress") val readingProgress: Int = 0,
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class FollowRow(
    val id: String,
    @SerialName("follower_id") val followerId: String,
    @SerialName("follower_handle") val followerHandle: String,
    @SerialName("follower_name") val followerName: String,
    @SerialName("target_id") val targetId: String,
    @SerialName("target_handle") val targetHandle: String,
    @SerialName("target_name") val targetName: String,
    val status: String, // "pending" or "accepted"
    @SerialName("created_at") val createdAt: Long = System.currentTimeMillis()
)

@Serializable
private data class FollowStatusPatch(val status: String)

@Serializable
data class CloudBackupRow(
    @SerialName("device_id") val deviceId: String,
    val handle: String,
    @SerialName("backup_json") val backupJson: String,
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Instagram-style profiles, follow requests, following graph & cloud status backup
 * powered by the same inbuilt Supabase project.
 */
class SupabaseSocialClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 8_000
            requestTimeoutMillis = 12_000
        }
    }

    private fun HttpRequestBuilder.auth(key: String) {
        header("apikey", key)
        if (!key.startsWith("sb_publishable_")) {
            header("Authorization", "Bearer $key")
        }
    }

    suspend fun upsertProfile(baseUrl: String, key: String, profile: UserProfileRow): Result<Unit> = runCatching {
        val resp = client.post("$baseUrl/rest/v1/user_profiles?on_conflict=device_id") {
            auth(key)
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(profile))
        }
        if (resp.status.value !in 200..299) {
            error("HTTP ${resp.status.value}: ${resp.bodyAsText().take(120)}")
        }
    }

    suspend fun searchProfiles(baseUrl: String, key: String, query: String): List<UserProfileRow> {
        val q = query.trim().removePrefix("@")
        val url = if (q.isEmpty()) {
            "$baseUrl/rest/v1/user_profiles?order=updated_at.desc&limit=30"
        } else {
            val enc = URLEncoder.encode("*$q*", "UTF-8")
            "$baseUrl/rest/v1/user_profiles?or=(handle.ilike.$enc,display_name.ilike.$enc)&order=updated_at.desc&limit=30"
        }
        return runCatching {
            val text = client.get(url) { auth(key) }.bodyAsText()
            json.decodeFromString<List<UserProfileRow>>(text)
        }.getOrDefault(emptyList())
    }

    suspend fun getProfileByName(baseUrl: String, key: String, displayName: String): UserProfileRow? {
        val enc = URLEncoder.encode(displayName.trim(), "UTF-8")
        return runCatching {
            val text = client.get("$baseUrl/rest/v1/user_profiles?display_name=ilike.$enc&limit=1") {
                auth(key)
            }.bodyAsText()
            json.decodeFromString<List<UserProfileRow>>(text).firstOrNull()
        }.getOrNull()
    }

    suspend fun fetchIncomingRequests(baseUrl: String, key: String, myDeviceId: String): List<FollowRow> {
        val enc = URLEncoder.encode(myDeviceId, "UTF-8")
        return runCatching {
            val text = client.get("$baseUrl/rest/v1/follows?target_id=eq.$enc&status=eq.pending&order=created_at.desc") {
                auth(key)
            }.bodyAsText()
            json.decodeFromString<List<FollowRow>>(text)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchFollowers(baseUrl: String, key: String, deviceId: String): List<FollowRow> {
        val enc = URLEncoder.encode(deviceId, "UTF-8")
        return runCatching {
            val text = client.get("$baseUrl/rest/v1/follows?target_id=eq.$enc&status=eq.accepted&order=created_at.desc") {
                auth(key)
            }.bodyAsText()
            json.decodeFromString<List<FollowRow>>(text)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchFollowing(baseUrl: String, key: String, deviceId: String): List<FollowRow> {
        val enc = URLEncoder.encode(deviceId, "UTF-8")
        return runCatching {
            val text = client.get("$baseUrl/rest/v1/follows?follower_id=eq.$enc&order=created_at.desc") {
                auth(key)
            }.bodyAsText()
            json.decodeFromString<List<FollowRow>>(text)
        }.getOrDefault(emptyList())
    }

    suspend fun sendFollow(baseUrl: String, key: String, me: UserProfileRow, target: UserProfileRow): Result<String> = runCatching {
        val status = if (target.isPrivate) "pending" else "accepted"
        val row = FollowRow(
            id = "${me.deviceId}::${target.deviceId}",
            followerId = me.deviceId,
            followerHandle = me.handle,
            followerName = me.displayName,
            targetId = target.deviceId,
            targetHandle = target.handle,
            targetName = target.displayName,
            status = status
        )
        val resp = client.post("$baseUrl/rest/v1/follows?on_conflict=id") {
            auth(key)
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(row))
        }
        if (resp.status.value !in 200..299) {
            error("HTTP ${resp.status.value}")
        }
        status
    }

    suspend fun acceptRequest(baseUrl: String, key: String, followId: String): Result<Unit> = runCatching {
        val enc = URLEncoder.encode(followId, "UTF-8")
        val resp = client.patch("$baseUrl/rest/v1/follows?id=eq.$enc") {
            auth(key)
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(FollowStatusPatch("accepted")))
        }
        if (resp.status.value !in 200..299) {
            error("HTTP ${resp.status.value}")
        }
    }

    suspend fun removeFollow(baseUrl: String, key: String, followId: String): Result<Unit> = runCatching {
        val enc = URLEncoder.encode(followId, "UTF-8")
        val resp = client.delete("$baseUrl/rest/v1/follows?id=eq.$enc") {
            auth(key)
        }
        if (resp.status.value !in 200..299) {
            error("HTTP ${resp.status.value}")
        }
    }

    suspend fun pushCloudBackup(baseUrl: String, key: String, row: CloudBackupRow): Result<Unit> = runCatching {
        val resp = client.post("$baseUrl/rest/v1/user_backups?on_conflict=device_id") {
            auth(key)
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(row))
        }
        if (resp.status.value !in 200..299) {
            error("HTTP ${resp.status.value}: ${resp.bodyAsText().take(120)}")
        }
    }

    suspend fun pullCloudBackupByHandle(baseUrl: String, key: String, handle: String): Result<CloudBackupRow?> = runCatching {
        val clean = handle.trim().lowercase().removePrefix("@")
        val enc = URLEncoder.encode(clean, "UTF-8")
        val resp = client.get("$baseUrl/rest/v1/user_backups?handle=eq.$enc&limit=1") { auth(key) }
        if (resp.status.value !in 200..299) {
            error("HTTP ${resp.status.value}")
        }
        json.decodeFromString<List<CloudBackupRow>>(resp.bodyAsText()).firstOrNull()
    }
}
