package com.rodrigomontenegro.retrorental.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RentalSettingsTest {
    @Test
    fun unsafeImportedValuesAreNormalized() {
        val result = RentalSettings(
            offeredPerPlatform = 0,
            offeredPerPlatformOverrides = mapOf("snes" to 99, "" to 4),
            maxActiveRentals = 99,
            maxRentalsPerVisit = -1,
            refreshEveryDays = 0,
            maxSameGenrePerPlatform = 99,
            maxSameFranchisePerPlatform = 0,
            abandonedCooldownCycles = -4,
        ).normalized()

        assertEquals(1, result.offeredPerPlatform)
        assertEquals(mapOf("snes" to 25), result.offeredPerPlatformOverrides)
        assertEquals(10, result.maxActiveRentals)
        assertEquals(1, result.maxRentalsPerVisit)
        assertEquals(1, result.refreshEveryDays)
        assertEquals(10, result.maxSameGenrePerPlatform)
        assertEquals(1, result.maxSameFranchisePerPlatform)
        assertEquals(0, result.abandonedCooldownCycles)
    }

    @Test
    fun shelfRulesReflectUserSettings() {
        val rules = RentalSettings(
            offeredPerPlatform = 8,
            offeredPerPlatformOverrides = mapOf("psx" to 3),
            maxActiveRentals = 4,
            maxSameGenrePerPlatform = 3,
            maxSameFranchisePerPlatform = 2,
        ).shelfRules()

        assertEquals(8, rules.offeredPerPlatform)
        assertEquals(mapOf("psx" to 3), rules.offeredPerPlatformOverrides)
        assertEquals(4, rules.maxActiveRentals)
        assertEquals(3, rules.maxSameGenrePerPlatform)
        assertEquals(2, rules.maxSameFranchisePerPlatform)
    }
}
