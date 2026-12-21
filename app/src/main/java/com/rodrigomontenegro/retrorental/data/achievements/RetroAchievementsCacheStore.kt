package com.rodrigomontenegro.retrorental.data.achievements

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class RetroAchievementsCacheStore(context: Context) {
    private val cacheFile = File(context.filesDir, "retroachievements_dashboard.json")

    suspend fun load(): RetroAchievementsDashboard? = withContext(Dispatchers.IO) {
        if (!cacheFile.exists()) return@withContext null
        runCatching { JSONObject(cacheFile.readText()).toDashboard() }.getOrNull()
    }

    suspend fun save(dashboard: RetroAchievementsDashboard) = withContext(Dispatchers.IO) {
        val profile = dashboard.profile
        val root = JSONObject()
            .put("fetchedAtMillis", dashboard.fetchedAtMillis)
            .put(
                "profile",
                JSONObject()
                    .put("username", profile.username)
                    .putNullable("ulid", profile.ulid)
                    .put("totalPoints", profile.totalPoints)
                    .put("totalSoftcorePoints", profile.totalSoftcorePoints)
                    .putNullable("motto", profile.motto)
                    .putNullable("avatarUrl", profile.avatarUrl)
                    .putNullable("richPresence", profile.richPresence),
            )
            .put(
                "recentGames",
                JSONArray().apply {
                    dashboard.recentGames.forEach { game ->
                        put(
                            JSONObject()
                                .put("gameId", game.gameId)
                                .put("title", game.title)
                                .put("consoleName", game.consoleName)
                                .putNullable("imageUrl", game.imageUrl)
                                .putNullable("lastPlayed", game.lastPlayed)
                                .put("achievementsWon", game.achievementsWon)
                                .put("achievementsTotal", game.achievementsTotal)
                                .put("hardcoreWon", game.hardcoreWon),
                        )
                    }
                },
            )
            .put(
                "recentUnlocks",
                JSONArray().apply {
                    dashboard.recentUnlocks.forEach { unlock ->
                        put(
                            JSONObject()
                                .put("achievementId", unlock.achievementId)
                                .put("title", unlock.title)
                                .put("description", unlock.description)
                                .put("gameTitle", unlock.gameTitle)
                                .put("consoleName", unlock.consoleName)
                                .putNullable("badgeUrl", unlock.badgeUrl)
                                .put("points", unlock.points)
                                .putNullable("earnedAt", unlock.earnedAt)
                                .put("hardcore", unlock.hardcore),
                        )
                    }
                },
            )

        val temporary = File(cacheFile.parentFile, cacheFile.name + ".tmp")
        temporary.writeText(root.toString())
        if (!temporary.renameTo(cacheFile)) {
            cacheFile.writeText(root.toString())
            temporary.delete()
        }
    }

    fun clear() {
        cacheFile.delete()
    }

    private fun JSONObject.toDashboard(): RetroAchievementsDashboard {
        val profileJson = getJSONObject("profile")
        val gamesJson = optJSONArray("recentGames") ?: JSONArray()
        val unlocksJson = optJSONArray("recentUnlocks") ?: JSONArray()
        return RetroAchievementsDashboard(
            profile = RetroAchievementsProfile(
                username = profileJson.getString("username"),
                ulid = profileJson.optNullableString("ulid"),
                totalPoints = profileJson.optInt("totalPoints"),
                totalSoftcorePoints = profileJson.optInt("totalSoftcorePoints"),
                motto = profileJson.optNullableString("motto"),
                avatarUrl = profileJson.optNullableString("avatarUrl"),
                richPresence = profileJson.optNullableString("richPresence"),
            ),
            recentGames = List(gamesJson.length()) { index ->
                val game = gamesJson.getJSONObject(index)
                RetroAchievementsRecentGame(
                    gameId = game.optInt("gameId"),
                    title = game.optString("title"),
                    consoleName = game.optString("consoleName"),
                    imageUrl = game.optNullableString("imageUrl"),
                    lastPlayed = game.optNullableString("lastPlayed"),
                    achievementsWon = game.optInt("achievementsWon"),
                    achievementsTotal = game.optInt("achievementsTotal"),
                    hardcoreWon = game.optInt("hardcoreWon"),
                )
            },
            recentUnlocks = List(unlocksJson.length()) { index ->
                val unlock = unlocksJson.getJSONObject(index)
                RetroAchievementsRecentUnlock(
                    achievementId = unlock.optInt("achievementId"),
                    title = unlock.optString("title"),
                    description = unlock.optString("description"),
                    gameTitle = unlock.optString("gameTitle"),
                    consoleName = unlock.optString("consoleName"),
                    badgeUrl = unlock.optNullableString("badgeUrl"),
                    points = unlock.optInt("points"),
                    earnedAt = unlock.optNullableString("earnedAt"),
                    hardcore = unlock.optBoolean("hardcore"),
                )
            },
            fetchedAtMillis = optLong("fetchedAtMillis"),
        )
    }

    private fun JSONObject.putNullable(key: String, value: String?): JSONObject =
        put(key, value ?: JSONObject.NULL)

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)
}
