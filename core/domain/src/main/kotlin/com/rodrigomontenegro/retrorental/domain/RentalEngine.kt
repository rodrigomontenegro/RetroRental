package com.rodrigomontenegro.retrorental.domain

data class RentalGame(
    val id: String,
    val title: String,
    val platformId: String,
    val primaryGenre: String? = null,
    val franchise: String? = null,
)

data class GameProgress(
    val timesOffered: Int = 0,
    val lastOfferedCycle: Long? = null,
    val completed: Boolean = false,
    val replayEnabled: Boolean = false,
    val abandonedUntilCycle: Long? = null,
)

data class ActiveRental(
    val gameId: String,
    val rentedAtMillis: Long,
)

enum class ReturnOutcome {
    Completed,
    Abandoned,
    Unfinished,
}

data class RentalHistoryEntry(
    val gameId: String,
    val rentedAtMillis: Long,
    val returnedAtMillis: Long,
    val outcome: ReturnOutcome,
)

data class RentalStoreState(
    val cycle: Long? = null,
    val stockGameIds: List<String> = emptyList(),
    val activeRentals: List<ActiveRental> = emptyList(),
    val history: List<RentalHistoryEntry> = emptyList(),
    val progress: Map<String, GameProgress> = emptyMap(),
)

sealed interface RentResult {
    data class Success(val state: RentalStoreState) : RentResult
    data class Rejected(val reason: String) : RentResult
}

class RentalEngine(
    private val shelfGenerator: ShelfGenerator = ShelfGenerator(),
) {
    fun ensureCurrentStock(
        state: RentalStoreState,
        games: List<RentalGame>,
        rules: ShelfRules,
        cycle: Long,
        seed: Long,
    ): RentalStoreState {
        if (state.cycle == cycle) return state

        val activeIds = state.activeRentals.mapTo(mutableSetOf()) { it.gameId }
        val candidates = games.map { game ->
            val progress = state.progress[game.id] ?: GameProgress()
            GameCandidate(
                id = game.id,
                canonicalGameId = game.id,
                title = game.title,
                platformId = game.platformId,
                primaryGenre = game.primaryGenre,
                franchise = game.franchise,
                timesOffered = progress.timesOffered,
                lastOfferedCycle = progress.lastOfferedCycle,
                eligible = game.id !in activeIds &&
                    (!progress.completed || progress.replayEnabled) &&
                    (progress.abandonedUntilCycle == null || progress.abandonedUntilCycle <= cycle),
            )
        }

        val selected = shelfGenerator.generate(
            candidates = candidates,
            enabledPlatformIds = games.mapTo(mutableSetOf()) { it.platformId },
            rules = rules,
            cycle = cycle,
            seed = seed,
        )
        val selectedIds = selected.map { it.id }
        val updatedProgress = state.progress.toMutableMap()
        selectedIds.forEach { id ->
            val previous = updatedProgress[id] ?: GameProgress()
            updatedProgress[id] = previous.copy(
                timesOffered = previous.timesOffered + 1,
                lastOfferedCycle = cycle,
            )
        }

        return state.copy(
            cycle = cycle,
            stockGameIds = selectedIds,
            progress = updatedProgress,
        )
    }

    fun rent(
        state: RentalStoreState,
        gameId: String,
        nowMillis: Long,
        maxActiveRentals: Int,
    ): RentResult {
        if (gameId !in state.stockGameIds) {
            return RentResult.Rejected("El juego no pertenece al stock actual")
        }
        if (state.activeRentals.any { it.gameId == gameId }) {
            return RentResult.Rejected("El juego ya está alquilado")
        }
        if (state.activeRentals.size >= maxActiveRentals) {
            return RentResult.Rejected("Se alcanzó el límite de alquileres")
        }

        return RentResult.Success(
            state.copy(
                activeRentals = state.activeRentals + ActiveRental(gameId, nowMillis),
            ),
        )
    }

    fun setReplayEnabled(
        state: RentalStoreState,
        gameId: String,
        enabled: Boolean,
    ): RentalStoreState {
        val previous = state.progress[gameId] ?: return state
        if (!previous.completed || previous.replayEnabled == enabled) return state
        return state.copy(
            progress = state.progress + (gameId to previous.copy(replayEnabled = enabled)),
        )
    }

    fun returnGame(
        state: RentalStoreState,
        gameId: String,
        outcome: ReturnOutcome,
        nowMillis: Long,
        abandonedCooldownCycles: Int = 4,
    ): RentalStoreState {
        require(abandonedCooldownCycles >= 0)
        val rental = state.activeRentals.firstOrNull { it.gameId == gameId } ?: return state
        val cycle = state.cycle ?: 0L
        val previous = state.progress[gameId] ?: GameProgress()
        val updated = when (outcome) {
            ReturnOutcome.Completed -> previous.copy(
                completed = true,
                abandonedUntilCycle = null,
            )
            ReturnOutcome.Abandoned -> previous.copy(
                abandonedUntilCycle = cycle + abandonedCooldownCycles,
            )
            ReturnOutcome.Unfinished -> previous
        }

        return state.copy(
            stockGameIds = state.stockGameIds - gameId,
            activeRentals = state.activeRentals.filterNot { it.gameId == gameId },
            history = state.history + RentalHistoryEntry(
                gameId = gameId,
                rentedAtMillis = rental.rentedAtMillis,
                returnedAtMillis = nowMillis,
                outcome = outcome,
            ),
            progress = state.progress + (gameId to updated),
        )
    }
}
