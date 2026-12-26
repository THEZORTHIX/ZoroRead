package com.zororead.app.data.auth

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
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
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class AuthSessionState(
    val isSignedIn: Boolean = false,
    val userId: String? = null,
    val email: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null
)

@Serializable
private data class EmailPasswordBody(val email: String, val password: String)

@Serializable
private data class RefreshBody(@SerialName("refresh_token") val refreshToken: String)

/**
 * Lightweight Supabase Auth client (Email + Password) with persistent session.
 * Reading local & free books never requires signing in; auth secures profiles,
 * follow requests, and private cloud backups.
 */
class SupabaseAuthClient(context: Context) {
    private val prefs = context.getSharedPreferences("zororead_auth", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 8_000
            requestTimeoutMillis = 12_000
        }
    }

    private val _session = MutableStateFlow(loadSession())
    val session: StateFlow<AuthSessionState> = _session.asStateFlow()

    private fun loadSession(): AuthSessionState {
        val token = prefs.getString("access_token", null)
        val uid = prefs.getString("user_id", null)
        val email = prefs.getString("email", null)
        val refresh = prefs.getString("refresh_token", null)
        return AuthSessionState(
            isSignedIn = !token.isNullOrBlank() && !uid.isNullOrBlank(),
            userId = uid,
            email = email,
            accessToken = token,
            refreshToken = refresh
        )
    }

    private fun persist(uid: String, email: String, accessToken: String, refreshToken: String?) {
        prefs.edit()
            .putString("user_id", uid)
            .putString("email", email)
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .apply()
        _session.value = AuthSessionState(
            isSignedIn = true,
            userId = uid,
            email = email,
            accessToken = accessToken,
            refreshToken = refreshToken
        )
    }

    suspend fun signUp(baseUrl: String, publishableKey: String, email: String, password: String): Result<String> {
        return runCatching {
            val resp = client.post("$baseUrl/auth/v1/signup") {
                header("apikey", publishableKey)
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(EmailPasswordBody(email.trim(), password)))
            }
            val body = resp.bodyAsText()
            if (resp.status.value !in 200..299) {
                val msg = runCatching {
                    val obj = json.parseToJsonElement(body).jsonObject
                    obj["msg"]?.jsonPrimitive?.content
                        ?: obj["error_description"]?.jsonPrimitive?.content
                        ?: obj["message"]?.jsonPrimitive?.content
                }.getOrNull()
                error(msg ?: "Sign up failed (HTTP ${resp.status.value})")
            }
            val obj = json.parseToJsonElement(body).jsonObject
            val access = obj["access_token"]?.jsonPrimitive?.content
            val refresh = obj["refresh_token"]?.jsonPrimitive?.content
            val uid = obj["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content
                ?: obj["id"]?.jsonPrimitive?.content
            if (!access.isNullOrBlank() && !uid.isNullOrBlank()) {
                persist(uid, email.trim(), access, refresh)
                "Signed in as ${email.trim()}"
            } else {
                "Account created! Check your email to confirm, then sign in."
            }
        }
    }

    suspend fun signIn(baseUrl: String, publishableKey: String, email: String, password: String): Result<Unit> {
        return runCatching {
            val resp = client.post("$baseUrl/auth/v1/token?grant_type=password") {
                header("apikey", publishableKey)
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(EmailPasswordBody(email.trim(), password)))
            }
            val body = resp.bodyAsText()
            if (resp.status.value !in 200..299) {
                val msg = runCatching {
                    val obj = json.parseToJsonElement(body).jsonObject
                    obj["error_description"]?.jsonPrimitive?.content
                        ?: obj["msg"]?.jsonPrimitive?.content
                }.getOrNull()
                error(msg ?: "Invalid email or password")
            }
            val obj = json.parseToJsonElement(body).jsonObject
            val access = obj["access_token"]?.jsonPrimitive?.content ?: error("Missing session token")
            val refresh = obj["refresh_token"]?.jsonPrimitive?.content
            val uid = obj["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content ?: error("Missing user ID")
            persist(uid, email.trim(), access, refresh)
        }
    }

    suspend fun refreshIfPossible(baseUrl: String, publishableKey: String) {
        val refresh = _session.value.refreshToken ?: return
        runCatching {
            val resp = client.post("$baseUrl/auth/v1/token?grant_type=refresh_token") {
                header("apikey", publishableKey)
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(RefreshBody(refresh)))
            }
            if (resp.status.value in 200..299) {
                val obj = json.parseToJsonElement(resp.bodyAsText()).jsonObject
                val access = obj["access_token"]?.jsonPrimitive?.content ?: return
                val newRefresh = obj["refresh_token"]?.jsonPrimitive?.content ?: refresh
                val uid = obj["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content ?: _session.value.userId ?: return
                val em = obj["user"]?.jsonObject?.get("email")?.jsonPrimitive?.content ?: _session.value.email ?: ""
                persist(uid, em, access, newRefresh)
            }
        }
    }

    fun signOut() {
        prefs.edit().clear().apply()
        _session.value = AuthSessionState()
    }
}
