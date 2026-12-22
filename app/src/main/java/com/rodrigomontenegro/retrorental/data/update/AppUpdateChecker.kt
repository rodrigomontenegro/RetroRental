package com.rodrigomontenegro.retrorental.data.update

import com.rodrigomontenegro.retrorental.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AppUpdateInfo(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val latestVersion: String? = null,
    val downloadUrl: String? = null,
    val releasePageUrl: String? = null,
    val isChecking: Boolean = false,
    val message: String? = null,
)

class AppUpdateChecker {
    suspend fun check(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "RetroRental-Android/" + BuildConfig.VERSION_NAME)
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            }
            try {
                val status = connection.responseCode
                require(status in 200..299) {
                    "GitHub respondió con el código " + status
                }
                val raw = connection.inputStream.bufferedReader().use { reader ->
                    val text = reader.readText()
                    require(text.length <= MAX_RESPONSE_CHARS) {
                        "La respuesta de actualización es demasiado grande"
                    }
                    text
                }
                val json = JSONObject(raw)
                val tag = json.getString("tag_name").trim()
                val latestVersion = tag.removePrefix("v")
                val releasePage = json.getString("html_url")
                val assets = json.optJSONArray("assets")
                var apkUrl: String? = null
                if (assets != null) {
                    for (index in 0 until assets.length()) {
                        val asset = assets.getJSONObject(index)
                        if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url").takeIf {
                                it.startsWith("https://github.com/")
                            }
                            if (apkUrl != null) break
                        }
                    }
                }

                val available = compareVersions(latestVersion, BuildConfig.VERSION_NAME) > 0
                AppUpdateInfo(
                    currentVersion = BuildConfig.VERSION_NAME,
                    latestVersion = latestVersion,
                    downloadUrl = if (available) apkUrl ?: releasePage else null,
                    releasePageUrl = releasePage,
                    message = if (available) {
                        "Hay una nueva versión disponible"
                    } else {
                        "Tenés la versión más reciente"
                    },
                )
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun compareVersions(left: String, right: String): Int {
        val leftParts = numericParts(left)
        val rightParts = numericParts(right)
        val size = maxOf(leftParts.size, rightParts.size)
        for (index in 0 until size) {
            val leftValue = leftParts.getOrElse(index) { 0 }
            val rightValue = rightParts.getOrElse(index) { 0 }
            if (leftValue != rightValue) return leftValue.compareTo(rightValue)
        }
        return 0
    }

    private fun numericParts(value: String): List<Int> =
        NUMBER.findAll(value).map { it.value.toIntOrNull() ?: 0 }.toList()

    private companion object {
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/rodrigomontenegro/RetroRental/releases/latest"
        const val MAX_RESPONSE_CHARS = 1_000_000
        val NUMBER = Regex("[0-9]+")
    }
}
