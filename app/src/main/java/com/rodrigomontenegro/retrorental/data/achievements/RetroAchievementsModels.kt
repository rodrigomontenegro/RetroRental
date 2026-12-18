package com.rodrigomontenegro.retrorental.data.achievements

data class RetroAchievementsCredentials(
    val username: String,
    val apiKey: String,
)

data class RetroAchievementsProfile(
    val username: String,
    val ulid: String?,
    val totalPoints: Int,
    val totalSoftcorePoints: Int,
    val motto: String?,
)

data class RetroAchievementsUiState(
    val username: String = "",
    val configured: Boolean = false,
    val connected: Boolean = false,
    val isChecking: Boolean = false,
    val totalPoints: Int? = null,
    val message: String? = null,
)
