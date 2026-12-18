package com.rodrigomontenegro.retrorental.domain

import java.text.Normalizer
import java.util.Locale
import java.util.UUID

data class RomDescriptor(
    val id: String,
    val platformId: String,
    val fileName: String,
    val size: Long,
    val sha1: String? = null,
)

data class ParsedRomMetadata(
    val displayTitle: String,
    val canonicalTitle: String,
    val region: String?,
    val revision: String?,
    val languages: Set<String>,
    val modificationTags: Set<String>,
) {
    val isLikelyModified: Boolean
        get() = modificationTags.isNotEmpty()
}

data class RomReviewFile(
    val descriptor: RomDescriptor,
    val metadata: ParsedRomMetadata,
)

enum class RomConflictType {
    ExactDuplicate,
    PossibleModification,
    RegionalOrRevisionVariant,
    PossibleDuplicate,
}

data class RomConflict(
    val id: String,
    val platformId: String,
    val canonicalTitle: String,
    val type: RomConflictType,
    val files: List<RomReviewFile>,
)

enum class RomResolutionKind {
    KeepOnly,
    GroupAsVersions,
    TreatSeparately,
    ReviewLater,
}

data class RomResolution(
    val kind: RomResolutionKind,
    val selectedRomId: String? = null,
)

object RomNameParser {
    private val tagRegex = Regex("""[(]([^)]*)[)]|[[]([^]]*)[]]""")
    private val revisionRegex = Regex("rev[ ._-]*([a-z0-9.]+)")
    private val versionRegex = Regex("(^|[ _-])v([0-9][a-z0-9.]*)")

    fun parse(fileName: String): ParsedRomMetadata {
        val baseName = fileName.substringBeforeLast('.', fileName)
        val tags = tagRegex.findAll(baseName)
            .mapNotNull { match -> match.groups[1]?.value ?: match.groups[2]?.value }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val displayTitle = tagRegex.replace(baseName, " ")
            .replace(Regex("[_-]+"), " ")
            .replace(Regex(" +"), " ")
            .trim()
            .ifEmpty { baseName }

        val loweredTags = tags.map { it.lowercase(Locale.ROOT) }
        val allText = (baseName + " " + tags.joinToString(" ")).lowercase(Locale.ROOT)

        return ParsedRomMetadata(
            displayTitle = displayTitle,
            canonicalTitle = normalizeTitle(displayTitle),
            region = detectRegion(loweredTags),
            revision = detectRevision(loweredTags, allText),
            languages = detectLanguages(loweredTags),
            modificationTags = detectModifications(allText),
        )
    }

    private fun normalizeTitle(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("[^A-Za-z0-9]+"), " ")
            .lowercase(Locale.ROOT)
            .trim()
            .replace(Regex(" +"), " ")

    private fun detectRegion(tags: List<String>): String? = when {
        tags.any { it == "usa" || it == "us" || it == "u" } -> "USA"
        tags.any { it == "europe" || it == "eu" || it == "e" } -> "Europe"
        tags.any { it == "japan" || it == "jp" || it == "j" } -> "Japan"
        tags.any { it == "world" } -> "World"
        tags.any { it == "korea" || it == "kr" } -> "Korea"
        tags.any { it == "brazil" || it == "br" } -> "Brazil"
        else -> null
    }

    private fun detectRevision(tags: List<String>, allText: String): String? {
        tags.forEach { tag ->
            revisionRegex.find(tag)?.groupValues?.getOrNull(1)?.let { return it.uppercase() }
        }
        return versionRegex.find(allText)?.groupValues?.getOrNull(2)?.uppercase()
    }

    private fun detectLanguages(tags: List<String>): Set<String> {
        val languages = linkedSetOf<String>()
        tags.forEach { tag ->
            val tokens = tag.split(',', '+', ' ', '-').map { it.trim() }
            tokens.forEach { token ->
                when (token) {
                    "en", "eng", "english" -> languages += "English"
                    "es", "spa", "spanish", "espanol", "español" -> languages += "Spanish"
                    "ja", "jpn", "japanese" -> languages += "Japanese"
                    "fr", "fre", "french" -> languages += "French"
                    "de", "ger", "german" -> languages += "German"
                    "it", "ita", "italian" -> languages += "Italian"
                    "pt", "por", "portuguese" -> languages += "Portuguese"
                }
            }
        }
        return languages
    }

    private fun detectModifications(allText: String): Set<String> {
        val tags = linkedSetOf<String>()
        if ("hack" in allText || "romhack" in allText || "rom hack" in allText) tags += "Hack"
        if (" mod" in allText || "[mod" in allText || "(mod" in allText) tags += "Mod"
        if ("translation" in allText || "translated" in allText) tags += "Translation"
        if ("randomizer" in allText) tags += "Randomizer"
        if ("kaizo" in allText) tags += "Kaizo"
        if ("prototype" in allText || "proto" in allText) tags += "Prototype"
        if ("beta" in allText) tags += "Beta"
        return tags
    }
}

class RomConflictDetector {
    fun detect(roms: List<RomDescriptor>): List<RomConflict> =
        roms
            .map { descriptor -> RomReviewFile(descriptor, RomNameParser.parse(descriptor.fileName)) }
            .filter { it.metadata.canonicalTitle.isNotBlank() }
            .groupBy { it.descriptor.platformId + "|" + it.metadata.canonicalTitle }
            .values
            .filter { it.size > 1 }
            .map { files ->
                val sorted = files.sortedBy { it.descriptor.fileName.lowercase(Locale.ROOT) }
                val type = classify(sorted)
                val platformId = sorted.first().descriptor.platformId
                val canonicalTitle = sorted.first().metadata.canonicalTitle
                val rawId = platformId + "|" + canonicalTitle + "|" +
                    sorted.joinToString("|") { it.descriptor.id }
                RomConflict(
                    id = UUID.nameUUIDFromBytes(rawId.toByteArray()).toString(),
                    platformId = platformId,
                    canonicalTitle = canonicalTitle,
                    type = type,
                    files = sorted,
                )
            }
            .sortedWith(compareBy(RomConflict::platformId, RomConflict::canonicalTitle))

    private fun classify(files: List<RomReviewFile>): RomConflictType {
        val hashes = files.mapNotNull { it.descriptor.sha1 }
        val hasRepeatedHash = hashes.size > 1 && hashes.groupingBy { it }.eachCount().values.any { it > 1 }
        if (hasRepeatedHash) return RomConflictType.ExactDuplicate
        if (files.any { it.metadata.isLikelyModified }) return RomConflictType.PossibleModification

        val regions = files.mapNotNull { it.metadata.region }.toSet()
        val revisions = files.mapNotNull { it.metadata.revision }.toSet()
        if (regions.size > 1 || revisions.isNotEmpty()) {
            return RomConflictType.RegionalOrRevisionVariant
        }

        return RomConflictType.PossibleDuplicate
    }
}
