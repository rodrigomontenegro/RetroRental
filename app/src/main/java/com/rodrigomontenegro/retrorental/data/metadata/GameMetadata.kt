package com.rodrigomontenegro.retrorental.data.metadata

data class GameMetadata(
    val gameId: String,
    val provider: String,
    val providerGameId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val primaryGenre: String? = null,
    val franchise: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val releaseYear: Int? = null,
    val boxArtUrl: String? = null,
    val fetchedAtMillis: Long,
    val complete: Boolean,
)
