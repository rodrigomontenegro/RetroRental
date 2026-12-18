package com.rodrigomontenegro.retrorental.domain

data class PlatformDefinition(
    val id: String,
    val displayName: String,
    val mediaDescription: String,
    val acceptedExtensions: Set<String>,
)

object InitialPlatforms {
    val all: List<PlatformDefinition> = listOf(
        // Nintendo
        PlatformDefinition("nes", "Nintendo Entertainment System", "Cartucho NES / Famicom", setOf("nes", "unf", "unif", "zip", "7z")),
        PlatformDefinition("fds", "Famicom Disk System", "Disk Card", setOf("fds", "qd", "zip", "7z")),
        PlatformDefinition("snes", "Super Nintendo", "Cartucho SNES / Super Famicom", setOf("sfc", "smc", "fig", "bs", "zip", "7z")),
        PlatformDefinition("n64", "Nintendo 64", "Cartucho Nintendo 64", setOf("z64", "n64", "v64", "zip", "7z")),
        PlatformDefinition("virtualboy", "Virtual Boy", "Cartucho Virtual Boy", setOf("vb", "vboy", "bin", "zip", "7z")),
        PlatformDefinition("gb", "Game Boy", "Cartucho Game Boy", setOf("gb", "zip", "7z")),
        PlatformDefinition("gbc", "Game Boy Color", "Cartucho Game Boy Color", setOf("gbc", "zip", "7z")),
        PlatformDefinition("gba", "Game Boy Advance", "Cartucho Game Boy Advance", setOf("gba", "zip", "7z")),
        PlatformDefinition("nds", "Nintendo DS", "Tarjeta Nintendo DS", setOf("nds", "dsi", "zip", "7z")),
        PlatformDefinition("3ds", "Nintendo 3DS", "Tarjeta Nintendo 3DS", setOf("3ds", "3dsx", "cci", "cxi", "cia")),
        PlatformDefinition("gamecube", "Nintendo GameCube", "Caja y miniDVD", setOf("iso", "gcz", "rvz", "wia", "ciso", "gcm")),
        PlatformDefinition("wii", "Nintendo Wii", "Caja y DVD", setOf("iso", "wbfs", "rvz", "wia", "ciso")),
        PlatformDefinition("wiiu", "Nintendo Wii U", "Caja y disco Wii U", setOf("wud", "wux", "rpx")),
        PlatformDefinition("switch", "Nintendo Switch", "Caja y tarjeta Switch", setOf("xci", "nsp", "nca")),

        // Sega
        PlatformDefinition("sg1000", "Sega SG-1000", "Cartucho SG-1000", setOf("sg", "sc", "bin", "zip", "7z")),
        PlatformDefinition("mastersystem", "Sega Master System", "Cartucho Master System", setOf("sms", "bin", "zip", "7z")),
        PlatformDefinition("gamegear", "Sega Game Gear", "Cartucho Game Gear", setOf("gg", "bin", "zip", "7z")),
        PlatformDefinition("megadrive", "Mega Drive / Genesis", "Cartucho regional", setOf("md", "gen", "smd", "bin", "zip", "7z")),
        PlatformDefinition("segacd", "Sega CD / Mega-CD", "Caja y CD", setOf("cue", "chd", "m3u")),
        PlatformDefinition("sega32x", "Sega 32X", "Cartucho 32X", setOf("32x", "bin", "zip", "7z")),
        PlatformDefinition("saturn", "Sega Saturn", "Caja y CD", setOf("cue", "chd", "m3u")),
        PlatformDefinition("dreamcast", "Sega Dreamcast", "Caja y GD-ROM", setOf("gdi", "cdi", "chd", "cue")),

        // Sony
        PlatformDefinition("psx", "PlayStation", "Jewel case y CD", setOf("cue", "chd", "pbp", "m3u")),
        PlatformDefinition("ps2", "PlayStation 2", "Caja y DVD/CD", setOf("iso", "chd", "cso", "zso", "bin", "cue")),
        PlatformDefinition("psp", "PlayStation Portable", "Caja PSP y UMD", setOf("iso", "cso", "chd", "pbp")),
        PlatformDefinition("psvita", "PlayStation Vita", "Caja y tarjeta Vita", setOf("vpk", "zip")),
        PlatformDefinition("ps3", "PlayStation 3", "Caja y Blu-ray", setOf("iso", "pkg")),

        // Microsoft
        PlatformDefinition("xbox", "Xbox", "Caja y DVD", setOf("iso", "xiso")),
        PlatformDefinition("xbox360", "Xbox 360", "Caja y DVD", setOf("iso", "xex")),

        // NEC
        PlatformDefinition("pcengine", "PC Engine / TurboGrafx-16", "HuCard", setOf("pce", "sgx", "zip", "7z")),
        PlatformDefinition("pcenginecd", "PC Engine CD / TurboGrafx-CD", "Caja y CD", setOf("cue", "chd", "m3u")),
        PlatformDefinition("pcfx", "NEC PC-FX", "Caja y CD", setOf("cue", "chd", "m3u")),

        // SNK
        PlatformDefinition("neogeo", "Neo Geo AES / MVS", "Cartucho Neo Geo", setOf("zip", "7z")),
        PlatformDefinition("neogeocd", "Neo Geo CD", "Caja y CD", setOf("cue", "chd", "m3u")),
        PlatformDefinition("ngp", "Neo Geo Pocket", "Cartucho Neo Geo Pocket", setOf("ngp", "zip", "7z")),
        PlatformDefinition("ngpc", "Neo Geo Pocket Color", "Cartucho Neo Geo Pocket Color", setOf("ngc", "ngpc", "zip", "7z")),

        // Atari
        PlatformDefinition("atari2600", "Atari 2600", "Cartucho Atari 2600", setOf("a26", "bin", "zip", "7z")),
        PlatformDefinition("atari5200", "Atari 5200", "Cartucho Atari 5200", setOf("a52", "bin", "zip", "7z")),
        PlatformDefinition("atari7800", "Atari 7800", "Cartucho Atari 7800", setOf("a78", "bin", "zip", "7z")),
        PlatformDefinition("atarilynx", "Atari Lynx", "Tarjeta Atari Lynx", setOf("lnx", "zip", "7z")),
        PlatformDefinition("atarijaguar", "Atari Jaguar", "Cartucho Jaguar", setOf("j64", "jag", "rom", "abs", "zip", "7z")),
        PlatformDefinition("atarijaguarcd", "Atari Jaguar CD", "Caja y CD", setOf("cue", "chd")),

        // Otros sistemas de consola y portátiles
        PlatformDefinition("wonderswan", "WonderSwan", "Cartucho WonderSwan", setOf("ws", "zip", "7z")),
        PlatformDefinition("wonderswancolor", "WonderSwan Color", "Cartucho WonderSwan Color", setOf("wsc", "zip", "7z")),
        PlatformDefinition("3do", "3DO Interactive Multiplayer", "Jewel case y CD", setOf("iso", "cue", "chd")),
        PlatformDefinition("colecovision", "ColecoVision", "Cartucho ColecoVision", setOf("col", "rom", "bin", "zip", "7z")),
        PlatformDefinition("intellivision", "Intellivision", "Cartucho Intellivision", setOf("int", "rom", "bin", "zip", "7z")),
        PlatformDefinition("odyssey2", "Magnavox Odyssey²", "Cartucho Odyssey²", setOf("bin", "zip", "7z")),
        PlatformDefinition("vectrex", "Vectrex", "Cartucho Vectrex", setOf("vec", "bin", "zip", "7z")),
        PlatformDefinition("supervision", "Watara Supervision", "Cartucho Supervision", setOf("sv", "bin", "zip", "7z")),
        PlatformDefinition("megaduck", "Mega Duck / Cougar Boy", "Cartucho Mega Duck", setOf("bin", "zip", "7z")),

        // Arcade
        PlatformDefinition("arcade", "Arcade", "Placa y gabinete arcade", setOf("zip", "7z", "chd")),
        PlatformDefinition("naomi", "Sega NAOMI", "Placa, cartucho o GD-ROM", setOf("zip", "7z", "chd", "lst", "dat")),
        PlatformDefinition("atomiswave", "Sammy Atomiswave", "Cartucho Atomiswave", setOf("zip", "7z", "chd")),

        // Computadoras clásicas
        PlatformDefinition("amiga", "Commodore Amiga", "Caja y disquete/CD", setOf("adf", "adz", "dms", "hdf", "lha", "ipf", "cue", "chd")),
        PlatformDefinition("amigacd32", "Commodore Amiga CD32", "Caja y CD", setOf("cue", "chd", "iso")),
        PlatformDefinition("c64", "Commodore 64", "Caja, cassette, disquete o cartucho", setOf("d64", "d71", "d81", "t64", "tap", "crt", "prg", "zip")),
        PlatformDefinition("msx", "MSX / MSX2", "Cartucho, cassette o disquete", setOf("rom", "mx1", "mx2", "dsk", "cas", "zip")),
        PlatformDefinition("zxspectrum", "ZX Spectrum", "Cassette o disquete", setOf("z80", "sna", "tap", "tzx", "dsk", "zip")),
        PlatformDefinition("amstradcpc", "Amstrad CPC", "Cassette o disquete", setOf("dsk", "sna", "tap", "cdt", "zip")),
        PlatformDefinition("apple2", "Apple II", "Disquete Apple II", setOf("dsk", "do", "po", "nib", "2mg", "woz")),
        PlatformDefinition("pc98", "NEC PC-98", "Disquete o disco duro", setOf("d88", "fdi", "hdi", "hdm", "t98")),
        PlatformDefinition("x68000", "Sharp X68000", "Disquete o disco duro", setOf("dim", "xdf", "hdm", "hdf", "2hd")),
        PlatformDefinition("fmtowns", "FM Towns", "Caja y CD", setOf("cue", "chd", "iso")),
        PlatformDefinition("dos", "MS-DOS", "Caja, disquete o CD", setOf("zip", "dosz")),
        PlatformDefinition("scummvm", "ScummVM", "Aventura gráfica en carpeta", setOf("scummvm")),

        // Fantasy consoles
        PlatformDefinition("pico8", "PICO-8", "Cartucho PICO-8", setOf("p8", "png")),
    )

    private val byId = all.associateBy(PlatformDefinition::id)

    fun find(id: String): PlatformDefinition? = byId[id]
}
