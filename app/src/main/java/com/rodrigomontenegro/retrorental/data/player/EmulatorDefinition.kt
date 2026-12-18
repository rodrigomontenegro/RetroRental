package com.rodrigomontenegro.retrorental.data.player

import com.rodrigomontenegro.retrorental.domain.InitialPlatforms

enum class LaunchStrategy {
    ViewContentUri,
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
            launchStrategy = LaunchStrategy.OpenApplication,
        ),
        EmulatorDefinition(
            id = "retroarch-aarch64",
            displayName = "RetroArch 64-bit",
            packageName = "com.retroarch.aarch64",
            platformIds = retroArchPlatforms,
            launchStrategy = LaunchStrategy.OpenApplication,
        ),
    )
}
