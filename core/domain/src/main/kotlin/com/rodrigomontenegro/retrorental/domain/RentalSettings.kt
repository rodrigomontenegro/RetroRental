package com.rodrigomontenegro.retrorental.domain

data class RentalSettings(
    val offeredPerPlatform: Int = 5,
    val offeredPerPlatformOverrides: Map<String, Int> = emptyMap(),
    val maxActiveRentals: Int = 3,
    val maxRentalsPerVisit: Int = 3,
    val refreshEveryDays: Int = 7,
    val maxSameGenrePerPlatform: Int = 2,
    val maxSameFranchisePerPlatform: Int = 1,
    val abandonedCooldownCycles: Int = 4,
) {
    fun normalized(): RentalSettings = copy(
        offeredPerPlatform = offeredPerPlatform.coerceIn(1, 25),
        offeredPerPlatformOverrides = offeredPerPlatformOverrides
            .filterKeys { it.isNotBlank() }
            .mapValues { (_, value) -> value.coerceIn(1, 25) },
        maxActiveRentals = maxActiveRentals.coerceIn(1, 10),
        maxRentalsPerVisit = maxRentalsPerVisit.coerceIn(1, 10),
        refreshEveryDays = refreshEveryDays.coerceIn(1, 365),
        maxSameGenrePerPlatform = maxSameGenrePerPlatform.coerceIn(1, 10),
        maxSameFranchisePerPlatform = maxSameFranchisePerPlatform.coerceIn(1, 10),
        abandonedCooldownCycles = abandonedCooldownCycles.coerceIn(0, 52),
    )

    fun shelfRules(): ShelfRules {
        val safe = normalized()
        return ShelfRules(
            offeredPerPlatform = safe.offeredPerPlatform,
            offeredPerPlatformOverrides = safe.offeredPerPlatformOverrides,
            maxActiveRentals = safe.maxActiveRentals,
            maxSameGenrePerPlatform = safe.maxSameGenrePerPlatform,
            maxSameFranchisePerPlatform = safe.maxSameFranchisePerPlatform,
        )
    }
}
