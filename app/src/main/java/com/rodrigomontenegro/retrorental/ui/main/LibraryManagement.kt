package com.rodrigomontenegro.retrorental.ui.main

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import java.util.Locale

@Composable
fun LibraryManagement(
    scanSummary: LibraryScanSummary,
    pendingConflicts: List<RomConflict>,
    selectedPlatformIds: Set<String>,
    folderUris: Map<String, Set<String>>,
    installedEmulators: List<EmulatorDefinition>,
    launchableApps: List<InstalledAppInfo>,
    selectedPlayerIds: Map<String, String>,
    launchMessage: String?,
    onRescan: () -> Unit,
    onTogglePlatform: (String) -> Unit,
    onFolderSelected: (String, Uri) -> Unit,
    onRemoveFolder: (String, String) -> Unit,
    onSelectPlayer: (String, String) -> Unit,
    onTestPlayer: (String) -> Unit,
    onResolve: (String, RomResolution) -> Unit,
) {
    var managePlatforms by rememberSaveable { mutableStateOf(false) }
    var platformQuery by rememberSaveable { mutableStateOf("") }
    var pendingPlatformId by remember { mutableStateOf<String?>(null) }
    var playerPickerPlatformId by remember { mutableStateOf<String?>(null) }
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val platformId = pendingPlatformId
        if (uri != null && platformId != null) onFolderSelected(platformId, uri)
        pendingPlatformId = null
    }
    val availablePlayerIds = installedEmulators.mapTo(mutableSetOf()) { it.id } +
        launchableApps.map { "generic:" + it.packageName }
    val unassignedPlatforms = InitialPlatforms.all.filter { platform ->
        platform.id in selectedPlatformIds &&
            scanSummary.filesPerPlatform.getOrDefault(platform.id, 0) > 0 &&
            selectedPlayerIds[platform.id] !in availablePlayerIds
    }

    val filteredPlatforms = remember(platformQuery) {
        val query = platformQuery.trim()
        if (query.isEmpty()) {
            InitialPlatforms.all
        } else {
            InitialPlatforms.all.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                    it.id.contains(query, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        scanSummary.totalFiles.toString() + " archivos detectados",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Nuevos: " + scanSummary.newFiles +
                            " · Cambiados: " + scanSummary.changedFiles +
                            " · Ausentes: " + scanSummary.missingFiles,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onRescan,
                        enabled = !scanSummary.isScanning,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (scanSummary.isScanning) "Buscando cambios…" else "Recargar biblioteca")
                    }
                }
            }
        }

        if (scanSummary.isScanning) {
            item {
                val progress = scanSummary.progress?.coerceIn(0f, 1f)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            scanSummary.progressStage
                                ?: "El análisis continúa en segundo plano",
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
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        scanSummary.currentLocation?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            "Podés salir de esta pantalla; los resultados aparecerán acá automáticamente.",
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        } else if (pendingConflicts.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "Análisis de duplicados terminado",
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            pendingConflicts.size.toString() +
                                " grupos requieren una decisión. Revisalos más abajo.",
                        )
                    }
                }
            }
        }

        if (unassignedPlatforms.isNotEmpty()) {
            item {
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Faltan emuladores por asignar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Estos juegos no podrán abrirse hasta elegir un emulador.",
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        unassignedPlatforms.forEach { platform ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    platform.displayName,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Button(
                                    onClick = {
                                        playerPickerPlatformId = platform.id
                                    },
                                ) {
                                    Text("Elegir")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { managePlatforms = !managePlatforms },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (managePlatforms) {
                        "Ocultar consolas"
                    } else {
                        "Administrar consolas (" + selectedPlatformIds.size + ")"
                    },
                )
            }
        }

        if (managePlatforms) {
            item {
                OutlinedTextField(
                    value = platformQuery,
                    onValueChange = { platformQuery = it },
                    label = { Text("Buscar consola o sistema") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            items(filteredPlatforms, key = { "platform-" + it.id }) { platform ->
                val selected = platform.id in selectedPlatformIds
                val linkedFolders = folderUris[platform.id].orEmpty()
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { onTogglePlatform(platform.id) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(platform.displayName, fontWeight = FontWeight.Bold)
                                Text(
                                    platform.mediaDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (selected) {
                            Text(
                                linkedFolders.size.toString() +
                                    if (linkedFolders.size == 1) {
                                        " carpeta de ROMs vinculada"
                                    } else {
                                        " carpetas de ROMs vinculadas"
                                    },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            linkedFolders.forEach { folder ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        Uri.decode(folder).substringAfterLast('/'),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    OutlinedButton(
                                        onClick = { onRemoveFolder(platform.id, folder) },
                                    ) {
                                        Text("Quitar")
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingPlatformId = platform.id
                                    folderPicker.launch(null)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (linkedFolders.isEmpty()) "Elegir carpeta" else "Agregar otra carpeta")
                            }
                            val selectedPlayerId = selectedPlayerIds[platform.id]
                            if (selectedPlayerId != null && (installedEmulators.any { it.id == selectedPlayerId } ||
                                launchableApps.any { "generic:" + it.packageName == selectedPlayerId })
                            ) {
                                com.rodrigomontenegro.retrorental.ui.LaunchEditor(platform.id, selectedPlayerId)
                            }
                            val selectedPlayerName = installedEmulators
                                .firstOrNull { it.id == selectedPlayerId }
                                ?.displayName
                                ?: launchableApps.firstOrNull {
                                    "generic:" + it.packageName == selectedPlayerId
                                }?.label
                                ?: "Sin emulador asignado"
                            Text(
                                "Emulador: " + selectedPlayerName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { playerPickerPlatformId = platform.id },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Elegir")
                                }
                                Button(
                                    onClick = { onTestPlayer(platform.id) },
                                    enabled = selectedPlayerId != null,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Probar")
                                }
                            }
                        }
                    }
                }
            }
        }

        launchMessage?.let { message ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Text(message, modifier = Modifier.padding(12.dp))
                }
            }
        }

        item {
            Text(
                if (pendingConflicts.isEmpty()) {
                    "No hay versiones pendientes de revisión"
                } else {
                    pendingConflicts.size.toString() + " grupos necesitan una decisión"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(pendingConflicts, key = { it.id }) { conflict ->
            LibraryConflictCard(conflict = conflict, onResolve = onResolve)
        }
    }

    playerPickerPlatformId?.let { platformId ->
        EmulatorPickerDialog(
            platformId = platformId,
            installedEmulators = installedEmulators,
            launchableApps = launchableApps,
            onDismiss = { playerPickerPlatformId = null },
            onSelect = { playerId ->
                onSelectPlayer(platformId, playerId)
                playerPickerPlatformId = null
            },
        )
    }
}

@Composable
private fun EmulatorPickerDialog(
    platformId: String,
    installedEmulators: List<EmulatorDefinition>,
    launchableApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var query by rememberSaveable(platformId) { mutableStateOf("") }
    val known = installedEmulators.filter { platformId in it.platformIds }
    val apps = launchableApps.filter {
        query.isBlank() ||
            it.label.contains(query, ignoreCase = true) ||
            it.packageName.contains(query, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegir emulador") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar aplicación") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(known, key = { "known-" + it.id }) { emulator ->
                        OutlinedButton(
                            onClick = { onSelect(emulator.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(emulator.displayName)
                        }
                    }
                    items(apps, key = { "app-" + it.packageName }) { app ->
                        OutlinedButton(
                            onClick = { onSelect("generic:" + app.packageName) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(app.label)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun LibraryConflictCard(
    conflict: RomConflict,
    onResolve: (String, RomResolution) -> Unit,
) {
    var selectedRomId by rememberSaveable(conflict.id) {
        mutableStateOf(conflict.files.first().descriptor.id)
    }

    Card(
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                conflict.files.first().metadata.displayTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                conflict.type.displayName(),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )

            conflict.files.forEach { file ->
                val metadata = file.metadata
                val details = buildList {
                    metadata.region?.let(::add)
                    metadata.revision?.let { add("Rev. " + it) }
                    if (metadata.languages.isNotEmpty()) add(metadata.languages.joinToString())
                    if (metadata.modificationTags.isNotEmpty()) {
                        add(metadata.modificationTags.joinToString())
                    }
                    add(formatBytes(file.descriptor.size))
                }.joinToString(" · ")

                Card(
                    onClick = { selectedRomId = file.descriptor.id },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(
                            selected = selectedRomId == file.descriptor.id,
                            onClick = { selectedRomId = file.descriptor.id },
                        )
                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(file.descriptor.fileName, fontWeight = FontWeight.SemiBold)
                            Text(
                                details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            file.descriptor.sha1?.let {
                                Text(
                                    "SHA-1 " + it.take(12) + "…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onResolve(
                        conflict.id,
                        RomResolution(RomResolutionKind.KeepOnly, selectedRomId),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Usar sólo la versión seleccionada")
            }
            OutlinedButton(
                onClick = {
                    onResolve(
                        conflict.id,
                        RomResolution(RomResolutionKind.GroupAsVersions, selectedRomId),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Agrupar como versiones")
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
                Text("Mantener como juegos distintos")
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
                Text("Ignorar por ahora")
            }
        }
    }
}

private fun RomConflictType.displayName(): String = when (this) {
    RomConflictType.ExactDuplicate -> "Archivos posiblemente idénticos"
    RomConflictType.PossibleModification -> "Posible hack, mod o traducción"
    RomConflictType.RegionalOrRevisionVariant -> "Regiones o revisiones diferentes"
    RomConflictType.PossibleDuplicate -> "Posible duplicado"
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L ->
        String.format(Locale.ROOT, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L ->
        String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L ->
        String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
    else -> bytes.toString() + " B"
}
