package com.rodrigomontenegro.retrorental.data.metadata

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature
import com.rodrigomontenegro.retrorental.data.store.LibraryGame
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MetadataProxyClient(context: Context) {
    private val preferences = context.getSharedPreferences("metadata_access", Context.MODE_PRIVATE)
    private val alias = "retrorental_metadata_v1"
    private val baseUrl = "https://retrorental-metadata-proxy.retrorentalandroid.workers.dev"
    private val identity by lazy {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!store.containsAlias(alias)) {
            KeyPairGenerator.getInstance("RSA", "AndroidKeyStore").apply {
                initialize(
                    KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                        .setKeySize(2048)
                        .setDigests(KeyProperties.DIGEST_SHA256)
                        .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                        .build(),
                )
            }.generateKeyPair()
        }
        store.getCertificate(alias).publicKey.encoded to (store.getKey(alias, null) as PrivateKey)
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    fun installationId(): String =
        encode(MessageDigest.getInstance("SHA-256").digest(identity.first))

    val isConfigured: Boolean
        get() = preferences.contains("grant")

    fun configure(grant: String) {
        val editor = preferences.edit()
        if (grant.isBlank()) editor.clear() else editor.putString("grant", grant.trim())
        editor.apply()
    }

    private fun authorize(connection: HttpURLConnection, body: ByteArray) {
        val timestamp = (System.currentTimeMillis() / 1000).toString()
        val signature = Signature.getInstance("SHA256withRSA").apply {
            initSign(identity.second)
            update("POST /v1/game-metadata\n$timestamp\n".toByteArray())
            update(body)
        }.sign()
        connection.setRequestProperty("Authorization", "Installation " + preferences.getString("grant", null))
        connection.setRequestProperty("X-Public-Key", encode(identity.first))
        connection.setRequestProperty("X-Timestamp", timestamp)
        connection.setRequestProperty("X-Signature", encode(signature))
    }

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
                instanceFollowRedirects = false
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
                val bodyBytes = request.toString().toByteArray()
                authorize(connection, bodyBytes)
                connection.outputStream.use { it.write(bodyBytes) }

                val status = connection.responseCode
                check(status != 401) { "Revisá la autorización de ScreenScraper y la hora del dispositivo" }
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
