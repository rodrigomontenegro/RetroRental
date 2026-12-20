package com.rodrigomontenegro.retrorental.data.library

data class RomFile(
    val platformId: String,
    val uri: String,
    val fileName: String,
    val size: Long,
    val lastModified: Long,
    val sha1: String? = null,
) {
    val identity: String
        get() = platformId + "|" + uri

    val fingerprint: String
        get() = identity + "|" + size + "|" + lastModified
}

data class LibraryScanSummary(
    val isScanning: Boolean = false,
    val progress: Float? = null,
    val progressStage: String? = null,
    val currentLocation: String? = null,
    val totalFiles: Int = 0,
    val newFiles: Int = 0,
    val changedFiles: Int = 0,
    val missingFiles: Int = 0,
    val filesPerPlatform: Map<String, Int> = emptyMap(),
    val errors: List<String> = emptyList(),
)
