package com.rodrigomontenegro.retrorental.data.metadata

import com.rodrigomontenegro.retrorental.BuildConfig
import com.rodrigomontenegro.retrorental.data.store.LibraryGame
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MetadataProxyClient(
    private val baseUrl: String = BuildConfig.METADATA_PROXY_URL,
    private val token: String = BuildConfig.METADATA_PROXY_TOKEN,
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && token.isNotBlank()

    suspend fun fetch(
        game: LibraryGame,
        sha1: String,
    ): Result<GameMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            check(isConfigured) { "El proxy de metadata no está configurado" }
            val connection = (
                URI(baseUrl.trimEnd('/') + "/v1/game-metadata")
                    .toURL()
                    .openConnection() as HttpURLConnection
                ).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer " + token)
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "RetroRental/0.1 Android")
            }

            try {
                val request = JSONObject()
                    .put("platformId", game.platformId)
                    .put("romName", game.preferredRomFileName)
                    .put("romSize", game.preferredRomSize)
                    .put("sha1", sha1)
                connection.outputStream.bufferedWriter().use { it.write(request.toString()) }

                val status = connection.responseCode
                val stream = if (status in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                check(status in 200..299) {
                    runCatching { JSONObject(body).optString("error") }
                        .getOrNull()
                        .takeUnless { it.isNullOrBlank() }
                        ?: "El servidor de metadata respondió con código " + status
                }
                val json = JSONObject(body)
                GameMetadata(
                    gameId = game.id,
                    provider = json.optString("provider", "screenscraper"),
                    providerGameId = json.nullableString("providerGameId"),
                    title = json.nullableString("title"),
                    description = json.nullableString("description"),
                    primaryGenre = json.nullableString("primaryGenre"),
                    franchise = null,
                    developer = json.nullableString("developer"),
                    publisher = json.nullableString("publisher"),
                    releaseYear = if (json.isNull("releaseYear")) null else json.optInt("releaseYear"),
                    boxArtUrl = json.nullableString("boxArtUrl"),
                    fetchedAtMillis = System.currentTimeMillis(),
                    complete = true,
                )
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun JSONObject.nullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}
