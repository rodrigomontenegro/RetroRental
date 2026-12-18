package com.rodrigomontenegro.retrorental.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MetadataRequestPlannerTest {
    private val planner = MetadataRequestPlanner()

    @Test
    fun onlyRequestsVisibleOrRentedGames() {
        val result = planner.plan(
            stockGameIds = listOf("stock"),
            activeRentalIds = listOf("rented"),
            cached = emptyList(),
            nowMillis = 100,
        )

        assertEquals(listOf("rented", "stock"), result)
    }

    @Test
    fun freshCompleteEntriesAreSkipped() {
        val result = planner.plan(
            stockGameIds = listOf("fresh", "missing"),
            activeRentalIds = emptyList(),
            cached = listOf(CachedMetadataStatus("fresh", 90, complete = true)),
            nowMillis = 100,
            staleAfterMillis = 20,
        )

        assertEquals(listOf("missing"), result)
    }

    @Test
    fun staleAndIncompleteEntriesAreRequestedAgain() {
        val result = planner.plan(
            stockGameIds = listOf("stale", "incomplete"),
            activeRentalIds = emptyList(),
            cached = listOf(
                CachedMetadataStatus("stale", 10, complete = true),
                CachedMetadataStatus("incomplete", 95, complete = false),
            ),
            nowMillis = 100,
            staleAfterMillis = 20,
        )

        assertEquals(listOf("stale", "incomplete"), result)
    }

    @Test
    fun activeRentalsHavePriorityAndDuplicatesAreRemoved() {
        val result = planner.plan(
            stockGameIds = listOf("shared", "stock"),
            activeRentalIds = listOf("shared", "rented"),
            cached = emptyList(),
            nowMillis = 100,
            maximumRequests = 2,
        )

        assertEquals(listOf("shared", "rented"), result)
    }
}
