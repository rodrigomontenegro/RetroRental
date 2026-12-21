package com.rodrigomontenegro.retrorental.data.metadata

enum class MetadataLoadStatus {
    Disabled,
    Idle,
    Queued,
    Loading,
    Ready,
    Failed,
}

data class MetadataLoadState(
    val status: MetadataLoadStatus,
    val message: String? = null,
)
