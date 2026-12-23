package com.rodrigomontenegro.retrorental.data.diagnostics

import android.content.Context
import com.rodrigomontenegro.retrorental.data.player.LaunchStatus
import com.rodrigomontenegro.retrorental.data.player.Route
import android.net.Uri
import android.os.Build
import com.rodrigomontenegro.retrorental.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DiagnosticPlatform(
    val platformId: String,
    val romCount: Int,
    val folderCount: Int,
    val selectedPlayerId: String?,
)

data class DiagnosticEmulator(
    val id: String,
    val displayName: String,
    val packageName: String,
)

data class DiagnosticAssetPack(
    val id: String,
    val platformId: String,
    val region: String,
    val status: String,
)

data class DiagnosticReportInput(
    val launchStatus: LaunchStatus?,
    val launchRoute: Route?,
    val lastPlayer: String?,
    val platforms: List<DiagnosticPlatform>,
    val emulators: List<DiagnosticEmulator>,
    val pendingConflictCount: Int,
    val metadataProviderConfigured: Boolean,
    val retroAchievementsEnabled: Boolean,
    val assetPacks: List<DiagnosticAssetPack>,
)

class DeviceDiagnosticReport(private val context: Context) {
    suspend fun export(uri: Uri, input: DiagnosticReportInput): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val report = JSONObject()
                    .put("format", "retro-rental-device-report")
                    .put("formatVersion", 2)
                    .put("lastLaunch", JSONObject()
                        .put("player", input.lastPlayer ?: JSONObject.NULL)
                        .put("status", input.launchStatus?.name ?: JSONObject.NULL)
                        .put("route", input.launchRoute?.name ?: JSONObject.NULL),
                    )
                    .put("createdAtMillis", System.currentTimeMillis())
                    .put(
                        "app",
                        JSONObject()
                            .put("versionName", BuildConfig.VERSION_NAME)
                            .put("versionCode", BuildConfig.VERSION_CODE)
                            .put("buildType", BuildConfig.BUILD_TYPE),
                    )
                    .put(
                        "device",
                        JSONObject()
                            .put("manufacturer", Build.MANUFACTURER)
                            .put("brand", Build.BRAND)
                            .put("model", Build.MODEL)
                            .put("device", Build.DEVICE)
                            .put("androidRelease", Build.VERSION.RELEASE)
                            .put("sdkInt", Build.VERSION.SDK_INT),
                    )
                    .put(
                        "library",
                        JSONObject()
                            .put("platforms", JSONArray().apply {
                                input.platforms.sortedBy { it.platformId }.forEach { platform ->
                                    put(
                                        JSONObject()
                                            .put("platformId", platform.platformId)
                                            .put("romCount", platform.romCount)
                                            .put("folderCount", platform.folderCount)
                                            .put(
                                                "selectedPlayerId",
                                                platform.selectedPlayerId ?: JSONObject.NULL,
                                            ),
                                    )
                                }
                            })
                            .put("pendingConflictCount", input.pendingConflictCount),
                    )
                    .put(
                        "emulators",
                        JSONArray().apply {
                            input.emulators.sortedBy { it.id }.forEach { emulator ->
                                put(
                                    JSONObject()
                                        .put("id", emulator.id)
                                        .put("displayName", emulator.displayName)
                                        .put("packageName", emulator.packageName),
                                )
                            }
                        },
                    )
                    .put(
                        "services",
                        JSONObject()
                            .put(
                                "metadataProviderConfigured",
                                input.metadataProviderConfigured,
                            )
                            .put(
                                "retroAchievementsEnabled",
                                input.retroAchievementsEnabled,
                            ),
                    )
                    .put(
                        "physicalAssetPacks",
                        JSONArray().apply {
                            input.assetPacks.sortedBy { it.id }.forEach { pack ->
                                put(
                                    JSONObject()
                                        .put("id", pack.id)
                                        .put("platformId", pack.platformId)
                                        .put("region", pack.region)
                                        .put("status", pack.status),
                                )
                            }
                        },
                    )

                context.contentResolver.openOutputStream(uri, "wt")
                    ?.bufferedWriter()
                    ?.use { it.write(report.toString(2)) }
                    ?: error("No se pudo crear el informe")
            }
        }
}
