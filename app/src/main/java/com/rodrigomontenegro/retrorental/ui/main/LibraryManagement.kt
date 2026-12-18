package com.rodrigomontenegro.retrorental.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rodrigomontenegro.retrorental.data.library.LibraryScanSummary
import com.rodrigomontenegro.retrorental.domain.RomConflict
import com.rodrigomontenegro.retrorental.domain.RomConflictType
import com.rodrigomontenegro.retrorental.domain.RomResolution
import com.rodrigomontenegro.retrorental.domain.RomResolutionKind
import java.util.Locale

@Composable
fun LibraryManagement(
    scanSummary: LibraryScanSummary,
    pendingConflicts: List<RomConflict>,
    onRescan: () -> Unit,
    onResolve: (String, RomResolution) -> Unit,
) {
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
