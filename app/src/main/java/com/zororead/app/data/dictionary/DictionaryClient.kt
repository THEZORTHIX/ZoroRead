package com.zororead.app.data.dictionary

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class DictionaryEntry(
    val word: String,
    val phonetic: String?,
    val partOfSpeech: String?,
    val definition: String,
    val example: String?
)

/**
 * Free no-key English dictionary lookup via dictionaryapi.dev.
 */
class DictionaryClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            connectTimeoutMillis = 6_000
            requestTimeoutMillis = 8_000
        }
    }

    suspend fun define(rawWord: String): Result<DictionaryEntry> = runCatching {
        val word = rawWord.trim()
            .replace(Regex("[^A-Za-z'-]"), "")
            .lowercase()
        require(word.length >= 2) { "Enter a valid word" }

        val resp = client.get("https://api.dictionaryapi.dev/api/v2/entries/en/$word")
        if (resp.status.value !in 200..299) {
            error("No definition found for \"$word\"")
        }
        val arr = json.parseToJsonElement(resp.bodyAsText()).jsonArray
        val first = arr.firstOrNull()?.jsonObject ?: error("No definition found")
        val phonetic = first["phonetic"]?.jsonPrimitive?.content
        val meaning = first["meanings"]?.jsonArray?.firstOrNull()?.jsonObject
        val pos = meaning?.get("partOfSpeech")?.jsonPrimitive?.content
        val defObj = meaning?.get("definitions")?.jsonArray?.firstOrNull()?.jsonObject
        val def = defObj?.get("definition")?.jsonPrimitive?.content ?: error("No definition found")
        val example = defObj["example"]?.jsonPrimitive?.content

        DictionaryEntry(
            word = first["word"]?.jsonPrimitive?.content ?: word,
            phonetic = phonetic,
            partOfSpeech = pos,
            definition = def,
            example = example
        )
    }
}
