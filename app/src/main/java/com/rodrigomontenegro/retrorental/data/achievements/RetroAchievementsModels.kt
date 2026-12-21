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
    val avatarUrl: String?,
    val richPresence: String?,
)

data class RetroAchievementsRecentGame(
    val gameId: Int,
    val title: String,
    val consoleName: String,
    val imageUrl: String?,
    val lastPlayed: String?,
    val achievementsWon: Int,
    val achievementsTotal: Int,
    val hardcoreWon: Int,
)

data class RetroAchievementsRecentUnlock(
    val achievementId: Int,
    val title: String,
    val description: String,
    val gameTitle: String,
    val consoleName: String,
    val badgeUrl: String?,
    val points: Int,
    val earnedAt: String?,
    val hardcore: Boolean,
)

data class RetroAchievementsDashboard(
    val profile: RetroAchievementsProfile,
    val recentGames: List<RetroAchievementsRecentGame>,
    val recentUnlocks: List<RetroAchievementsRecentUnlock>,
    val fetchedAtMillis: Long,
)

data class RetroAchievementsUiState(
    val username: String = "",
    val configured: Boolean = false,
    val connected: Boolean = false,
    val isChecking: Boolean = false,
    val totalPoints: Int? = null,
    val totalSoftcorePoints: Int? = null,
    val motto: String? = null,
    val avatarUrl: String? = null,
    val richPresence: String? = null,
    val recentGames: List<RetroAchievementsRecentGame> = emptyList(),
    val recentUnlocks: List<RetroAchievementsRecentUnlock> = emptyList(),
    val lastUpdatedMillis: Long? = null,
    val message: String? = null,
)
