package com.rodrigomontenegro.retrorental.domain

data class ShelfRules(
    val offeredPerPlatform: Int = 5,
    val maxActiveRentals: Int = 3,
    val maxSameGenrePerPlatform: Int = 2,
    val maxSameFranchisePerPlatform: Int = 1,
    val recentOfferWindow: Int = 4,
)
