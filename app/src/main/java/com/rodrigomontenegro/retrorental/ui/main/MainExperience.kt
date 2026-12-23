package com.rodrigomontenegro.retrorental.ui.main

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.rodrigomontenegro.retrorental.data.achievements.RetroAchievementsUiState
import com.rodrigomontenegro.retrorental.data.assets.PhysicalAssetPack
import com.rodrigomontenegro.retrorental.data.library.LibraryScanSummary
import com.rodrigomontenegro.retrorental.data.metadata.GameMetadata
import com.rodrigomontenegro.retrorental.data.metadata.MetadataLoadState
import com.rodrigomontenegro.retrorental.data.metadata.MetadataLoadStatus
import com.rodrigomontenegro.retrorental.data.player.EmulatorDefinition
import com.rodrigomontenegro.retrorental.data.player.InstalledAppInfo
import com.rodrigomontenegro.retrorental.data.store.LibraryGame
import com.rodrigomontenegro.retrorental.data.theme.ThemeDefinition
import com.rodrigomontenegro.retrorental.data.update.AppUpdateInfo
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.RentalSettings
import com.rodrigomontenegro.retrorental.domain.RentalStoreState
import com.rodrigomontenegro.retrorental.domain.ReturnOutcome
import com.rodrigomontenegro.retrorental.domain.RomConflict
import com.rodrigomontenegro.retrorental.domain.RomResolution
import com.rodrigomontenegro.retrorental.ui.theme.ThemeSettings

private enum class MainSection { Rentals, Store, Library, Settings }

@Composable
fun MainExperience(
    games: List<LibraryGame>,
    rentalState: RentalStoreState,
    scanSummary: LibraryScanSummary,
    metadataByGameId: Map<String, GameMetadata>,
    metadataQueuedCount: Int,
    metadataStates: Map<String, MetadataLoadState>,
    metadataProviderConfigured: Boolean,
    rentalSettings: RentalSettings,
    rentalsThisVisit: Int,
    pendingConflicts: List<RomConflict>,
    selectedPlatformIds: Set<String>,
    folderUris: Map<String, Set<String>>,
    installedEmulators: List<EmulatorDefinition>,
    launchableApps: List<InstalledAppInfo>,
    selectedPlayerIds: Map<String, String>,
    launchMessage: String?,
    retroAchievements: RetroAchievementsUiState,
    physicalAssetPacks: List<PhysicalAssetPack>,
    appUpdate: AppUpdateInfo,
    themes: List<ThemeDefinition>,
    selectedTheme: ThemeDefinition,
    message: String?,
    onRent: (String) -> Unit,
    onPlay: (String) -> Unit,
    onReturn: (String, ReturnOutcome) -> Unit,
    onSetReplayEnabled: (String, Boolean) -> Unit,
    onRescan: () -> Unit,
    onStartStoreVisit: () -> Unit,
    installationId: suspend () -> String?,
    configureMetadata: (String) -> Unit,
    onUpdateSettings: (RentalSettings) -> Unit,
    onResolveConflict: (String, RomResolution) -> Unit,
    onTogglePlatform: (String) -> Unit,
    onFolderSelected: (String, Uri) -> Unit,
    onRemoveFolder: (String, String) -> Unit,
    onSelectPlayer: (String, String) -> Unit,
    onTestPlayer: (String) -> Unit,
    onConnectRetroAchievements: (String, String) -> Unit,
    onDisconnectRetroAchievements: () -> Unit,
    onRefreshRetroAchievements: () -> Unit,
    onRefreshGameMetadata: (String) -> Unit,
    onImportPhysicalAssetPack: (Uri) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDownload: () -> Unit,
    onExportDeviceDiagnostic: (Uri) -> Unit,
    onExportAppBackup: (Uri) -> Unit,
    onImportAppBackup: (Uri) -> Unit,
    onSelectTheme: (String) -> Unit,
    onImportTheme: (Uri) -> Unit,
    onExportTheme: (Uri) -> Unit,
    onCreateTheme: (
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
    ) -> Unit,
) {
    var section by remember { mutableStateOf(MainSection.Rentals) }
    var tripNumber by remember { mutableIntStateOf(0) }
    val navigateTo: (MainSection) -> Unit = { target ->
        if (target != section) {
            section = target
            tripNumber += 1
        }
    }
    var returningGame by remember { mutableStateOf<LibraryGame?>(null) }
    val gamesById = remember(games) { games.associateBy { it.id } }
    val physicalPacksByPlatform = remember(physicalAssetPacks) {
        physicalAssetPacks.groupBy { it.platformId }.mapValues { (_, packs) ->
            packs.firstOrNull { it.region.equals("global", ignoreCase = true) }
                ?: packs.first()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    "RETRO RENTAL",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    when (section) {
                        MainSection.Rentals -> "Mis alquileres"
                        MainSection.Store -> "Mostrador"
                        MainSection.Library -> "Biblioteca"
                        MainSection.Settings -> "Reglas del videoclub"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(onClick = onRescan, enabled = !scanSummary.isScanning) {
                Text(if (scanSummary.isScanning) "Buscando…" else "Actualizar")
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionButton(
                label = "En casa",
                selected = section == MainSection.Rentals,
                onClick = { navigateTo(MainSection.Rentals) },
            )
            SectionButton(
                label = "Tienda",
                selected = section == MainSection.Store,
                onClick = {
                    if (section != MainSection.Store) {
                        onStartStoreVisit()
                        navigateTo(MainSection.Store)
                    }
                },
            )
            SectionButton(
                label = "Roms",
                selected = section == MainSection.Library,
                onClick = { navigateTo(MainSection.Library) },
            )
            SectionButton(
                label = "Reglas",
                selected = section == MainSection.Settings,
                onClick = { navigateTo(MainSection.Settings) },
            )
        }

        TravelStrip(tripNumber = tripNumber)

        if (metadataQueuedCount > 0) {
            Text(
                text = metadataQueuedCount.toString() + " juegos visibles esperan información",
                modifier = Modifier.padding(top = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }

        message?.let {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(it, modifier = Modifier.padding(12.dp))
            }
        }

        AnimatedContent(
            targetState = section,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "main-section",
            modifier = Modifier.weight(1f),
        ) { target ->
            when (target) {
                MainSection.Rentals -> RentalsPage(
                    rentalState = rentalState,
                    gamesById = gamesById,
                    metadataByGameId = metadataByGameId,
                    metadataStates = metadataStates,
                    metadataProviderConfigured = metadataProviderConfigured,
                    physicalPacksByPlatform = physicalPacksByPlatform,
                    onRefreshGameMetadata = onRefreshGameMetadata,
                    onPlay = onPlay,
                    onReturn = { id -> returningGame = gamesById[id] },
                    onSetReplayEnabled = onSetReplayEnabled,
                )
                MainSection.Store -> StorePage(
                    stockIds = rentalState.stockGameIds,
                    activeIds = rentalState.activeRentals.mapTo(mutableSetOf()) { it.gameId },
                    gamesById = gamesById,
                    metadataByGameId = metadataByGameId,
                    metadataStates = metadataStates,
                    metadataProviderConfigured = metadataProviderConfigured,
                    physicalPacksByPlatform = physicalPacksByPlatform,
                    onRefreshGameMetadata = onRefreshGameMetadata,
                    maxActiveRentals = rentalSettings.maxActiveRentals,
                    rentalsRemainingThisVisit =
                        (rentalSettings.maxRentalsPerVisit - rentalsThisVisit).coerceAtLeast(0),
                    onRent = onRent,
                )
                MainSection.Library -> LibraryManagement(
                    scanSummary = scanSummary,
                    pendingConflicts = pendingConflicts,
                    selectedPlatformIds = selectedPlatformIds,
                    folderUris = folderUris,
                    installedEmulators = installedEmulators,
                    launchableApps = launchableApps,
                    selectedPlayerIds = selectedPlayerIds,
                    launchMessage = launchMessage,
                    onRescan = onRescan,
                    onTogglePlatform = onTogglePlatform,
                    onFolderSelected = onFolderSelected,
                    onRemoveFolder = onRemoveFolder,
                    onSelectPlayer = onSelectPlayer,
                    onTestPlayer = onTestPlayer,
                    onResolve = onResolveConflict,
                )
                MainSection.Settings -> SettingsPage(
                    settings = rentalSettings,
                    selectedPlatformIds = selectedPlatformIds,
                    retroAchievements = retroAchievements,
                    physicalAssetPacks = physicalAssetPacks,
                    appUpdate = appUpdate,
                    themes = themes,
                    selectedTheme = selectedTheme,
                    installationId = installationId,
                    configureMetadata = configureMetadata,
                    metadataConfigured = metadataProviderConfigured,
                    onUpdate = onUpdateSettings,
                    onConnectRetroAchievements = onConnectRetroAchievements,
                    onDisconnectRetroAchievements = onDisconnectRetroAchievements,
                    onRefreshRetroAchievements = onRefreshRetroAchievements,
                    onImportPhysicalAssetPack = onImportPhysicalAssetPack,
                    onCheckForUpdates = onCheckForUpdates,
                    onOpenUpdateDownload = onOpenUpdateDownload,
                    onExportDeviceDiagnostic = onExportDeviceDiagnostic,
                    onExportAppBackup = onExportAppBackup,
                    onImportAppBackup = onImportAppBackup,
                    onSelectTheme = onSelectTheme,
                    onImportTheme = onImportTheme,
                    onExportTheme = onExportTheme,
                    onCreateTheme = onCreateTheme,
                )
            }
        }

        HorizontalDivider()
        Text(
            text = rentalState.activeRentals.size.toString() + " de " +
                rentalSettings.maxActiveRentals + " juegos alquilados",
            modifier = Modifier.padding(top = 10.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }

    returningGame?.let { game ->
        ReturnDialog(
            game = game,
            onDismiss = { returningGame = null },
            onOutcome = { outcome ->
                onReturn(game.id, outcome)
                returningGame = null
            },
        )
    }
}

@Composable
private fun RentalsPage(
    rentalState: RentalStoreState,
    gamesById: Map<String, LibraryGame>,
    metadataByGameId: Map<String, GameMetadata>,
    metadataStates: Map<String, MetadataLoadState>,
    metadataProviderConfigured: Boolean,
    physicalPacksByPlatform: Map<String, PhysicalAssetPack>,
    onPlay: (String) -> Unit,
    onReturn: (String) -> Unit,
    onSetReplayEnabled: (String, Boolean) -> Unit,
    onRefreshGameMetadata: (String) -> Unit,
) {
    val rentals = rentalState.activeRentals.mapNotNull { gamesById[it.gameId] }
    val latestHistory = rentalState.history
        .asReversed()
        .distinctBy { it.gameId }
        .mapNotNull { entry -> gamesById[entry.gameId]?.let { entry to it } }

    if (rentals.isEmpty() && latestHistory.isEmpty()) {
        EmptyPage(
            title = "Todavía no alquilaste ningún juego",
            detail = "Entrá a la tienda, elegí entre la selección semanal y llevate algunos.",
        )
        return
    }

    LazyColumn(
        modifier = Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (rentals.isEmpty()) {
            item {
                Text(
                    "No hay juegos alquilados en este momento.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            item {
                Text(
                    "Alquilados",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(rentals, key = { "active-" + it.id }) { game ->
                GameCard(
                    game = game,
                    metadata = metadataByGameId[game.id],
                    metadataState = metadataStates[game.id],
                    metadataProviderConfigured = metadataProviderConfigured,
                    physicalAssetPack = physicalPacksByPlatform[game.platformId],
                    onRefreshMetadata = { onRefreshGameMetadata(game.id) },
                ) {
                    Button(onClick = { onPlay(game.id) }) { Text("Jugar") }
                    OutlinedButton(onClick = { onReturn(game.id) }) { Text("Devolver") }
                }
            }
        }

        if (latestHistory.isNotEmpty()) {
            item {
                Text(
                    "Historial",
                    modifier = Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(latestHistory, key = { "history-" + it.first.gameId }) { (entry, game) ->
                val progress = rentalState.progress[game.id]
                GameCard(
                    game = game,
                    metadata = metadataByGameId[game.id],
                    metadataState = metadataStates[game.id],
                    metadataProviderConfigured = metadataProviderConfigured,
                    physicalAssetPack = physicalPacksByPlatform[game.platformId],
                    onRefreshMetadata = { onRefreshGameMetadata(game.id) },
                ) {
                    Text(
                        when (entry.outcome) {
                            ReturnOutcome.Completed -> "Terminado"
                            ReturnOutcome.Abandoned -> "Abandonado"
                            ReturnOutcome.Unfinished -> "Devuelto"
                        },
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    if (entry.outcome == ReturnOutcome.Completed) {
                        OutlinedButton(
                            onClick = {
                                onSetReplayEnabled(
                                    game.id,
                                    !(progress?.replayEnabled ?: false),
                                )
                            },
                        ) {
                            Text(
                                if (progress?.replayEnabled == true) {
                                    "No volver a ofrecer"
                                } else {
                                    "Permitir replay"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorePage(
    stockIds: List<String>,
    activeIds: Set<String>,
    gamesById: Map<String, LibraryGame>,
    metadataByGameId: Map<String, GameMetadata>,
    metadataStates: Map<String, MetadataLoadState>,
    metadataProviderConfigured: Boolean,
    physicalPacksByPlatform: Map<String, PhysicalAssetPack>,
    maxActiveRentals: Int,
    rentalsRemainingThisVisit: Int,
    onRent: (String) -> Unit,
    onRefreshGameMetadata: (String) -> Unit,
) {
    val stock = stockIds.mapNotNull(gamesById::get)
    val freeRentalSlots = (maxActiveRentals - activeIds.size).coerceAtLeast(0)
    val availableThisVisit = minOf(freeRentalSlots, rentalsRemainingThisVisit)
    if (stock.isEmpty()) {
        EmptyPage(
            title = "No hay juegos en el mostrador",
            detail = "Agregá ROMs compatibles o actualizá la biblioteca para preparar la selección.",
        )
        return
    }

    LazyColumn(
        modifier = Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        if (availableThisVisit > 0) {
                            "Podés llevar $availableThisVisit juego" +
                                if (availableThisVisit == 1) "" else "s"
                        } else {
                            "No podés retirar más juegos en esta visita"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "$rentalsRemainingThisVisit por límite de visita · " +
                            "$freeRentalSlots lugares libres en casa",
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        items(stock, key = { it.id }) { game ->
            val rented = game.id in activeIds
            GameCard(
                game = game,
                metadata = metadataByGameId[game.id],
                metadataState = metadataStates[game.id],
                metadataProviderConfigured = metadataProviderConfigured,
                physicalAssetPack = physicalPacksByPlatform[game.platformId],
                onRefreshMetadata = { onRefreshGameMetadata(game.id) },
            ) {
                Button(
                    onClick = { onRent(game.id) },
                    enabled = !rented &&
                        activeIds.size < maxActiveRentals &&
                        rentalsRemainingThisVisit > 0,
                ) {
                    Text(if (rented) "Alquilado" else "Alquilar")
                }
            }
        }
    }
}

@Composable
private fun GameCard(
    game: LibraryGame,
    metadata: GameMetadata?,
    metadataState: MetadataLoadState?,
    metadataProviderConfigured: Boolean,
    physicalAssetPack: PhysicalAssetPack?,
    onRefreshMetadata: () -> Unit,
    actions: @Composable () -> Unit,
) {
    var showDetails by remember(game.id) { mutableStateOf(false) }
    val platformName = InitialPlatforms.all
        .firstOrNull { it.id == game.platformId }
        ?.displayName ?: game.platformId.uppercase()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GameCover(
                title = game.title,
                boxArtUrl = metadata?.boxArtUrl,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    game.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    platformName,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
                val details = listOfNotNull(
                    metadata?.primaryGenre,
                    metadata?.releaseYear?.toString(),
                    metadata?.developer,
                ).joinToString(" · ")
                Text(
                    text = when (metadataState?.status) {
                        MetadataLoadStatus.Loading -> "Descargando ficha…"
                        MetadataLoadStatus.Queued -> "Ficha en espera"
                        MetadataLoadStatus.Failed -> "No se pudo descargar la ficha"
                        else -> details.ifBlank { "Sin metadata todavía" }
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = { showDetails = true }) {
                    Text("Ver ficha")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { actions() }
            }
        }
    }

    if (showDetails) {
        GameDetailsDialog(
            game = game,
            platformName = platformName,
            metadata = metadata,
            metadataState = metadataState,
            metadataProviderConfigured = metadataProviderConfigured,
            physicalAssetPack = physicalAssetPack,
            onRefreshMetadata = onRefreshMetadata,
            onDismiss = { showDetails = false },
        )
    }
}

@Composable
private fun GameDetailsDialog(
    game: LibraryGame,
    platformName: String,
    metadata: GameMetadata?,
    metadataState: MetadataLoadState?,
    metadataProviderConfigured: Boolean,
    physicalAssetPack: PhysicalAssetPack?,
    onRefreshMetadata: () -> Unit,
    onDismiss: () -> Unit,
) {
    val facts = listOfNotNull(
        metadata?.primaryGenre?.takeIf { it.isNotBlank() }?.let { "Género" to it },
        metadata?.franchise?.takeIf { it.isNotBlank() }?.let { "Saga" to it },
        metadata?.developer?.takeIf { it.isNotBlank() }?.let { "Desarrollador" to it },
        metadata?.publisher?.takeIf { it.isNotBlank() }?.let { "Distribuidora" to it },
        metadata?.releaseYear?.let { "Año" to it.toString() },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    metadata?.title?.takeIf { it.isNotBlank() } ?: game.title,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    platformName,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    GameCover(
                        title = game.title,
                        boxArtUrl = metadata?.boxArtUrl,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (facts.isEmpty()) {
                            Text(
                                "La información todavía no fue descargada.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            facts.forEach { (label, value) ->
                                Column {
                                    Text(
                                        label.uppercase(),
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(value, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                physicalAssetPack?.let { pack ->
                    PhysicalAssetGallery(pack)
                }
                Text(
                    metadata?.description
                        ?.takeIf { it.isNotBlank() }
                        ?: "Todavía no hay una sinopsis disponible.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                metadata?.provider?.takeIf { it.isNotBlank() }?.let { provider ->
                    Text(
                        "Información: " + provider,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                metadataState?.message?.let { error ->
                    Text(
                        error,
                        color = if (metadataState.status == MetadataLoadStatus.Failed) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        dismissButton = {
            if (metadataProviderConfigured) {
                TextButton(
                    onClick = onRefreshMetadata,
                    enabled = metadataState?.status != MetadataLoadStatus.Loading,
                ) {
                    Text(
                        when (metadataState?.status) {
                            MetadataLoadStatus.Failed -> "Reintentar"
                            MetadataLoadStatus.Loading -> "Descargando…"
                            else -> "Actualizar ficha"
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun PhysicalAssetGallery(pack: PhysicalAssetPack) {
    val visibleAssets = listOfNotNull(
        pack.assetUrl("caseClosed")?.let { Triple("caseClosed", "Caja", it) },
        pack.assetUrl("mediumFront")?.let {
            Triple("mediumFront", "Cartucho o disco", it)
        },
        (
            pack.assetUrl("consoleThreeQuarter")
                ?: pack.assetUrl("consoleFront")
                ?: pack.assetUrl("console")
        )?.let { Triple("console", "Consola", it) },
        (
            pack.assetUrl("controllerFront")
                ?: pack.assetUrl("controller")
        )?.let { Triple("controller", "Control", it) },
    ).distinctBy { it.third }.take(2)

    if (visibleAssets.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "OBJETOS FÍSICOS · " + pack.name,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            visibleAssets.forEach { (_, label, url) ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    SubcomposeAsyncImage(
                        model = url,
                        contentDescription = label + " de " + pack.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentScale = ContentScale.Fit,
                        loading = { CoverPlaceholder() },
                        error = { CoverPlaceholder() },
                    )
                }
            }
        }
        Text(
            "Pack comunitario sin verificar · " + pack.attribution + " · " + pack.license,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun GameCover(
    title: String,
    boxArtUrl: String?,
) {
    Surface(
        modifier = Modifier
            .width(84.dp)
            .height(112.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (boxArtUrl.isNullOrBlank()) {
            CoverPlaceholder()
        } else {
            SubcomposeAsyncImage(
                model = boxArtUrl,
                contentDescription = "Carátula de $title",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Fit,
                loading = { CoverPlaceholder() },
                error = { CoverPlaceholder() },
            )
        }
    }
}

@Composable
private fun CoverPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "CARÁTULA\\nPENDIENTE",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun EmptyPage(title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 36.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            detail,
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReturnDialog(
    game: LibraryGame,
    onDismiss: () -> Unit,
    onOutcome: (ReturnOutcome) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Devolver " + game.title) },
        text = { Text("¿Cómo terminó este alquiler? Esto determina cuándo podrá volver a aparecer.") },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = { onOutcome(ReturnOutcome.Completed) }) {
                    Text("Lo terminé")
                }
                TextButton(onClick = { onOutcome(ReturnOutcome.Abandoned) }) {
                    Text("Lo abandoné")
                }
                TextButton(onClick = { onOutcome(ReturnOutcome.Unfinished) }) {
                    Text("Sólo devolver")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun TravelStrip(tripNumber: Int) {
    val progress = remember { Animatable(-0.15f) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(tripNumber) {
        if (tripNumber == 0) return@LaunchedEffect
        visible = true
        progress.snapTo(-0.15f)
        progress.animateTo(
            targetValue = 1.15f,
            animationSpec = tween(durationMillis = 700, easing = LinearEasing),
        )
        visible = false
    }

    AnimatedVisibility(visible = visible) {
        val roadColor = MaterialTheme.colorScheme.outlineVariant
        val carColor = MaterialTheme.colorScheme.primary
        val windowColor = MaterialTheme.colorScheme.primaryContainer
        val wheelColor = MaterialTheme.colorScheme.onSurface
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(top = 4.dp),
        ) {
            val roadY = size.height * 0.78f
            drawLine(
                color = roadColor,
                start = Offset(0f, roadY),
                end = Offset(size.width, roadY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )

            val carWidth = 44.dp.toPx()
            val carHeight = 13.dp.toPx()
            val carX = (size.width + carWidth) * progress.value - carWidth
            val carY = roadY - carHeight - 3.dp.toPx()
            drawRoundRect(
                color = carColor,
                topLeft = Offset(carX, carY),
                size = Size(carWidth, carHeight),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            drawRoundRect(
                color = windowColor,
                topLeft = Offset(carX + 13.dp.toPx(), carY - 7.dp.toPx()),
                size = Size(20.dp.toPx(), 9.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
            val wheelRadius = 4.dp.toPx()
            val wheelY = carY + carHeight
            drawCircle(
                color = wheelColor,
                radius = wheelRadius,
                center = Offset(carX + 10.dp.toPx(), wheelY),
            )
            drawCircle(
                color = wheelColor,
                radius = wheelRadius,
                center = Offset(carX + 34.dp.toPx(), wheelY),
            )
        }
    }
}

@Composable
private fun SectionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(onClick = onClick) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick) { Text(label) }
    }
}

@Composable
private fun SettingsPage(
    metadataConfigured: Boolean,
    settings: RentalSettings,
    selectedPlatformIds: Set<String>,
    retroAchievements: RetroAchievementsUiState,
    physicalAssetPacks: List<PhysicalAssetPack>,
    appUpdate: AppUpdateInfo,
    themes: List<ThemeDefinition>,
    selectedTheme: ThemeDefinition,
    installationId: suspend () -> String?,
    configureMetadata: (String) -> Unit,
    onUpdate: (RentalSettings) -> Unit,
    onConnectRetroAchievements: (String, String) -> Unit,
    onDisconnectRetroAchievements: () -> Unit,
    onRefreshRetroAchievements: () -> Unit,
    onImportPhysicalAssetPack: (Uri) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDownload: () -> Unit,
    onExportDeviceDiagnostic: (Uri) -> Unit,
    onExportAppBackup: (Uri) -> Unit,
    onImportAppBackup: (Uri) -> Unit,
    onSelectTheme: (String) -> Unit,
    onImportTheme: (Uri) -> Unit,
    onExportTheme: (Uri) -> Unit,
    onCreateTheme: (
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
        String,
    ) -> Unit,
) {
    var raUsername by rememberSaveable(retroAchievements.username) {
        mutableStateOf(retroAchievements.username)
    }
    var raApiKey by rememberSaveable { mutableStateOf("") }

    val physicalPackImporter = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportPhysicalAssetPack(uri) }
    val backupExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onExportAppBackup(uri) }
    val diagnosticExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onExportDeviceDiagnostic(uri) }
    val backupImporter = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportAppBackup(uri) }

    LazyColumn(
        modifier = Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            var grant by remember { mutableStateOf("") }
            var id by remember { mutableStateOf("Generando identificador…") }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                id = installationId() ?: "No se pudo acceder a Android Keystore"
            }
            Column {
                Text("ScreenScraper", style = MaterialTheme.typography.titleMedium)
                Text("Compartí este identificador con el administrador para obtener acceso. Al activar, se enviarán nombre, tamaño, plataforma y SHA-1 de los juegos consultados.")
                androidx.compose.foundation.text.selection.SelectionContainer { Text(id) }
                OutlinedTextField(
                    value = grant,
                    onValueChange = { grant = it.trim() },
                    label = { Text("Código de autorización") },
                    singleLine = true,
                )
                TextButton(
                    enabled = grant.matches(Regex("[A-Za-z0-9+/]{43}=")),
                    onClick = { configureMetadata(grant); grant = "" },
                ) { Text("Guardar y verificar al consultar una ficha") }
                if (metadataConfigured) {
                    TextButton(onClick = { configureMetadata("") }) { Text("Desactivar ScreenScraper") }
                }
            }
        }
        item {
            Text(
                "Actualizaciones",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Versión instalada: " + appUpdate.currentVersion +
                    (appUpdate.latestVersion?.let { " · Última: " + it } ?: ""),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 3.dp, bottom = 8.dp),
            )
            appUpdate.message?.let { status ->
                Text(
                    status,
                    color = if (appUpdate.downloadUrl != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCheckForUpdates,
                    enabled = !appUpdate.isChecking,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (appUpdate.isChecking) "Buscando…" else "Buscar versión")
                }
                if (appUpdate.downloadUrl != null) {
                    Button(
                        onClick = onOpenUpdateDownload,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Descargar " + appUpdate.latestVersion.orEmpty())
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = {
                    diagnosticExporter.launch(
                        "RetroRental-device-report-" +
                            System.currentTimeMillis() + ".json",
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Exportar informe de compatibilidad")
            }
            Text(
                "Incluye modelo, Android, cantidades y emuladores detectados. " +
                    "No incluye rutas, nombres de ROMs, hashes ni credenciales.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 5.dp, bottom = 8.dp),
            )
        }
        item {
            Text(
                "Los cambios regeneran el mostrador actual.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        item {
            SettingCounter(
                "Juegos por consola",
                settings.offeredPerPlatform,
                1,
                25,
            ) { onUpdate(settings.copy(offeredPerPlatform = it)) }
        }
        selectedPlatformIds
            .mapNotNull { id -> InitialPlatforms.all.firstOrNull { it.id == id } }
            .sortedBy { it.displayName }
            .forEach { platform ->
                item(key = "stock-" + platform.id) {
                    Column {
                        SettingCounter(
                            platform.displayName,
                            settings.offeredPerPlatformOverrides[platform.id]
                                ?: settings.offeredPerPlatform,
                            1,
                            25,
                        ) { value ->
                            onUpdate(
                                settings.copy(
                                    offeredPerPlatformOverrides =
                                        settings.offeredPerPlatformOverrides +
                                            (platform.id to value),
                                ),
                            )
                        }
                        if (platform.id in settings.offeredPerPlatformOverrides) {
                            TextButton(
                                onClick = {
                                    onUpdate(
                                        settings.copy(
                                            offeredPerPlatformOverrides =
                                                settings.offeredPerPlatformOverrides -
                                                    platform.id,
                                        ),
                                    )
                                },
                            ) {
                                Text("Usar valor general")
                            }
                        }
                    }
                }
            }
        item {
            SettingCounter(
                "Alquileres simultáneos",
                settings.maxActiveRentals,
                1,
                10,
            ) { onUpdate(settings.copy(maxActiveRentals = it)) }
        }
        item {
            SettingCounter(
                "Juegos por visita",
                settings.maxRentalsPerVisit,
                1,
                10,
            ) { onUpdate(settings.copy(maxRentalsPerVisit = it)) }
        }
        item {
            SettingCounter(
                "Renovación cada (días)",
                settings.refreshEveryDays,
                1,
                365,
            ) { onUpdate(settings.copy(refreshEveryDays = it)) }
        }
        item {
            SettingCounter(
                "Máximo del mismo género",
                settings.maxSameGenrePerPlatform,
                1,
                10,
            ) { onUpdate(settings.copy(maxSameGenrePerPlatform = it)) }
        }
        item {
            SettingCounter(
                "Máximo de la misma saga",
                settings.maxSameFranchisePerPlatform,
                1,
                10,
            ) { onUpdate(settings.copy(maxSameFranchisePerPlatform = it)) }
        }
        item {
            SettingCounter(
                "Espera al abandonar (renovaciones)",
                settings.abandonedCooldownCycles,
                0,
                52,
            ) { onUpdate(settings.copy(abandonedCooldownCycles = it)) }
        }
        item {
            Text(
                "Copia de seguridad",
                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Guarda reglas, biblioteca, alquileres, emuladores, temas y decisiones sobre " +
                    "duplicados. No incluye ROMs ni credenciales de RetroAchievements.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        backupExporter.launch(
                            "RetroRental-backup-" + System.currentTimeMillis() + ".json",
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Exportar")
                }
                OutlinedButton(
                    onClick = {
                        backupImporter.launch(arrayOf("application/json", "text/plain"))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Importar")
                }
            }
            Text(
                "En otro dispositivo Android puede pedirte volver a autorizar las carpetas.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        item {
            Text(
                "RetroAchievements",
                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (retroAchievements.configured) {
                    "La Web API Key se cifra con el almacén seguro de Android."
                } else {
                    "Desactivado por defecto. Solo se conecta si ingresás tu cuenta."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        item {
            OutlinedTextField(
                value = raUsername,
                onValueChange = { raUsername = it },
                label = { Text("Usuario") },
                singleLine = true,
                enabled = !retroAchievements.isChecking,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            OutlinedTextField(
                value = raApiKey,
                onValueChange = { raApiKey = it },
                label = {
                    Text(
                        if (retroAchievements.configured) {
                            "Nueva Web API Key (opcional)"
                        } else {
                            "Web API Key"
                        },
                    )
                },
                singleLine = true,
                enabled = !retroAchievements.isChecking,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            retroAchievements.message?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            retroAchievements.totalPoints?.let {
                Text(
                    buildString {
                        append(it)
                        append(" puntos hardcore")
                        retroAchievements.totalSoftcorePoints
                            ?.takeIf { points -> points > 0 }
                            ?.let { points -> append(" · ").append(points).append(" softcore") }
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            retroAchievements.richPresence?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            retroAchievements.motto?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (retroAchievements.connected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onRefreshRetroAchievements,
                        enabled = !retroAchievements.isChecking,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (retroAchievements.isChecking) "Actualizando…" else "Actualizar")
                    }
                    OutlinedButton(
                        onClick = onDisconnectRetroAchievements,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Desconectar")
                    }
                }
            } else {
                Button(
                    onClick = { onConnectRetroAchievements(raUsername, raApiKey) },
                    enabled = !retroAchievements.isChecking &&
                        raUsername.isNotBlank() &&
                        raApiKey.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (retroAchievements.isChecking) "Comprobando…" else "Conectar cuenta")
                }
            }
        }
        if (retroAchievements.connected && retroAchievements.recentGames.isNotEmpty()) {
            item {
                Text(
                    "Jugados recientemente",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    retroAchievements.recentGames.forEach { game ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AchievementImage(game.imageUrl, game.title)
                                Column(Modifier.weight(1f)) {
                                    Text(game.title, fontWeight = FontWeight.Bold)
                                    Text(
                                        game.consoleName,
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    Text(
                                        game.achievementsWon.toString() + "/" +
                                            game.achievementsTotal + " logros · " +
                                            game.hardcoreWon + " hardcore",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (retroAchievements.connected && retroAchievements.recentUnlocks.isNotEmpty()) {
            item {
                Text(
                    "Logros recientes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    retroAchievements.recentUnlocks.forEach { unlock ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AchievementImage(unlock.badgeUrl, unlock.title)
                                Column(Modifier.weight(1f)) {
                                    Text(unlock.title, fontWeight = FontWeight.Bold)
                                    Text(
                                        unlock.gameTitle + " · " + unlock.points + " pts" +
                                            if (unlock.hardcore) " · hardcore" else "",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    if (unlock.description.isNotBlank()) {
                                        Text(
                                            unlock.description,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Packs de objetos físicos",
                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Importá ilustraciones 2D originales con manifest, licencia y atribución.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            OutlinedButton(
                onClick = {
                    physicalPackImporter.launch(
                        arrayOf("application/zip", "application/x-zip-compressed"),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Importar pack ZIP")
            }
        }
        if (physicalAssetPacks.isEmpty()) {
            item {
                Text(
                    "No hay packs físicos instalados. La app seguirá usando carátulas y texto.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            items(physicalAssetPacks, key = { "physical-pack-" + it.id }) { pack ->
                val platformName = InitialPlatforms.find(pack.platformId)?.displayName
                    ?: pack.platformId
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(pack.name, fontWeight = FontWeight.Bold)
                        Text(
                            platformName + " · " + pack.region + " · comunitario sin verificar",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            pack.attribution + " · " + pack.license,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            ThemeSettings(
                themes = themes,
                selectedTheme = selectedTheme,
                onSelect = onSelectTheme,
                onImport = onImportTheme,
                onExport = onExportTheme,
                onCreate = onCreateTheme,
            )
        }
    }
}

@Composable
private fun AchievementImage(url: String?, description: String) {
    Surface(
        modifier = Modifier
            .width(58.dp)
            .height(58.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
    ) {
        if (url == null) {
            Box(contentAlignment = Alignment.Center) {
                Text("RA", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
            }
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = description,
                contentScale = ContentScale.Crop,
                loading = {
                    Box(contentAlignment = Alignment.Center) {
                        Text("…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                error = {
                    Box(contentAlignment = Alignment.Center) {
                        Text("RA", color = MaterialTheme.colorScheme.primary)
                    }
                },
            )
        }
    }
}

@Composable
private fun SettingCounter(
    label: String,
    value: Int,
    minimum: Int,
    maximum: Int,
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        OutlinedButton(
            onClick = { onValueChange(value - 1) },
            enabled = value > minimum,
        ) { Text("−") }
        Text(
            value.toString(),
            modifier = Modifier.padding(horizontal = 14.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        OutlinedButton(
            onClick = { onValueChange(value + 1) },
            enabled = value < maximum,
        ) { Text("+") }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
