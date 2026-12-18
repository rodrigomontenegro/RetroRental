package com.rodrigomontenegro.retrorental.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RentalEngineTest {
    private val engine = RentalEngine()
    private val rules = ShelfRules(offeredPerPlatform = 5, maxActiveRentals = 3)

    @Test
    fun stockRemainsStableInsideTheSameCycle() {
        val games = games(12)
        val first = engine.ensureCurrentStock(
            RentalStoreState(),
            games,
            rules,
            cycle = 20,
            seed = 99,
        )
        val second = engine.ensureCurrentStock(
            first,
            games.reversed(),
            rules,
            cycle = 20,
            seed = 12345,
        )

        assertEquals(first, second)
    }

    @Test
    fun rentLimitIsEnforced() {
        val state = RentalStoreState(
            cycle = 1,
            stockGameIds = listOf("1", "2", "3", "4"),
            activeRentals = listOf(
                ActiveRental("1", 1),
                ActiveRental("2", 2),
                ActiveRental("3", 3),
            ),
        )

        val result = engine.rent(state, "4", nowMillis = 4, maxActiveRentals = 3)

        assertTrue(result is RentResult.Rejected)
    }

    @Test
    fun completedReturnLeavesHistoryAndRemovesStock() {
        val state = RentalStoreState(
            cycle = 4,
            stockGameIds = listOf("1", "2"),
            activeRentals = listOf(ActiveRental("1", 100)),
        )

        val returned = engine.returnGame(
            state,
            gameId = "1",
            outcome = ReturnOutcome.Completed,
            nowMillis = 200,
        )

        assertFalse("1" in returned.stockGameIds)
        assertTrue(returned.activeRentals.isEmpty())
        assertTrue(returned.progress.getValue("1").completed)
        assertEquals(ReturnOutcome.Completed, returned.history.single().outcome)
    }

    @Test
    fun abandonedGameIsExcludedForFourCycles() {
        val games = listOf(
            RentalGame("abandoned", "Abandoned", "snes"),
            RentalGame("other", "Other", "snes"),
        )
        val returned = engine.returnGame(
            RentalStoreState(
                cycle = 10,
                stockGameIds = listOf("abandoned"),
                activeRentals = listOf(ActiveRental("abandoned", 1)),
            ),
            gameId = "abandoned",
            outcome = ReturnOutcome.Abandoned,
            nowMillis = 2,
        )
        val next = engine.ensureCurrentStock(
            returned.copy(cycle = null),
            games,
            ShelfRules(offeredPerPlatform = 2),
            cycle = 11,
            seed = 1,
        )

        assertFalse("abandoned" in next.stockGameIds)
        assertTrue("other" in next.stockGameIds)
    }

    private fun games(count: Int): List<RentalGame> =
        List(count) { index ->
            RentalGame(
                id = index.toString(),
                title = "Game $index",
                platformId = "snes",
                primaryGenre = listOf("Action", "RPG", "Puzzle")[index % 3],
                franchise = "Series $index",
            )
        }

    @Test
    fun abandonedCooldownUsesConfiguredCycles() {
        val returned = engine.returnGame(
            state = RentalStoreState(
                cycle = 8,
                stockGameIds = listOf("game"),
                activeRentals = listOf(ActiveRental("game", 1)),
            ),
            gameId = "game",
            outcome = ReturnOutcome.Abandoned,
            nowMillis = 2,
            abandonedCooldownCycles = 2,
        )

        assertEquals(10L, returned.progress.getValue("game").abandonedUntilCycle)
    }


    @Test
    fun completedGameCanBeExplicitlyEnabledForReplay() {
        val state = RentalStoreState(
            progress = mapOf("game" to GameProgress(completed = true)),
        )

        val updated = engine.setReplayEnabled(state, "game", enabled = true)

        assertTrue(updated.progress.getValue("game").replayEnabled)
    }

}
