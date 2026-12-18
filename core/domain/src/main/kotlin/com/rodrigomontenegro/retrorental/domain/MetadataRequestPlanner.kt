package com.rodrigomontenegro.retrorental.domain

data class CachedMetadataStatus(
    val gameId: String,
    val fetchedAtMillis: Long,
    val complete: Boolean,
)

class MetadataRequestPlanner {
    fun plan(
        stockGameIds: List<String>,
        activeRentalIds: List<String>,
        cached: Collection<CachedMetadataStatus>,
        nowMillis: Long,
        staleAfterMillis: Long = DEFAULT_STALE_AFTER_MILLIS,
        maximumRequests: Int = 30,
    ): List<String> {
        if (maximumRequests <= 0) return emptyList()
        val cachedById = cached.associateBy { it.gameId }

        return (activeRentalIds + stockGameIds)
            .distinct()
            .filter { gameId ->
                val status = cachedById[gameId]
                status == null ||
                    !status.complete ||
                    nowMillis - status.fetchedAtMillis >= staleAfterMillis
            }
            .take(maximumRequests)
    }

    companion object {
        const val DEFAULT_STALE_AFTER_MILLIS: Long = 30L * 24L * 60L * 60L * 1000L
    }
}
