package com.rodrigomontenegro.retrorental.data.player

enum class LaunchMode(val label: String) {
    Default("Automático"), View("VIEW con URI"), MainExtra("MAIN con URI en extra"),
    RetroArch("RetroArch"), AppOnly("Solo abrir la aplicación"),
}

data class LaunchOptions(
    val mode: LaunchMode = LaunchMode.Default,
    val activity: String = "",
    val extra: String = "",
    val mime: String = "",
    val core: String = "",
    val config: String = "",
    val usePath: Boolean = false,
) {
    fun valid(): Boolean =
        (activity.isEmpty() || activity.matches(Regex("""\.?[A-Za-z_]\w*(\.[A-Za-z_]\w*)*"""))) &&
            (extra.isEmpty() || extra.matches(Regex("[A-Za-z0-9_.-]{1,100}"))) &&
            (mime.isEmpty() || mime.matches(Regex("[A-Za-z0-9.+_-]+/[A-Za-z0-9.+_*-]+"))) &&
            (core.isEmpty() || (core.endsWith(".so") &&
                (safePath(core) || core.matches(Regex("[a-zA-Z0-9_.-]+[.]so"))))) &&
            (config.isEmpty() || (safePath(config) && config.endsWith(".cfg")))

    private fun safePath(value: String) = value.startsWith("/") &&
        value.none { it.isISOControl() } && value.drop(1).split('/').none { it in listOf("", ".", "..") }

    fun corePath(pkg: String, platform: String, dataDir: String): String? {
        val file = core.ifEmpty {
            RetroArchCores.defaultCorePath(pkg, platform)?.substringAfterLast('/') ?: return null
        }
        return if (file.startsWith('/')) file else "$dataDir/cores/$file"
    }
}

enum class Route { View, MainExtra, ViewExtra, Yuzu, RetroArch }

data class LaunchAttempt(
    val route: Route,
    val activity: String? = null,
    val extra: String? = null,
    val mime: String? = null,
)

fun EmulatorDefinition.attempts(options: LaunchOptions): List<LaunchAttempt> {
    require(options.valid())
    val custom = options.activity.takeIf { it.isNotBlank() }?.let {
        if (it.startsWith('.')) packageName + it else it
    }
    val view = LaunchAttempt(Route.View)
    val retro = LaunchAttempt(Route.RetroArch, custom ?: "com.retroarch.browser.retroactivity.RetroActivityFuture")
    val dolphin = "org.dolphinemu.dolphinemu.ui.main."
    return when (options.mode) {
        LaunchMode.AppOnly -> emptyList()
        LaunchMode.View -> listOf(view.copy(activity = custom, mime = options.mime.ifBlank { null }), view)
        LaunchMode.MainExtra -> listOf(
            LaunchAttempt(Route.MainExtra, custom ?: activityName, options.extra.ifBlank { "ROM" }), view,
        )
        LaunchMode.RetroArch -> listOf(retro)
        LaunchMode.Default -> when {
            launchStrategy == LaunchStrategy.OpenApplication -> emptyList()
            launchStrategy == LaunchStrategy.RetroArchIntent -> listOf(retro)
            id == "dolphin" || id == "dolphin-beta" -> listOf(
                LaunchAttempt(Route.MainExtra, dolphin + "MainActivity", "AutoStartFile"),
                LaunchAttempt(Route.MainExtra, dolphin + "TvMainActivity", "AutoStartFile"), view,
            )
            id.startsWith("dolphin-") -> listOf(
                LaunchAttempt(Route.ViewExtra, dolphin + "MainActivity", "AutoStartFile"), view,
            )
            id == "cemu" || id == "cemu-odin" -> listOf(
                view.copy(activity = "info.cemu.cemu.emulation.EmulationActivity"), view,
            )
            id == "yuzu" || id == "yuzu-ea" -> listOf(
                LaunchAttempt(Route.Yuzu, "org.yuzu.yuzu_emu.activities.EmulationActivity"), view,
            )
            !builtInTemplate -> listOf(view)
            else -> listOf(view.copy(activity = activityName), view)
        }
    }.distinct()
}

fun storagePath(documentId: String, primary: String): String? {
    val volume = documentId.substringBefore(':')
    val relative = documentId.substringAfter(':', "")
    if (relative.any { it.isISOControl() } || relative.split('/').any { it in listOf("", "..", ".") }) return null
    val root = when {
        volume.equals("primary", true) -> primary
        volume.matches(Regex("[A-Fa-f0-9]{4}-[A-Fa-f0-9]{4}")) -> "/storage/$volume"
        else -> return null
    }
    return "$root/$relative"
}

enum class LaunchStatus {
    Requested, AppOnly, MissingPlayer, AccessDenied, InvalidSettings, MissingCore, PathUnavailable,
    Rejected, UserConfirmed, UserReportedFailure,
}

fun diagnosticPlayer(id: String?): String? =
    id?.let { candidate -> KnownEmulators.all.firstOrNull { it.id == candidate }?.id ?: "custom" }

fun LaunchStatus.reported(played: Boolean?): LaunchStatus =
    if (this != LaunchStatus.Requested) this else when (played) {
        true -> LaunchStatus.UserConfirmed
        false -> LaunchStatus.UserReportedFailure
        null -> LaunchStatus.Requested
    }
