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
