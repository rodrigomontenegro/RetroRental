package com.rodrigomontenegro.retrorental.data.achievements

import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class RetroAchievementsClient {
    suspend fun dashboard(
        credentials: RetroAchievementsCredentials,
    ): Result<RetroAchievementsDashboard> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val profile = async { requestProfile(credentials) }
                val games = async { requestRecentGames(credentials) }
                val unlocks = async { requestRecentUnlocks(credentials) }
                RetroAchievementsDashboard(
                    profile = profile.await(),
                    recentGames = games.await(),
                    recentUnlocks = unlocks.await(),
                    fetchedAtMillis = System.currentTimeMillis(),
                )
            }
        }
    }

    suspend fun profile(
        credentials: RetroAchievementsCredentials,
    ): Result<RetroAchievementsProfile> = withContext(Dispatchers.IO) {
        runCatching { requestProfile(credentials) }
    }

    private fun requestProfile(credentials: RetroAchievementsCredentials): RetroAchievementsProfile {
        val json = JSONObject(request(credentials, "API_GetUserProfile.php"))
        val returnedUser = json.optString("User")
        check(returnedUser.isNotBlank()) {
            json.optString("Error", "No se pudo validar la cuenta")
        }
        return RetroAchievementsProfile(
            username = returnedUser,
            ulid = json.optString("ULID").takeIf { it.isNotBlank() },
            totalPoints = json.optInt("TotalPoints"),
            totalSoftcorePoints = json.optInt("TotalSoftcorePoints"),
            motto = json.optString("Motto").takeIf { it.isNotBlank() },
            avatarUrl = absoluteUrl(json.optString("UserPic")),
            richPresence = json.optString("RichPresenceMsg").takeIf { it.isNotBlank() },
        )
    }

    private fun requestRecentGames(
        credentials: RetroAchievementsCredentials,
    ): List<RetroAchievementsRecentGame> {
        val json = JSONArray(request(credentials, "API_GetUserRecentlyPlayedGames.php", "c=5"))
        return List(json.length()) { index ->
            val item = json.getJSONObject(index)
            RetroAchievementsRecentGame(
                gameId = item.optInt("GameID"),
                title = item.optString("Title", "Juego sin título"),
                consoleName = item.optString("ConsoleName", "Consola desconocida"),
                imageUrl = absoluteUrl(
                    item.optString("ImageBoxArt").ifBlank { item.optString("ImageIcon") },
                ),
                lastPlayed = item.optString("LastPlayed").takeIf { it.isNotBlank() },
                achievementsWon = item.optInt("NumAchieved"),
                achievementsTotal = item.optInt(
                    "NumPossibleAchievements",
                    item.optInt("AchievementsTotal"),
                ),
                hardcoreWon = item.optInt("NumAchievedHardcore"),
            )
        }
    }

    private fun requestRecentUnlocks(
        credentials: RetroAchievementsCredentials,
    ): List<RetroAchievementsRecentUnlock> {
        val json = JSONArray(
            request(
                credentials,
                "API_GetUserRecentAchievements.php",
                "m=" + RECENT_ACHIEVEMENTS_MINUTES,
            ),
        )
        return List(minOf(json.length(), 5)) { index ->
            val item = json.getJSONObject(index)
            RetroAchievementsRecentUnlock(
                achievementId = item.optInt("AchievementID"),
                title = item.optString("Title", "Logro"),
                description = item.optString("Description"),
                gameTitle = item.optString("GameTitle", "Juego desconocido"),
                consoleName = item.optString("ConsoleName"),
                badgeUrl = absoluteUrl(item.optString("BadgeURL")),
                points = item.optInt("Points"),
                earnedAt = item.optString("Date").takeIf { it.isNotBlank() },
                hardcore = item.optInt("HardcoreMode") == 1,
            )
        }
    }

    private fun request(
        credentials: RetroAchievementsCredentials,
        endpoint: String,
        extraQuery: String? = null,
    ): String {
        val username = URLEncoder.encode(credentials.username, Charsets.UTF_8.name())
        val apiKey = URLEncoder.encode(credentials.apiKey, Charsets.UTF_8.name())
        val url = URI(
            API_BASE + endpoint + "?u=" + username + "&y=" + apiKey +
                (extraQuery?.let { "&" + it } ?: ""),
        ).toURL()
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "RetroRental/0.1 Android")
        }
        try {
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(responseCode in 200..299) {
                "RetroAchievements respondió con código " + responseCode
            }
            check(body.isNotBlank()) { "RetroAchievements devolvió una respuesta vacía" }
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun absoluteUrl(path: String): String? = path.takeIf { it.isNotBlank() }?.let {
        if (it.startsWith("http://") || it.startsWith("https://")) it else "https://retroachievements.org" + it
    }

    private companion object {
        const val API_BASE = "https://retroachievements.org/API/"
        const val RECENT_ACHIEVEMENTS_MINUTES = 43_200
    }
}
