package com.rodrigomontenegro.retrorental.ui.onboarding

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rodrigomontenegro.retrorental.data.library.LibraryScanSummary
import com.rodrigomontenegro.retrorental.data.player.EmulatorDefinition
import com.rodrigomontenegro.retrorental.data.player.InstalledAppInfo
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.RomConflict
import com.rodrigomontenegro.retrorental.domain.RomConflictType
import com.rodrigomontenegro.retrorental.domain.RomResolution
import com.rodrigomontenegro.retrorental.domain.RomResolutionKind
import com.rodrigomontenegro.retrorental.domain.ShelfRules

enum class OnboardingPage {
    Welcome,
    Platforms,
    RomFolders,
    RomReview,
    Emulators,
    RentalRules,
    Ready,
}

@Composable
fun OnboardingScreen(
    page: OnboardingPage,
    pageNumber: Int,
    pageCount: Int,
    selectedPlatformIds: Set<String>,
    folderUris: Map<String, Set<String>>,
    scanSummary: LibraryScanSummary,
    pendingConflicts: List<RomConflict>,
    reviewedConflictCount: Int,
    installedEmulators: List<EmulatorDefinition>,
    launchableApps: List<InstalledAppInfo>,
    selectedPlayerIds: Map<String, String>,
    sampleRomUris: Map<String, String>,
    launchMessage: String?,
    onTogglePlatform: (String) -> Unit,
    onSetAllPlatforms: (Boolean) -> Unit,
    onAutoDetectRomFolders: (Uri) -> Unit,
    onFolderSelected: (String, Uri) -> Unit,
    onRemoveFolder: (String, String) -> Unit,
    onResolveConflict: (String, RomResolution) -> Unit,
    onSelectPlayer: (String, String) -> Unit,
    onTestPlayer: (String) -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        Text(
            text = "RETRO RENTAL",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
        )
        Text(
            text = "Paso $pageNumber de $pageCount",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.height(20.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (page) {
                OnboardingPage.Welcome -> WelcomePage()
                OnboardingPage.Platforms -> PlatformsPage(
                    selectedPlatformIds = selectedPlatformIds,
                    launchMessage = launchMessage,
                    onTogglePlatform = onTogglePlatform,
                    onSetAllPlatforms = onSetAllPlatforms,
                    onAutoDetectRomFolders = onAutoDetectRomFolders,
                )
                OnboardingPage.RomFolders -> RomFoldersPage(
                    selectedPlatformIds = selectedPlatformIds,
                    folderUris = folderUris,
                    scanSummary = scanSummary,
                    onFolderSelected = onFolderSelected,
                    onRemoveFolder = onRemoveFolder,
                    onRescan = onRescan,
                )
                OnboardingPage.RomReview -> RomReviewPage(
                    scanSummary = scanSummary,
                    conflicts = pendingConflicts,
                    reviewedConflictCount = reviewedConflictCount,
                    onResolve = onResolveConflict,
                )
                OnboardingPage.Emulators -> EmulatorsPage(
                    selectedPlatformIds = selectedPlatformIds,
                    installedEmulators = installedEmulators,
                    launchableApps = launchableApps,
                    selectedPlayerIds = selectedPlayerIds,
                    sampleRomUris = sampleRomUris,
                    launchMessage = launchMessage,
                    onSelectPlayer = onSelectPlayer,
                    onTestPlayer = onTestPlayer,
                )
                OnboardingPage.RentalRules -> RentalRulesPage()
                OnboardingPage.Ready -> ReadyPage(scanSummary, pendingConflicts.size, onFinish)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        ) {
            if (page != OnboardingPage.Welcome) {
                OutlinedButton(onClick = onBack) {
                    Text("Atrás")
                }
            }
            if (page != OnboardingPage.Ready) {
                Button(
                    onClick = onNext,
                    enabled = page != OnboardingPage.Platforms || selectedPlatformIds.isNotEmpty(),
                ) {
                    Text(if (page == OnboardingPage.Welcome) "Comenzar" else "Continuar")
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "Una colección enorme. Una selección posible.",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "RetroRental convierte tu biblioteca en un videoclub: cada semana ofrece una selección limitada, alquilás unos pocos juegos y los abrís con los emuladores que ya tenés.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        NoticeCard("No incluye ROMs, BIOS ni emuladores.")
        NoticeCard("Nunca elimina ni modifica tus archivos.")
        NoticeCard("La biblioteca completa queda fuera de la navegación cotidiana.")
    }
}

@Composable
private fun PlatformsPage(
    selectedPlatformIds: Set<String>,
    launchMessage: String?,
    onTogglePlatform: (String) -> Unit,
    onSetAllPlatforms: (Boolean) -> Unit,
    onAutoDetectRomFolders: (Uri) -> Unit,
) {
    val rootFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) onAutoDetectRomFolders(uri)
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                text = "Elegí tus consolas",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Podés detectarlas desde tu carpeta principal de ROMs o seleccionarlas manualmente.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
            )
            Button(
                onClick = { rootFolderPicker.launch(null) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Elegir carpeta de ROMs y detectar")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onSetAllPlatforms(true) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Todas")
                }
                OutlinedButton(
                    onClick = { onSetAllPlatforms(false) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Ninguna")
                }
            }
            launchMessage?.let {
                Text(
                    it,
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                selectedPlatformIds.size.toString() + " consolas seleccionadas",
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        items(InitialPlatforms.all, key = { it.id }) { platform ->
            Card(
                onClick = { onTogglePlatform(platform.id) },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = platform.id in selectedPlatformIds,
                        onCheckedChange = null,
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(platform.displayName, fontWeight = FontWeight.SemiBold)
                        Text(
                            platform.mediaDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RomFoldersPage(
    selectedPlatformIds: Set<String>,
    folderUris: Map<String, Set<String>>,
    scanSummary: LibraryScanSummary,
    onFolderSelected: (String, Uri) -> Unit,
    onRemoveFolder: (String, String) -> Unit,
    onRescan: () -> Unit,
) {
    var pendingPlatformId by remember { mutableStateOf<String?>(null) }
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val platformId = pendingPlatformId
        if (uri != null && platformId != null) {
            onFolderSelected(platformId, uri)
        }
        pendingPlatformId = null
    }

    val selectedPlatforms = InitialPlatforms.all.filter { it.id in selectedPlatformIds }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                text = "Carpetas de juegos",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Podés vincular una o varias carpetas para cada consola. Los permisos quedan guardados y se revisarán cambios al abrir la app.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
            )
        }

        items(selectedPlatforms, key = { it.id }) { platform ->
            val linkedFolders = folderUris[platform.id].orEmpty()
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(platform.displayName, fontWeight = FontWeight.Bold)
                            Text(
                                linkedFolders.size.toString() +
                                    if (linkedFolders.size == 1) {
                                        " carpeta vinculada"
                                    } else {
                                        " carpetas vinculadas"
                                    } +
                                    " · " +
                                    (scanSummary.filesPerPlatform[platform.id] ?: 0) +
                                    " archivos compatibles",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                pendingPlatformId = platform.id
                                folderPicker.launch(null)
                            },
                        ) {
                            Text(if (linkedFolders.isEmpty()) "Elegir carpeta" else "Agregar otra")
                        }
                    }

                    linkedFolders.forEach { uri ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = Uri.decode(uri).substringAfterLast('/'),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            OutlinedButton(onClick = { onRemoveFolder(platform.id, uri) }) {
                                Text("Quitar")
                            }
                        }
                    }
                }
            }
        }

        item { ScanSummaryCard(scanSummary) }
        item {
            OutlinedButton(
                onClick = onRescan,
                enabled = !scanSummary.isScanning && folderUris.values.any { it.isNotEmpty() },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (scanSummary.isScanning) "Escaneando…" else "Buscar cambios")
            }
        }
    }
}

@Composable
private fun RomReviewPage(
    scanSummary: LibraryScanSummary,
    conflicts: List<RomConflict>,
    reviewedConflictCount: Int,
    onResolve: (String, RomResolution) -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text(
                text = "Revisar versiones",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "La app sólo propone coincidencias. Vos decidís si son versiones, juegos distintos o archivos que deben ignorarse.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
            )
        }

        if (scanSummary.isScanning) {
            item {
                ScanSummaryCard(
                    summary = scanSummary,
                    detail = "Podés avanzar: el análisis seguirá en segundo plano y " +
                        "el resultado aparecerá en la sección ROMs.",
                )
            }
        } else if (conflicts.isEmpty()) {
            item {
                NoticeCard(
                    if (reviewedConflictCount > 0) {
                        "No quedan conflictos pendientes. " + reviewedConflictCount + " ya fueron revisados."
                    } else {
                        "No se encontraron posibles duplicados o versiones."
                    },
                )
            }
        } else {
            item {
                NoticeCard(
                    conflicts.size.toString() + " grupos necesitan revisión. " +
                        "Podés continuar y resolverlos más adelante.",
                )
            }
            items(conflicts, key = { it.id }) { conflict ->
                ConflictCard(conflict = conflict, onResolve = onResolve)
            }
        }
    }
}

@Composable
private fun ConflictCard(
    conflict: RomConflict,
    onResolve: (String, RomResolution) -> Unit,
) {
    var preferredId by rememberSaveable(conflict.id) {
        mutableStateOf(conflict.files.first().descriptor.id)
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = conflict.files.first().metadata.displayTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = conflictTypeLabel(conflict.type),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )

            conflict.files.forEach { file ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(file.descriptor.fileName, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = metadataLine(file),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = preferredId == file.descriptor.id,
                                onClick = { preferredId = file.descriptor.id },
                            )
                            Text("Versión preferida")
                            Spacer(modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = {
                                    onResolve(
                                        conflict.id,
                                        RomResolution(
                                            RomResolutionKind.KeepOnly,
                                            file.descriptor.id,
                                        ),
                                    )
                                },
                            ) {
                                Text("Usar sólo esta")
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onResolve(
                        conflict.id,
                        RomResolution(RomResolutionKind.GroupAsVersions, preferredId),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Conservar como versiones")
            }
            OutlinedButton(
                onClick = {
                    onResolve(
                        conflict.id,
                        RomResolution(RomResolutionKind.TreatSeparately),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Son juegos diferentes")
            }
            OutlinedButton(
                onClick = {
                    onResolve(
                        conflict.id,
                        RomResolution(RomResolutionKind.ReviewLater),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Resolver más adelante")
            }
        }
    }
}

private fun metadataLine(file: com.rodrigomontenegro.retrorental.domain.RomReviewFile): String {
    val parts = mutableListOf<String>()
    file.metadata.region?.let { parts += it }
    file.metadata.revision?.let { parts += "Rev. " + it }
    if (file.metadata.languages.isNotEmpty()) parts += file.metadata.languages.joinToString()
    if (file.metadata.modificationTags.isNotEmpty()) parts += file.metadata.modificationTags.joinToString()
    parts += formatSize(file.descriptor.size)
    if (file.descriptor.sha1 != null) parts += "hash verificado"
    return parts.joinToString(" · ")
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format("%.1f KB", bytes / 1024.0)
    else -> bytes.toString() + " B"
}

private fun conflictTypeLabel(type: RomConflictType): String = when (type) {
    RomConflictType.ExactDuplicate -> "Duplicado exacto"
    RomConflictType.PossibleModification -> "Posible hack, mod o traducción"
    RomConflictType.RegionalOrRevisionVariant -> "Variantes regionales o revisiones"
    RomConflictType.PossibleDuplicate -> "Posible duplicado"
}

@Composable
private fun ScanSummaryCard(
    summary: LibraryScanSummary,
    detail: String? = null,
) {
    if (!summary.isScanning) {
        NoticeCard(
            if (summary.totalFiles == 0) {
                "Todavía no se encontraron archivos compatibles."
            } else {
                summary.totalFiles.toString() + " juegos encontrados · " +
                    summary.newFiles + " nuevos · " +
                    summary.changedFiles + " modificados · " +
                    summary.missingFiles + " ausentes"
            },
        )
        return
    }

    val progress = summary.progress?.coerceIn(0f, 1f)
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                summary.progressStage ?: "Analizando biblioteca…",
                fontWeight = FontWeight.Bold,
            )
            if (progress == null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    (progress * 100).toInt().toString() + "%",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            summary.currentLocation?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            detail?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun EmulatorsPage(
    selectedPlatformIds: Set<String>,
    installedEmulators: List<EmulatorDefinition>,
    launchableApps: List<InstalledAppInfo>,
    selectedPlayerIds: Map<String, String>,
    sampleRomUris: Map<String, String>,
    launchMessage: String?,
    onSelectPlayer: (String, String) -> Unit,
    onTestPlayer: (String) -> Unit,
) {
    var expandedPlatformId by remember { mutableStateOf<String?>(null) }
    val platforms = InitialPlatforms.all.filter { it.id in selectedPlatformIds }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                text = "Elegir emuladores",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Detectamos plantillas conocidas, pero también podés elegir cualquier aplicación instalada. Al volver de la prueba, indicá si arrancó el juego.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
            )
        }

        items(platforms, key = { it.id }) { platform ->
            val compatible = installedEmulators.filter { platform.id in it.platformIds }
            val selectedId = selectedPlayerIds[platform.id]
            val selectedGeneric = selectedId
                ?.takeIf { it.startsWith("generic:") }
                ?.removePrefix("generic:")
                ?.let { packageName -> launchableApps.firstOrNull { it.packageName == packageName } }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(platform.displayName, fontWeight = FontWeight.Bold)

                    compatible.forEach { emulator ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selectedId == emulator.id,
                                onClick = { onSelectPlayer(platform.id, emulator.id) },
                            )
                            Column {
                                Text(emulator.displayName)
                                Text(
                                    if (emulator.launchStrategy.name == "OpenApplication") {
                                        "Requiere configurar el core para lanzamiento directo"
                                    } else {
                                        "Plantilla disponible para probar"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (selectedGeneric != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = true, onClick = null)
                            Column {
                                Text(selectedGeneric.label)
                                Text(
                                    selectedGeneric.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (selectedId != null && (selectedGeneric != null || compatible.any { it.id == selectedId })) {
                        com.rodrigomontenegro.retrorental.ui.LaunchEditor(platform.id, selectedId)
                    }
                    Box {
                        OutlinedButton(
                            onClick = { expandedPlatformId = platform.id },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Elegir otra aplicación instalada")
                        }
                        DropdownMenu(
                            expanded = expandedPlatformId == platform.id,
                            onDismissRequest = { expandedPlatformId = null },
                        ) {
                            launchableApps.forEach { app ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(app.label)
                                            Text(
                                                app.packageName,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSelectPlayer(platform.id, "generic:" + app.packageName)
                                        expandedPlatformId = null
                                    },
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onTestPlayer(platform.id) },
                        enabled = selectedId != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (sampleRomUris[platform.id] == null) {
                                "Abrir emulador"
                            } else {
                                "Probar con una ROM"
                            },
                        )
                    }
                }
            }
        }

        launchMessage?.let { message ->
            item { NoticeCard(message) }
        }
    }
}

@Composable
private fun RentalRulesPage() {
    val rules = ShelfRules()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text(
                text = "Reglas del videoclub",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Empezamos con el preset recomendado. Todo será configurable más adelante.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        item { RuleRow("Juegos ofrecidos", rules.offeredPerPlatform.toString() + " por consola") }
        item { RuleRow("Alquileres simultáneos", rules.maxActiveRentals.toString()) }
        item { RuleRow("Renovación", "Semanal") }
        item { RuleRow("Mismo género", "Máximo " + rules.maxSameGenrePerPlatform + " por consola") }
        item { RuleRow("Misma saga", "Máximo " + rules.maxSameFranchisePerPlatform + " por consola") }
        item { RuleRow("Terminados", "No vuelven salvo que lo permitas") }
        item { RuleRow("Abandonados", "Regresan después de 4 renovaciones") }
    }
}

@Composable
private fun ReadyPage(
    scanSummary: LibraryScanSummary,
    pendingConflictCount: Int,
    onFinish: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Text(
                text = "La biblioteca está preparada",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        item {
            Text(
                text = scanSummary.totalFiles.toString() +
                    " archivos están listos para la siguiente etapa.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (scanSummary.isScanning) {
            item {
                NoticeCard(
                    "El análisis continúa en segundo plano. Los resultados aparecerán en ROMs.",
                )
            }
        } else if (pendingConflictCount > 0) {
            item {
                NoticeCard(
                    pendingConflictCount.toString() +
                        " coincidencias quedaron pendientes y no participarán hasta revisarlas.",
                )
            }
        }
        item { NoticeCard("La selección será reproducible y priorizará juegos nunca ofrecidos.") }
        item { NoticeCard("Las variantes agrupadas ocuparán un solo lugar en la tienda.") }
        item { NoticeCard("El scraping se hará sólo para candidatos y juegos visibles.") }
        item {
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text("Entrar a la tienda")
            }
        }
    }
}

@Composable
private fun NoticeCard(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun RuleRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text(value, color = MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
