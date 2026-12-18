package com.rodrigomontenegro.retrorental.data.store

import com.rodrigomontenegro.retrorental.data.library.RomFile
import com.rodrigomontenegro.retrorental.domain.RomConflict
import com.rodrigomontenegro.retrorental.domain.RomNameParser
import com.rodrigomontenegro.retrorental.domain.RomResolution
import com.rodrigomontenegro.retrorental.domain.RomResolutionKind
import java.util.UUID

data class LibraryGame(
    val id: String,
    val title: String,
    val platformId: String,
    val preferredRomUri: String,
    val preferredRomFileName: String,
    val preferredRomSize: Long,
    val preferredRomSha1: String?,
    val variantUris: List<String>,
)

class LibraryGameBuilder {
    fun build(
        files: List<RomFile>,
        conflicts: List<RomConflict>,
        resolutionFor: (String) -> RomResolution?,
    ): List<LibraryGame> {
        val filesById = files.associateBy { it.identity }
        val conflictedFileIds = conflicts
            .flatMapTo(mutableSetOf()) { conflict -> conflict.files.map { it.descriptor.id } }
        val result = mutableListOf<LibraryGame>()

        files.filter { it.identity !in conflictedFileIds }.forEach { file ->
            result += singleGame(file)
        }

        conflicts.forEach { conflict ->
            val conflictFiles = conflict.files.mapNotNull { filesById[it.descriptor.id] }
            if (conflictFiles.isEmpty()) return@forEach

            when (val resolution = resolutionFor(conflict.id)) {
                null -> Unit
                is RomResolution -> when (resolution.kind) {
                    RomResolutionKind.ReviewLater -> Unit
                    RomResolutionKind.KeepOnly -> {
                        val selected = conflictFiles.firstOrNull {
                            it.identity == resolution.selectedRomId
                        } ?: conflictFiles.first()
                        result += singleGame(selected)
                    }
                    RomResolutionKind.GroupAsVersions -> {
                        val preferred = conflictFiles.firstOrNull {
                            it.identity == resolution.selectedRomId
                        } ?: conflictFiles.first()
                        result += LibraryGame(
                            id = canonicalGameId(conflict.platformId, conflict.canonicalTitle),
                            title = conflict.files.first().metadata.displayTitle,
                            platformId = conflict.platformId,
                            preferredRomUri = preferred.uri,
                            preferredRomFileName = preferred.fileName,
                            preferredRomSize = preferred.size,
                            preferredRomSha1 = preferred.sha1,
                            variantUris = conflictFiles.map { it.uri },
                        )
                    }
                    RomResolutionKind.TreatSeparately -> {
                        result += conflictFiles.map(::singleGame)
                    }
                }
            }
        }

        return result.distinctBy { it.id }.sortedWith(
            compareBy(LibraryGame::platformId, LibraryGame::title),
        )
    }

    private fun singleGame(file: RomFile): LibraryGame {
        val metadata = RomNameParser.parse(file.fileName)
        return LibraryGame(
            id = UUID.nameUUIDFromBytes(("rom|" + file.identity).toByteArray()).toString(),
            title = metadata.displayTitle,
            platformId = file.platformId,
            preferredRomUri = file.uri,
            preferredRomFileName = file.fileName,
            preferredRomSize = file.size,
            preferredRomSha1 = file.sha1,
            variantUris = listOf(file.uri),
        )
    }

    private fun canonicalGameId(platformId: String, canonicalTitle: String): String =
        UUID.nameUUIDFromBytes(
            ("game|" + platformId + "|" + canonicalTitle).toByteArray(),
        ).toString()
}
