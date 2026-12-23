package com.rodrigomontenegro.retrorental.data.player

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LaunchResult(val status: LaunchStatus, val route: Route? = null)

class EmulatorLauncher(private val context: Context) {
    private val manager = context.packageManager

    suspend fun launch(
        emulator: EmulatorDefinition,
        platformId: String,
        romUri: String?,
        host: Context,
    ): LaunchResult {
        val pkg = emulator.packageName
        val app = runCatching { manager.getApplicationInfo(pkg, 0) }.getOrNull()
        if (app == null || !app.enabled) return LaunchResult(LaunchStatus.MissingPlayer)
        val options = LaunchSettings(context, platformId, emulator.id).read()
        if (!options.valid()) return LaunchResult(LaunchStatus.InvalidSettings)
        val attempts = emulator.attempts(options)
        if (romUri == null || attempts.isEmpty()) return openApp(pkg, host)

        val uri = Uri.parse(romUri)
        val readable = withContext(Dispatchers.IO) {
            uri.scheme == "content" && !uri.authority.isNullOrBlank() && runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { true } == true
            }.getOrDefault(false)
        }
        if (!readable) return LaunchResult(LaunchStatus.AccessDenied)

        val root = Environment.getExternalStorageDirectory().absolutePath
        val first = attempts.first()
        val acceptsPath = first.extra != null || first.route == Route.RetroArch
        val argument = if (options.usePath && acceptsPath) {
            val id = if (uri.authority == "com.android.externalstorage.documents") {
                runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            } else null
            id?.let { storagePath(it, root) } ?: return LaunchResult(LaunchStatus.PathUnavailable)
        } else romUri

        var denied = false
        for (attempt in attempts) {
            val intent = Intent().setPackage(pkg).apply {
                attempt.activity?.let { setClassName(pkg, it) }
                clipData = ClipData.newRawUri("ROM", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                action = when (attempt.route) {
                    Route.Yuzu -> "android.nfc.action.TECH_DISCOVERED"
                    Route.MainExtra, Route.RetroArch -> Intent.ACTION_MAIN
                    else -> Intent.ACTION_VIEW
                }
                if (attempt.extra != null) {
                    putExtra(attempt.extra, argument)
                } else if (attempt.route == Route.RetroArch) {
                    val core = options.corePath(pkg, platformId, app.dataDir)
                        ?: return LaunchResult(LaunchStatus.MissingCore, Route.RetroArch)
                    val external = "$root/Android/data/$pkg/files"
                    putExtra("ROM", argument)
                    putExtra("LIBRETRO", core)
                    putExtra("CONFIGFILE", options.config.ifEmpty { "$external/retroarch.cfg" })
                    putExtra("DATADIR", app.dataDir)
                    putExtra("SDCARD", root)
                    putExtra("EXTERNAL", external)
                } else {
                    setDataAndType(uri, attempt.mime)
                }
            }
            try {
                if (start(intent, host, pkg)) return LaunchResult(LaunchStatus.Requested, attempt.route)
            } catch (_: SecurityException) {
                denied = true
            } catch (_: RuntimeException) {
                // An activity may disappear between resolution and dispatch.
            }
        }
        return if (denied) LaunchResult(LaunchStatus.AccessDenied, first.route)
        else openApp(pkg, host).copy(route = first.route)
    }

    private fun start(intent: Intent, host: Context, pkg: String): Boolean {
        if (host is Activity && (host.isFinishing || host.isDestroyed)) return false
        val target = manager.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo ?: return false
        if (!target.enabled || !target.exported || target.packageName != pkg) return false
        if (host !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        host.startActivity(intent)
        return true
    }

    private fun openApp(pkg: String, host: Context): LaunchResult {
        val opened = runCatching {
            val intent = manager.getLaunchIntentForPackage(pkg)
                ?: manager.getLeanbackLaunchIntentForPackage(pkg) ?: return@runCatching false
            intent.flags = 0
            start(intent, host, pkg)
        }.getOrDefault(false)
        return LaunchResult(if (opened) LaunchStatus.AppOnly else LaunchStatus.Rejected)
    }
}
