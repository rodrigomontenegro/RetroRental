package com.rodrigomontenegro.retrorental.data.player

import android.content.Context
import android.content.Intent
import android.net.Uri

sealed interface EmulatorLaunchResult {
    data object DirectLaunch : EmulatorLaunchResult
    data object OpenedWithoutGame : EmulatorLaunchResult
    data class Failure(val reason: String) : EmulatorLaunchResult
}

class EmulatorLauncher(private val context: Context) {
    fun launch(
        emulator: EmulatorDefinition,
        romUri: String?,
    ): EmulatorLaunchResult {
        if (emulator.launchStrategy == LaunchStrategy.ViewContentUri && romUri != null) {
            val direct = directIntent(emulator, Uri.parse(romUri))
            if (runCatching { context.startActivity(direct) }.isSuccess) {
                return EmulatorLaunchResult.DirectLaunch
            }

            val packageView = Intent(Intent.ACTION_VIEW, Uri.parse(romUri))
                .setPackage(emulator.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (runCatching { context.startActivity(packageView) }.isSuccess) {
                return EmulatorLaunchResult.DirectLaunch
            }
        }

        val fallback = context.packageManager.getLaunchIntentForPackage(emulator.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return EmulatorLaunchResult.Failure("La aplicación ya no está disponible")

        return if (runCatching { context.startActivity(fallback) }.isSuccess) {
            EmulatorLaunchResult.OpenedWithoutGame
        } else {
            EmulatorLaunchResult.Failure("Android rechazó el lanzamiento")
        }
    }

    private fun directIntent(
        emulator: EmulatorDefinition,
        uri: Uri,
    ): Intent {
        context.grantUriPermission(
            emulator.packageName,
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        return Intent(Intent.ACTION_VIEW, uri)
            .apply {
                emulator.activityName?.let {
                    setClassName(emulator.packageName, it)
                } ?: setPackage(emulator.packageName)
            }
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
