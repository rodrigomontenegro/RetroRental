package com.rodrigomontenegro.retrorental.data.library

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.PlatformDefinition
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DetectedRomFolders(
    val foldersByPlatformId: Map<String, Set<String>>,
    val inspectedFolderCount: Int,
)

class RomFolderAutoDetector(private val context: Context) {
    suspend fun detect(rootUri: Uri): DetectedRomFolders = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, rootUri)
            ?: return@withContext DetectedRomFolders(emptyMap(), 0)
        val childDirectories = root.listFiles().filter { it.isDirectory }
        val candidates = childDirectories.ifEmpty { listOf(root) }
        val detected = mutableMapOf<String, MutableSet<String>>()

        candidates.forEach { folder ->
            val platform = platformFromFolderName(folder.name)
                ?: platformFromContents(folder)
                ?: return@forEach
            val folderUri = if (folder.uri == root.uri) {
                rootUri
            } else {
                buildChildTreeUri(folder.uri) ?: rootUri
            }
            detected.getOrPut(platform.id, ::mutableSetOf) += folderUri.toString()
        }

        DetectedRomFolders(
            foldersByPlatformId = detected.mapValues { it.value.toSet() },
            inspectedFolderCount = candidates.size,
        )
    }

    private fun platformFromFolderName(name: String?): PlatformDefinition? {
        val normalized = name?.normalizedKey().orEmpty()
        if (normalized.isBlank()) return null
        return InitialPlatforms.all.firstOrNull { platform ->
            normalized in aliasesFor(platform)
        }
    }

    private fun platformFromContents(folder: DocumentFile): PlatformDefinition? {
        val extensions = mutableMapOf<String, Int>()
        collectExtensions(folder, extensions, remaining = 250, depth = 3)
        if (extensions.isEmpty()) return null

        val ownersByExtension = InitialPlatforms.all
            .flatMap { platform ->
                platform.acceptedExtensions.map { extension -> extension to platform.id }
            }
            .groupBy({ it.first }, { it.second })

        return InitialPlatforms.all
            .map { platform ->
                val score = platform.acceptedExtensions.sumOf { extension ->
                    if (ownersByExtension[extension].orEmpty().size == 1) {
                        extensions[extension] ?: 0
                    } else {
                        0
                    }
                }
                platform to score
            }
            .filter { (_, score) -> score > 0 }
            .maxByOrNull { (_, score) -> score }
            ?.first
    }

    private fun collectExtensions(
        document: DocumentFile,
        output: MutableMap<String, Int>,
        remaining: Int,
        depth: Int,
    ): Int {
        if (remaining <= 0 || depth < 0) return remaining
        var slots = remaining
        document.listFiles().forEach { child ->
            if (slots <= 0) return@forEach
            if (child.isDirectory && depth > 0) {
                slots = collectExtensions(child, output, slots, depth - 1)
            } else if (child.isFile) {
                val extension = child.name
                    ?.substringAfterLast('.', missingDelimiterValue = "")
                    ?.lowercase()
                    .orEmpty()
                if (extension.isNotBlank()) {
                    output[extension] = output.getOrDefault(extension, 0) + 1
                }
                slots -= 1
            }
        }
        return slots
    }

    private fun aliasesFor(platform: PlatformDefinition): Set<String> = buildSet {
        add(platform.id.normalizedKey())
        add(platform.displayName.normalizedKey())
        add(platform.displayName.substringBefore('/').normalizedKey())
        commonAliases[platform.id].orEmpty().forEach { add(it.normalizedKey()) }
    }

    private fun buildChildTreeUri(documentUri: Uri): Uri? = runCatching {
        val authority = documentUri.authority ?: return null
        DocumentsContract.buildTreeDocumentUri(
            authority,
            DocumentsContract.getDocumentId(documentUri),
        )
    }.getOrNull()

    private fun String.normalizedKey(): String = Normalizer
        .normalize(lowercase(), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .replace("[^a-z0-9]+".toRegex(), "")

    private companion object {
        val commonAliases = mapOf(
            "nes" to setOf("nes", "nintendo", "famicom"),
            "snes" to setOf("snes", "supernintendo", "superfamicom"),
            "n64" to setOf("n64", "nintendo64"),
            "gb" to setOf("gb", "gameboy"),
            "gbc" to setOf("gbc", "gameboycolor"),
            "gba" to setOf("gba", "gameboyadvance"),
            "nds" to setOf("nds", "nintendods", "ds"),
            "3ds" to setOf("3ds", "nintendo3ds"),
            "gamecube" to setOf("gamecube", "gc"),
            "wiiu" to setOf("wiiu"),
            "mastersystem" to setOf("mastersystem", "sms"),
            "gamegear" to setOf("gamegear", "gg"),
            "megadrive" to setOf("megadrive", "genesis", "md"),
            "segacd" to setOf("segacd", "megacd"),
            "sega32x" to setOf("32x", "sega32x"),
            "dreamcast" to setOf("dreamcast", "dc"),
            "psx" to setOf("psx", "ps1", "playstation"),
            "ps2" to setOf("ps2", "playstation2"),
            "psp" to setOf("psp", "playstationportable"),
            "psvita" to setOf("psvita", "vita"),
            "pcengine" to setOf("pcengine", "turbografx16", "tg16"),
            "neogeo" to setOf("neogeo", "mvs", "aes"),
            "arcade" to setOf("arcade", "mame", "fbneo"),
        )
    }
}
