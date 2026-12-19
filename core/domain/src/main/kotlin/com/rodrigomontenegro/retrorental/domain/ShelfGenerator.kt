package com.rodrigomontenegro.retrorental.domain

import kotlin.random.Random

class ShelfGenerator {
    fun generate(
        candidates: List<GameCandidate>,
        enabledPlatformIds: Set<String>,
        rules: ShelfRules = ShelfRules(),
        cycle: Long,
        seed: Long,
    ): List<GameCandidate> {
        require(rules.offeredPerPlatform > 0)
        require(rules.offeredPerPlatformOverrides.values.all { it > 0 })
        require(rules.maxSameGenrePerPlatform > 0)
        require(rules.maxSameFranchisePerPlatform > 0)

        return enabledPlatformIds
            .sorted()
            .flatMap { platformId ->
                selectForPlatform(
                    candidates = candidates.filter {
                        it.eligible && it.platformId == platformId
                    },
                    offeredCount = rules.offeredPerPlatformOverrides[platformId]
                        ?: rules.offeredPerPlatform,
                    rules = rules,
                    cycle = cycle,
                    random = Random(seed xor platformId.hashCode().toLong()),
                )
            }
    }

    private fun selectForPlatform(
        candidates: List<GameCandidate>,
        offeredCount: Int,
        rules: ShelfRules,
        cycle: Long,
        random: Random,
    ): List<GameCandidate> {
        val remaining = candidates.toMutableList()
        val selected = mutableListOf<GameCandidate>()
        val usedCanonicalIds = mutableSetOf<String>()
        val genreCounts = mutableMapOf<String, Int>()
        val franchiseCounts = mutableMapOf<String, Int>()

        while (selected.size < offeredCount && remaining.isNotEmpty()) {
            val withoutDuplicateVersions = remaining.filter {
                it.canonicalGameId !in usedCanonicalIds
            }
            if (withoutDuplicateVersions.isEmpty()) break

            val strict = withoutDuplicateVersions.filter { candidate ->
                val genreAllowed = candidate.primaryGenre == null ||
                    genreCounts.getOrDefault(candidate.primaryGenre, 0) < rules.maxSameGenrePerPlatform
                val franchiseAllowed = candidate.franchise == null ||
                    franchiseCounts.getOrDefault(candidate.franchise, 0) < rules.maxSameFranchisePerPlatform
                genreAllowed && franchiseAllowed
            }

            val franchiseRelaxed = withoutDuplicateVersions.filter { candidate ->
                candidate.primaryGenre == null ||
                    genreCounts.getOrDefault(candidate.primaryGenre, 0) < rules.maxSameGenrePerPlatform
            }

            val viable = strict.ifEmpty { franchiseRelaxed }.ifEmpty { withoutDuplicateVersions }
            val chosen = viable.weightedChoice(random) { candidate ->
                candidate.selectionWeight(cycle, rules.recentOfferWindow)
            }

            selected += chosen
            remaining.remove(chosen)
            usedCanonicalIds += chosen.canonicalGameId
            chosen.primaryGenre?.let { genreCounts[it] = genreCounts.getOrDefault(it, 0) + 1 }
            chosen.franchise?.let { franchiseCounts[it] = franchiseCounts.getOrDefault(it, 0) + 1 }
        }

        return selected
    }

    private fun GameCandidate.selectionWeight(cycle: Long, recentWindow: Int): Double {
        val noveltyWeight = if (timesOffered == 0) {
            6.0
        } else {
            1.5 / (1.0 + timesOffered * 0.35)
        }

        val cyclesSinceOffer = lastOfferedCycle?.let { cycle - it }
        val recentMultiplier = when {
            cyclesSinceOffer == null -> 1.0
            cyclesSinceOffer <= 1 -> 0.2
            cyclesSinceOffer < recentWindow -> 0.5
            else -> 1.0
        }

        return (noveltyWeight * recentMultiplier).coerceAtLeast(0.05)
    }

    private fun <T> List<T>.weightedChoice(
        random: Random,
        weight: (T) -> Double,
    ): T {
        val weights = map { weight(it).coerceAtLeast(0.0) }
        val total = weights.sum()
        if (total <= 0.0) return random()

        var cursor = random.nextDouble(total)
        for (index in indices) {
            cursor -= weights[index]
            if (cursor <= 0.0) return this[index]
        }
        return last()
    }
}
