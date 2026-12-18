package com.rodrigomontenegro.retrorental.data.metadata

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MetadataCacheStore(context: Context) {
    private val cacheFile = File(context.filesDir, "game_metadata.json")

    suspend fun load(): Map<String, GameMetadata> = withContext(Dispatchers.IO) {
        if (!cacheFile.exists()) return@withContext emptyMap()

        runCatching {
            val root = JSONObject(cacheFile.readText())
            root.keys().asSequence().associateWith { gameId ->
                root.getJSONObject(gameId).toMetadata(gameId)
            }
        }.getOrDefault(emptyMap())
    }

    suspend fun save(metadata: Collection<GameMetadata>) = withContext(Dispatchers.IO) {
        val root = JSONObject()
        metadata.forEach { item ->
            root.put(
                item.gameId,
                JSONObject()
                    .put("provider", item.provider)
                    .putNullable("providerGameId", item.providerGameId)
                    .putNullable("title", item.title)
                    .putNullable("description", item.description)
                    .putNullable("primaryGenre", item.primaryGenre)
                    .putNullable("franchise", item.franchise)
                    .putNullable("developer", item.developer)
                    .putNullable("publisher", item.publisher)
                    .put("releaseYear", item.releaseYear ?: JSONObject.NULL)
                    .putNullable("boxArtUrl", item.boxArtUrl)
                    .put("fetchedAtMillis", item.fetchedAtMillis)
                    .put("complete", item.complete),
            )
        }

        val temporary = File(cacheFile.parentFile, cacheFile.name + ".tmp")
        temporary.writeText(root.toString())
        if (!temporary.renameTo(cacheFile)) {
            cacheFile.writeText(root.toString())
            temporary.delete()
        }
    }

    private fun JSONObject.toMetadata(gameId: String): GameMetadata = GameMetadata(
        gameId = gameId,
        provider = optString("provider", "unknown"),
        providerGameId = optNullableString("providerGameId"),
        title = optNullableString("title"),
        description = optNullableString("description"),
        primaryGenre = optNullableString("primaryGenre"),
        franchise = optNullableString("franchise"),
        developer = optNullableString("developer"),
        publisher = optNullableString("publisher"),
        releaseYear = if (isNull("releaseYear")) null else optInt("releaseYear"),
        boxArtUrl = optNullableString("boxArtUrl"),
        fetchedAtMillis = optLong("fetchedAtMillis"),
        complete = optBoolean("complete"),
    )

    private fun JSONObject.putNullable(key: String, value: String?): JSONObject =
        put(key, value ?: JSONObject.NULL)

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)
}
