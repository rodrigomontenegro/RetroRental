package com.rodrigomontenegro.retrorental.data.player

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract

sealed interface EmulatorLaunchResult {
    data object DirectLaunch : EmulatorLaunchResult
    data object OpenedWithoutGame : EmulatorLaunchResult
    data class Failure(val reason: String) : EmulatorLaunchResult
}

class EmulatorLauncher(private val context: Context) {
    fun launch(
        emulator: EmulatorDefinition,
        platformId: String,
        romUri: String?,
        launchContext: Context = context,
    ): EmulatorLaunchResult {
        if (emulator.launchStrategy == LaunchStrategy.RetroArchIntent && romUri != null) {
            return launchRetroArch(emulator, platformId, Uri.parse(romUri), launchContext)
        }

        if (emulator.launchStrategy == LaunchStrategy.ViewContentUri && romUri != null) {
            val direct = directIntent(emulator, Uri.parse(romUri), launchContext)
            if (runCatching { launchContext.startActivity(direct) }.isSuccess) {
                return EmulatorLaunchResult.DirectLaunch
            }

            val packageView = Intent(Intent.ACTION_VIEW, Uri.parse(romUri))
                .setPackage(emulator.packageName)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .forLaunchContext(launchContext)
            if (runCatching { launchContext.startActivity(packageView) }.isSuccess) {
                return EmulatorLaunchResult.DirectLaunch
            }
        }

        val fallback = context.packageManager.getLaunchIntentForPackage(emulator.packageName)
            ?.forLaunchContext(launchContext)
            ?: return EmulatorLaunchResult.Failure("La aplicación ya no está disponible")

        return if (runCatching { launchContext.startActivity(fallback) }.isSuccess) {
            EmulatorLaunchResult.OpenedWithoutGame
        } else {
            EmulatorLaunchResult.Failure("Android rechazó el lanzamiento")
        }
    }

    private fun launchRetroArch(
        emulator: EmulatorDefinition,
        platformId: String,
        uri: Uri,
        launchContext: Context,
    ): EmulatorLaunchResult {
        val activityName = emulator.activityName
            ?: return EmulatorLaunchResult.Failure("La plantilla de RetroArch no tiene actividad")
        val corePath = RetroArchCores.defaultCorePath(emulator.packageName, platformId)
            ?: return EmulatorLaunchResult.Failure(
                "Todavía no hay un core predeterminado para esta consola",
            )

        context.grantUriPermission(
            emulator.packageName,
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        val externalFiles = "/storage/emulated/0/Android/data/" +
            emulator.packageName + "/files"
        val intent = Intent(Intent.ACTION_MAIN)
            .setClassName(emulator.packageName, activityName)
            .putExtra("ROM", retroArchRomArgument(uri))
            .putExtra("LIBRETRO", corePath)
            .putExtra("CONFIGFILE", "$externalFiles/retroarch.cfg")
            .putExtra("DATADIR", "/data/user/0/" + emulator.packageName)
            .putExtra("SDCARD", Environment.getExternalStorageDirectory().absolutePath)
            .putExtra("EXTERNAL", externalFiles)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .forLaunchContext(launchContext)

        return if (runCatching { launchContext.startActivity(intent) }.isSuccess) {
            EmulatorLaunchResult.DirectLaunch
        } else {
            EmulatorLaunchResult.Failure(
                "RetroArch rechazó el lanzamiento. Comprobá que el core esté instalado.",
            )
        }
    }

    private fun retroArchRomArgument(uri: Uri): String {
        if (uri.scheme == "file") return uri.path ?: uri.toString()
        if (uri.authority == "com.android.externalstorage.documents") {
            val documentId = runCatching {
                DocumentsContract.getDocumentId(uri)
            }.getOrNull()
            if (documentId != null) {
                val volume = documentId.substringBefore(':')
                val relativePath = documentId.substringAfter(':', missingDelimiterValue = "")
                val root = if (volume.equals("primary", ignoreCase = true)) {
                    Environment.getExternalStorageDirectory().absolutePath
                } else {
                    "/storage/$volume"
                }
                return if (relativePath.isBlank()) root else "$root/$relativePath"
            }
        }
        return uri.toString()
    }

    private fun directIntent(
        emulator: EmulatorDefinition,
        uri: Uri,
        launchContext: Context,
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
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .forLaunchContext(launchContext)
    }

    private fun Intent.forLaunchContext(launchContext: Context): Intent = apply {
        if (launchContext !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
