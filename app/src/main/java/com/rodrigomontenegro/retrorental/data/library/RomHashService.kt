package com.rodrigomontenegro.retrorental.data.library

import android.content.Context
import android.net.Uri
import com.rodrigomontenegro.retrorental.domain.RomNameParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

data class HashProgress(
    val completedFiles: Int,
    val totalFiles: Int,
    val currentFileName: String?,
)

class RomHashService(private val context: Context) {
    suspend fun hashPotentialExactDuplicates(
        current: List<RomFile>,
        previous: List<RomFile>,
        onProgress: (HashProgress) -> Unit = {},
    ): List<RomFile> = withContext(Dispatchers.IO) {
        val previousByIdentity = previous.associateBy { it.identity }
        val candidateIds = current
            .groupBy { file ->
                file.platformId + "|" + RomNameParser.parse(file.fileName).canonicalTitle
            }
            .values
            .filter { it.size > 1 }
            .flatMap { titleGroup ->
                titleGroup
                    .groupBy { it.size }
                    .values
                    .filter { sameSize -> sameSize.size > 1 }
                    .flatten()
            }
            .mapTo(mutableSetOf()) { it.identity }

        var completedCandidates = 0
        onProgress(HashProgress(0, candidateIds.size, null))
        current.map { file ->
            if (file.identity !in candidateIds) return@map file

            val cached = previousByIdentity[file.identity]
                ?.takeIf { it.fingerprint == file.fingerprint }
                ?.sha1
            val result = file.copy(sha1 = cached ?: sha1Blocking(file.uri))
            completedCandidates += 1
            onProgress(
                HashProgress(
                    completedFiles = completedCandidates,
                    totalFiles = candidateIds.size,
                    currentFileName = file.fileName,
                ),
            )
            result
        }
    }

    suspend fun sha1(uri: String): String? = withContext(Dispatchers.IO) {
        sha1Blocking(uri)
    }

    private fun sha1Blocking(uri: String): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-1")
        context.contentResolver.openInputStream(Uri.parse(uri)).use { input ->
            requireNotNull(input)
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 16)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }.getOrNull()
}
