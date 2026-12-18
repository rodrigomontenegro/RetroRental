package com.rodrigomontenegro.retrorental.domain

data class PlatformDefinition(
    val id: String,
    val displayName: String,
    val mediaDescription: String,
    val acceptedExtensions: Set<String>,
)

object InitialPlatforms {
    val all: List<PlatformDefinition> = listOf(
        PlatformDefinition("nes", "Nintendo Entertainment System", "Cartucho NES", setOf("nes", "zip", "7z")),
        PlatformDefinition("snes", "Super Nintendo", "Cartucho SNES / Super Famicom", setOf("sfc", "smc", "zip", "7z")),
        PlatformDefinition("megadrive", "Mega Drive / Genesis", "Cartucho regional", setOf("md", "gen", "bin", "zip", "7z")),
        PlatformDefinition("gb", "Game Boy", "Cartucho Game Boy", setOf("gb", "zip", "7z")),
        PlatformDefinition("gbc", "Game Boy Color", "Cartucho Game Boy Color", setOf("gbc", "zip", "7z")),
        PlatformDefinition("gba", "Game Boy Advance", "Cartucho Game Boy Advance", setOf("gba", "zip", "7z")),
        PlatformDefinition("n64", "Nintendo 64", "Cartucho Nintendo 64", setOf("z64", "n64", "v64", "zip", "7z")),
        PlatformDefinition("psx", "PlayStation", "Jewel case y CD", setOf("cue", "chd", "pbp", "m3u")),
        PlatformDefinition("psp", "PlayStation Portable", "Caja PSP y UMD", setOf("iso", "cso", "chd", "pbp")),
    )
}
