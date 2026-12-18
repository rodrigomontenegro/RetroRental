package com.rodrigomontenegro.retrorental.data.achievements

import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class RetroAchievementsClient {
    suspend fun profile(
        credentials: RetroAchievementsCredentials,
    ): Result<RetroAchievementsProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val username = URLEncoder.encode(credentials.username, Charsets.UTF_8.name())
            val apiKey = URLEncoder.encode(credentials.apiKey, Charsets.UTF_8.name())
            val url = URI(
                "https://retroachievements.org/API/API_GetUserProfile.php" +
                    "?u=" + username + "&y=" + apiKey,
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
                val stream = if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                check(responseCode in 200..299) {
                    "RetroAchievements respondió con código " + responseCode
                }
                val json = JSONObject(body)
                val returnedUser = json.optString("User")
                check(returnedUser.isNotBlank()) {
                    json.optString("Error", "No se pudo validar la cuenta")
                }

                RetroAchievementsProfile(
                    username = returnedUser,
                    ulid = json.optString("ULID").takeIf { it.isNotBlank() },
                    totalPoints = json.optInt("TotalPoints"),
                    totalSoftcorePoints = json.optInt("TotalSoftcorePoints"),
                    motto = json.optString("Motto").takeIf { it.isNotBlank() },
                )
            } finally {
                connection.disconnect()
            }
        }
    }
}
