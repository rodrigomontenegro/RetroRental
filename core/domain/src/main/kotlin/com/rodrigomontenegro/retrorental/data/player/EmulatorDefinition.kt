package com.rodrigomontenegro.retrorental.data.player

import com.rodrigomontenegro.retrorental.domain.InitialPlatforms

enum class LaunchStrategy {
    ViewContentUri,
    RetroArchIntent,
    OpenApplication,
}

data class EmulatorDefinition(
    val id: String,
    val displayName: String,
    val packageName: String,
    val activityName: String? = null,
    val platformIds: Set<String>,
    val launchStrategy: LaunchStrategy,
    val builtInTemplate: Boolean = true,
) {
    companion object {
        fun generic(app: InstalledAppInfo): EmulatorDefinition = EmulatorDefinition(
            id = "generic:" + app.packageName,
            displayName = app.label,
            packageName = app.packageName,
            activityName = app.activityName,
            platformIds = emptySet(),
            launchStrategy = LaunchStrategy.ViewContentUri,
            builtInTemplate = false,
        )
    }
}

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
)

object KnownEmulators {
    private val retroArchPlatforms = InitialPlatforms.all
        .mapTo(mutableSetOf()) { it.id }
        .minus(
            setOf(
                "3ds", "gamecube", "wii", "wiiu", "switch",
                "ps2", "psvita", "ps3", "xbox", "xbox360",
            ),
        )

    val all = listOf(
        known("dolphin-handheld", "Dolphin Handheld", "org.dolphinemu.handheld", setOf("gamecube", "wii")),
        known("dolphin-mmjr2", "Dolphin MMJR variant", "org.dolphinemu.mmjr", setOf("gamecube", "wii")),
        EmulatorDefinition(
            "retroarch-ra32", "RetroArch 32-bit", "com.retroarch.ra32",
            "com.retroarch.browser.retroactivity.RetroActivityFuture",
            retroArchPlatforms, LaunchStrategy.RetroArchIntent,
        ),
        EmulatorDefinition(
            id = "duckstation",
            displayName = "DuckStation",
            packageName = "com.github.stenzek.duckstation",
            activityName = "com.github.stenzek.duckstation.EmulationActivity",
            platformIds = setOf("psx"),
            launchStrategy = LaunchStrategy.ViewContentUri,
        ),
        EmulatorDefinition(
            id = "ppsspp",
            displayName = "PPSSPP",
            packageName = "org.ppsspp.ppsspp",
            activityName = "org.ppsspp.ppsspp.PpssppActivity",
            platformIds = setOf("psp"),
            launchStrategy = LaunchStrategy.ViewContentUri,
        ),
        EmulatorDefinition(
            id = "ppsspp-gold",
            displayName = "PPSSPP Gold",
            packageName = "org.ppsspp.ppssppgold",
            activityName = "org.ppsspp.ppssppgold.PpssppActivity",
            platformIds = setOf("psp"),
            launchStrategy = LaunchStrategy.ViewContentUri,
        ),
        known("dolphin", "Dolphin", "org.dolphinemu.dolphinemu", setOf("gamecube", "wii")),
        known("cemu", "Cemu", "info.cemu.cemu", setOf("wiiu")),
        known("cemu-odin", "Cemu Odin build", "info.cemu.cemu.odin", setOf("wiiu")),
        known("dolphin-beta", "Dolphin Beta", "org.dolphinemu.dolphinemu.beta", setOf("gamecube", "wii")),
        known("dolphin-mmjr", "Dolphin MMJR", "org.mm.j", setOf("gamecube", "wii")),
        known("citra", "Citra", "org.citra.citra_emu", setOf("3ds")),
        known("citra-canary", "Citra Canary", "org.citra.citra_emu.canary", setOf("3ds")),
        known("lime3ds", "Lime3DS", "io.github.lime3ds.android", setOf("3ds")),
        known("azahar", "Azahar", "org.azahar_emu.azahar", setOf("3ds")),
        known("drastic", "DraStic", "com.dsemu.drastic", setOf("nds")),
        known("melonds", "melonDS", "me.magnum.melonds", setOf("nds")),
        known("aethersx2", "AetherSX2 / NetherSX2", "xyz.aethersx2.android", setOf("ps2")),
        known("vita3k", "Vita3K", "org.vita3k.emulator", setOf("psvita")),
        known("yuzu", "Yuzu", "org.yuzu.yuzu_emu", setOf("switch")),
        known("yuzu-ea", "Yuzu Early Access", "org.yuzu.yuzu_emu.ea", setOf("switch")),
        known("sudachi", "Sudachi", "org.sudachi.sudachi_emu", setOf("switch")),
        known("uzuy", "Uzuy", "org.uzuy.uzuy_emu", setOf("switch")),
        known("skyline", "Skyline", "skyline.emu", setOf("switch")),
        known("eden", "Eden", "dev.eden.eden_emulator", setOf("switch")),
        known("mupen64plus-fz", "M64Plus FZ", "org.mupen64plusae.v3.fzurita", setOf("n64")),
        known("mupen64plus-fz-pro", "M64Plus FZ Pro", "org.mupen64plusae.v3.fzurita.pro", setOf("n64")),
        known("redream", "redream", "io.recompiled.redream", setOf("dreamcast")),
        known("flycast", "Flycast", "com.flycast.emulator", setOf("dreamcast", "naomi", "atomiswave")),
        known("yabasanshiro2", "Yaba Sanshiro 2", "org.devmiyax.yabasanshioro2", setOf("saturn")),
        known("yabasanshiro2-pro", "Yaba Sanshiro 2 Pro", "org.devmiyax.yabasanshioro2.pro", setOf("saturn")),
        known("lemuroid", "Lemuroid", "com.swordfish.lemuroid", retroArchPlatforms),
        known("mame4droid", "MAME4droid", "com.seleuco.mame4droid", setOf("arcade")),
        known("mame4droid-2024", "MAME4droid 2024", "com.seleuco.mame4d2024", setOf("arcade")),
        known("pizza-boy-gba", "Pizza Boy GBA", "it.dbtecno.pizzaboygba", setOf("gba")),
        known("pizza-boy-gba-pro", "Pizza Boy GBA Pro", "it.dbtecno.pizzaboygbapro", setOf("gba")),
        known("pizza-boy-gbc", "Pizza Boy C", "it.dbtecno.pizzaboy", setOf("gb", "gbc")),
        known("pizza-boy-gbc-pro", "Pizza Boy C Pro", "it.dbtecno.pizzaboypro", setOf("gb", "gbc")),
        known("gba-emu", "GBA.emu", "com.explusalpha.GbaEmu", setOf("gba")),
        known("gbc-emu", "GBC.emu", "com.explusalpha.GbcEmu", setOf("gb", "gbc")),
        known("nes-emu", "NES.emu", "com.explusalpha.NesEmu", setOf("nes", "fds")),
        known("snes9x-ex", "Snes9x EX+", "com.explusalpha.Snes9xPlus", setOf("snes")),
        known("md-emu", "MD.emu", "com.explusalpha.MdEmu", setOf("mastersystem", "gamegear", "megadrive", "segacd")),
        known("pce-emu", "PCE.emu", "com.PceEmu", setOf("pcengine", "pcenginecd")),
        known("saturn-emu", "Saturn.emu", "com.explusalpha.SaturnEmu", setOf("saturn")),
        known("neo-emu", "Neo.emu", "com.explusalpha.NeoEmu", setOf("neogeo")),
        known("msx-emu", "MSX.emu", "com.explusalpha.MsxEmu", setOf("msx")),
        known("2600-emu", "2600.emu", "com.explusalpha.A2600Emu", setOf("atari2600")),
        known("lynx-emu", "Lynx.emu", "com.explusalpha.LynxEmu", setOf("atarilynx")),
        EmulatorDefinition(
            id = "retroarch",
            displayName = "RetroArch",
            packageName = "com.retroarch",
            platformIds = retroArchPlatforms,
            activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
            launchStrategy = LaunchStrategy.RetroArchIntent,
        ),
        EmulatorDefinition(
            id = "retroarch-aarch64",
            displayName = "RetroArch 64-bit",
            packageName = "com.retroarch.aarch64",
            activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
            platformIds = retroArchPlatforms,
            launchStrategy = LaunchStrategy.RetroArchIntent,
        ),
    )

    private fun known(
        id: String,
        displayName: String,
        packageName: String,
        platformIds: Set<String>,
    ) = EmulatorDefinition(
        id = id,
        displayName = displayName,
        packageName = packageName,
        platformIds = platformIds,
        launchStrategy = LaunchStrategy.ViewContentUri,
    )
}

object RetroArchCores {
    private val defaultCoreFiles = mapOf(
        "nes" to "mesen_libretro_android.so",
        "fds" to "mesen_libretro_android.so",
        "snes" to "snes9x_libretro_android.so",
        "n64" to "mupen64plus_next_gles3_libretro_android.so",
        "gb" to "gambatte_libretro_android.so",
        "gbc" to "gambatte_libretro_android.so",
        "gba" to "mgba_libretro_android.so",
        "nds" to "melonds_libretro_android.so",
        "virtualboy" to "mednafen_vb_libretro_android.so",
        "mastersystem" to "genesis_plus_gx_libretro_android.so",
        "gamegear" to "genesis_plus_gx_libretro_android.so",
        "megadrive" to "genesis_plus_gx_libretro_android.so",
        "segacd" to "genesis_plus_gx_libretro_android.so",
        "sega32x" to "picodrive_libretro_android.so",
        "saturn" to "yabasanshiro_libretro_android.so",
        "dreamcast" to "flycast_libretro_android.so",
        "psx" to "swanstation_libretro_android.so",
        "psp" to "ppsspp_libretro_android.so",
        "pcengine" to "mednafen_pce_fast_libretro_android.so",
        "pcenginecd" to "mednafen_pce_fast_libretro_android.so",
        "neogeo" to "fbneo_libretro_android.so",
        "ngp" to "mednafen_ngp_libretro_android.so",
        "ngpc" to "mednafen_ngp_libretro_android.so",
        "atari2600" to "stella_libretro_android.so",
        "atari7800" to "prosystem_libretro_android.so",
        "atarilynx" to "mednafen_lynx_libretro_android.so",
        "wonderswan" to "mednafen_wswan_libretro_android.so",
        "wonderswancolor" to "mednafen_wswan_libretro_android.so",
        "arcade" to "fbneo_libretro_android.so",
        "c64" to "vice_x64_libretro_android.so",
        "amiga" to "puae_libretro_android.so",
        "msx" to "bluemsx_libretro_android.so",
        "zxspectrum" to "fuse_libretro_android.so",
        "dos" to "dosbox_pure_libretro_android.so",
        "pico8" to "fake08_libretro_android.so",
    )

    fun defaultCorePath(packageName: String, platformId: String): String? =
        defaultCoreFiles[platformId]?.let { coreFile ->
            "/data/data/$packageName/cores/$coreFile"
        }
}
