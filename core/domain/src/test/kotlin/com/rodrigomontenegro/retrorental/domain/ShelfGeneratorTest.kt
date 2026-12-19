package com.rodrigomontenegro.retrorental.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfGeneratorTest {
    private val generator = ShelfGenerator()

    @Test
    fun selectionIsDeterministicForTheSameSeed() {
        val games = candidates(count = 20)

        val first = generator.generate(games, setOf("snes"), cycle = 10, seed = 42)
        val second = generator.generate(games, setOf("snes"), cycle = 10, seed = 42)

        assertEquals(first.map { it.id }, second.map { it.id })
    }

    @Test
    fun twoVersionsOfTheSameGameNeverOccupyTwoSlots() {
        val games = candidates(count = 8).toMutableList()
        games += GameCandidate(
            id = "variant-a",
            canonicalGameId = "shared-game",
            title = "Shared Game USA",
            platformId = "snes",
            primaryGenre = "Action",
            franchise = "Shared",
        )
        games += GameCandidate(
            id = "variant-b",
            canonicalGameId = "shared-game",
            title = "Shared Game Translation",
            platformId = "snes",
            primaryGenre = "Action",
            franchise = "Shared",
        )

        val shelf = generator.generate(
            games,
            setOf("snes"),
            ShelfRules(offeredPerPlatform = 10),
            cycle = 10,
            seed = 7,
        )

        assertEquals(shelf.size, shelf.map { it.canonicalGameId }.distinct().size)
    }

    @Test
    fun genreCapIsRespectedWhenEnoughVarietyExists() {
        val games = buildList {
            repeat(8) { index ->
                add(game("action-$index", "Action", franchise = "Action $index"))
            }
            repeat(4) { index ->
                add(game("rpg-$index", "RPG", franchise = "RPG $index"))
            }
            repeat(4) { index ->
                add(game("puzzle-$index", "Puzzle", franchise = "Puzzle $index"))
            }
        }

        val shelf = generator.generate(
            games,
            setOf("snes"),
            ShelfRules(offeredPerPlatform = 5, maxSameGenrePerPlatform = 2),
            cycle = 10,
            seed = 19,
        )

        val largestGenreGroup = shelf.groupingBy { it.primaryGenre }.eachCount().values.max()
        assertTrue(largestGenreGroup <= 2)
    }

    @Test
    fun platformOverrideChangesOnlyThatPlatformsStockCount() {
        val snesGames = candidates(count = 10)
        val genesisGames = candidates(count = 10).map { game ->
            game.copy(
                id = "genesis-" + game.id,
                canonicalGameId = "genesis-" + game.canonicalGameId,
                platformId = "genesis",
            )
        }

        val shelf = generator.generate(
            candidates = snesGames + genesisGames,
            enabledPlatformIds = setOf("snes", "genesis"),
            rules = ShelfRules(
                offeredPerPlatform = 5,
                offeredPerPlatformOverrides = mapOf("snes" to 2),
            ),
            cycle = 2,
            seed = 12,
        )

        assertEquals(2, shelf.count { it.platformId == "snes" })
        assertEquals(5, shelf.count { it.platformId == "genesis" })
    }

    @Test
    fun constraintsRelaxWhenTheLibraryIsSmall() {
        val games = List(3) { index -> game("action-$index", "Action", "Series $index") }

        val shelf = generator.generate(
            games,
            setOf("snes"),
            ShelfRules(offeredPerPlatform = 3, maxSameGenrePerPlatform = 1),
            cycle = 1,
            seed = 1,
        )

        assertEquals(3, shelf.size)
    }

    private fun candidates(count: Int): List<GameCandidate> =
        List(count) { index ->
            game(
                id = "game-$index",
                genre = listOf("Action", "RPG", "Puzzle", "Racing")[index % 4],
                franchise = "Series $index",
            )
        }

    private fun game(
        id: String,
        genre: String,
        franchise: String,
    ) = GameCandidate(
        id = id,
        canonicalGameId = id,
        title = id,
        platformId = "snes",
        primaryGenre = genre,
        franchise = franchise,
    )
}
