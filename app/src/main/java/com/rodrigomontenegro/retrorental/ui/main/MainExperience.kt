package com.rodrigomontenegro.retrorental.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rodrigomontenegro.retrorental.data.library.LibraryScanSummary
import com.rodrigomontenegro.retrorental.data.metadata.GameMetadata
import com.rodrigomontenegro.retrorental.data.store.LibraryGame
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.RentalStoreState
import com.rodrigomontenegro.retrorental.domain.ReturnOutcome

private enum class MainSection { Rentals, Store }

@Composable
fun MainExperience(
    games: List<LibraryGame>,
    rentalState: RentalStoreState,
    scanSummary: LibraryScanSummary,
    metadataByGameId: Map<String, GameMetadata>,
    metadataQueuedCount: Int,
    message: String?,
    onRent: (String) -> Unit,
    onPlay: (String) -> Unit,
    onReturn: (String, ReturnOutcome) -> Unit,
    onRescan: () -> Unit,
) {
    var section by remember { mutableStateOf(MainSection.Rentals) }
    var returningGame by remember { mutableStateOf<LibraryGame?>(null) }
    val gamesById = remember(games) { games.associateBy { it.id } }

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
                    if (section == MainSection.Rentals) "Mis alquileres" else "Mostrador semanal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(onClick = onRescan, enabled = !scanSummary.isScanning) {
                Text(if (scanSummary.isScanning) "Buscando…" else "Actualizar")
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (section == MainSection.Rentals) {
                Button(onClick = {}) { Text("En casa") }
                OutlinedButton(onClick = { section = MainSection.Store }) { Text("Tienda") }
            } else {
                OutlinedButton(onClick = { section = MainSection.Rentals }) { Text("En casa") }
                Button(onClick = {}) { Text("Tienda") }
            }
        }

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
                    activeIds = rentalState.activeRentals.map { it.gameId },
                    gamesById = gamesById,
                    metadataByGameId = metadataByGameId,
                    onPlay = onPlay,
                    onReturn = { id -> returningGame = gamesById[id] },
                )
                MainSection.Store -> StorePage(
                    stockIds = rentalState.stockGameIds,
                    activeIds = rentalState.activeRentals.mapTo(mutableSetOf()) { it.gameId },
                    gamesById = gamesById,
                    metadataByGameId = metadataByGameId,
                    onRent = onRent,
                )
            }
        }

        HorizontalDivider()
        Text(
            text = rentalState.activeRentals.size.toString() + " de 3 juegos alquilados",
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
    activeIds: List<String>,
    gamesById: Map<String, LibraryGame>,
    metadataByGameId: Map<String, GameMetadata>,
    onPlay: (String) -> Unit,
    onReturn: (String) -> Unit,
) {
    val rentals = activeIds.mapNotNull(gamesById::get)
    if (rentals.isEmpty()) {
        EmptyPage(
            title = "Todavía no alquilaste ningún juego",
            detail = "Entrá a la tienda, elegí entre la selección semanal y llevate hasta tres.",
        )
        return
    }

    LazyColumn(
        modifier = Modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(rentals, key = { it.id }) { game ->
            GameCard(game, metadataByGameId[game.id]) {
                Button(onClick = { onPlay(game.id) }) { Text("Jugar") }
                OutlinedButton(onClick = { onReturn(game.id) }) { Text("Devolver") }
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
    onRent: (String) -> Unit,
) {
    val stock = stockIds.mapNotNull(gamesById::get)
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
        items(stock, key = { it.id }) { game ->
            val rented = game.id in activeIds
            GameCard(game, metadataByGameId[game.id]) {
                Button(
                    onClick = { onRent(game.id) },
                    enabled = !rented && activeIds.size < 3,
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
    actions: @Composable () -> Unit,
) {
    val platformName = InitialPlatforms.all
        .firstOrNull { it.id == game.platformId }
        ?.displayName ?: game.platformId.uppercase()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(game.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                text = details.ifBlank { "Sin metadata todavía" },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { actions() }
        }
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
