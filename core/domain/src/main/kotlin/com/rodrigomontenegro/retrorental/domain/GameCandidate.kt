package com.rodrigomontenegro.retrorental.domain

data class GameCandidate(
    val id: String,
    val canonicalGameId: String,
    val title: String,
    val platformId: String,
    val primaryGenre: String?,
    val franchise: String?,
    val timesOffered: Int = 0,
    val lastOfferedCycle: Long? = null,
    val eligible: Boolean = true,
)
