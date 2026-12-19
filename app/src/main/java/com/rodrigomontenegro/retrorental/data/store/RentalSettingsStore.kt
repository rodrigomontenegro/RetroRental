package com.rodrigomontenegro.retrorental.data.store

import android.content.Context
import com.rodrigomontenegro.retrorental.domain.RentalSettings
import org.json.JSONObject

class RentalSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("rental_settings", Context.MODE_PRIVATE)

    fun load(): RentalSettings = RentalSettings(
        offeredPerPlatform = preferences.getInt("offered_per_platform", 5),
        offeredPerPlatformOverrides = loadOfferedOverrides(),
        maxActiveRentals = preferences.getInt("max_active_rentals", 3),
        maxRentalsPerVisit = preferences.getInt("max_rentals_per_visit", 3),
        refreshEveryDays = preferences.getInt("refresh_every_days", 7),
        maxSameGenrePerPlatform = preferences.getInt("max_same_genre", 2),
        maxSameFranchisePerPlatform = preferences.getInt("max_same_franchise", 1),
        abandonedCooldownCycles = preferences.getInt("abandoned_cooldown_cycles", 4),
    ).normalized()

    fun save(settings: RentalSettings) {
        val safe = settings.normalized()
        preferences.edit()
            .putInt("offered_per_platform", safe.offeredPerPlatform)
            .putString("offered_per_platform_overrides", JSONObject(safe.offeredPerPlatformOverrides).toString())
            .putInt("max_active_rentals", safe.maxActiveRentals)
            .putInt("max_rentals_per_visit", safe.maxRentalsPerVisit)
            .putInt("refresh_every_days", safe.refreshEveryDays)
            .putInt("max_same_genre", safe.maxSameGenrePerPlatform)
            .putInt("max_same_franchise", safe.maxSameFranchisePerPlatform)
            .putInt("abandoned_cooldown_cycles", safe.abandonedCooldownCycles)
            .apply()
    }

    private fun loadOfferedOverrides(): Map<String, Int> = runCatching {
        val json = JSONObject(
            preferences.getString("offered_per_platform_overrides", "{}") ?: "{}",
        )
        json.keys().asSequence().associateWith { platformId ->
            json.getInt(platformId)
        }
    }.getOrDefault(emptyMap())
}
