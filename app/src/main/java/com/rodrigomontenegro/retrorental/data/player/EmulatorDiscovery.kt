package com.rodrigomontenegro.retrorental.data.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

class EmulatorDiscovery(private val context: Context) {
    private val packageManager = context.packageManager

    fun installedKnownEmulators(): List<EmulatorDefinition> =
        KnownEmulators.all.filter { definition -> isInstalled(definition.packageName) }

    fun launchableApplications(): List<InstalledAppInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (activity.packageName == context.packageName) return@mapNotNull null
                InstalledAppInfo(
                    label = info.loadLabel(packageManager).toString(),
                    packageName = activity.packageName,
                    activityName = activity.name,
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun isInstalled(packageName: String): Boolean =
        runCatching { packageManager.getApplicationInfo(packageName, 0) }.isSuccess
}
