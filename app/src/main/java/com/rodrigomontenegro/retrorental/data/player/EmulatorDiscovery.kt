package com.rodrigomontenegro.retrorental.data.player

import android.content.Context
import android.content.Intent

class EmulatorDiscovery(private val context: Context) {
    private val packageManager = context.packageManager

    fun installedKnownEmulators(): List<EmulatorDefinition> =
        KnownEmulators.all.filter { definition -> available(definition) }

    fun launchableApplications(): List<InstalledAppInfo> {
        return listOf(Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER)
            .flatMap { category ->
                packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
            }
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (!activity.enabled || !activity.exported || !activity.applicationInfo.enabled ||
                    activity.packageName == context.packageName
                ) return@mapNotNull null
                InstalledAppInfo(
                    label = runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(activity.packageName),
                    packageName = activity.packageName,
                    activityName = activity.name,
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun available(definition: EmulatorDefinition): Boolean =
        runCatching {
            val packageName = definition.packageName
            packageManager.getApplicationInfo(packageName, 0).enabled &&
                (packageManager.getLaunchIntentForPackage(packageName) != null ||
                    packageManager.getLeanbackLaunchIntentForPackage(packageName) != null ||
                    definition.attempts(LaunchOptions()).any { attempt ->
                        val activity = attempt.activity ?: return@any false
                        runCatching {
                            val info = packageManager.getActivityInfo(
                                android.content.ComponentName(packageName, activity), 0,
                            )
                            info.exported && info.enabled
                        }.getOrDefault(false)
                    } ||
                    packageManager.queryIntentActivities(
                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("content://probe/game"))
                            .setPackage(packageName), 0,
                    ).any { it.activityInfo.exported && it.activityInfo.enabled })
        }.getOrDefault(false)
}
