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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rodrigomontenegro.retrorental.data.library.LibraryScanSummary
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.ShelfRules

enum class OnboardingPage {
    Welcome,
    Platforms,
    RomFolders,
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
    onTogglePlatform: (String) -> Unit,
    onFolderSelected: (String, Uri) -> Unit,
    onRemoveFolder: (String, String) -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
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
                    onTogglePlatform = onTogglePlatform,
                )
                OnboardingPage.RomFolders -> RomFoldersPage(
                    selectedPlatformIds = selectedPlatformIds,
                    folderUris = folderUris,
                    scanSummary = scanSummary,
                    onFolderSelected = onFolderSelected,
                    onRemoveFolder = onRemoveFolder,
                    onRescan = onRescan,
                )
                OnboardingPage.RentalRules -> RentalRulesPage()
                OnboardingPage.Ready -> ReadyPage(scanSummary)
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
    onTogglePlatform: (String) -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                text = "Elegí tus consolas",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Después vincularemos una o más carpetas y un emulador para cada una.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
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
                text = "Elegí dónde están las ROMs. El permiso queda guardado y se revisarán cambios al abrir la app.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
            )
        }

        items(selectedPlatforms, key = { it.id }) { platform ->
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
                                (scanSummary.filesPerPlatform[platform.id] ?: 0).toString() +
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
                            Text("Agregar")
                        }
                    }

                    folderUris[platform.id].orEmpty().forEach { uri ->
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

        item {
            ScanSummaryCard(scanSummary)
        }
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
private fun ScanSummaryCard(summary: LibraryScanSummary) {
    NoticeCard(
        when {
            summary.isScanning -> "Revisando carpetas sin modificar ningún archivo…"
            summary.totalFiles == 0 -> "Todavía no se encontraron archivos compatibles."
            else -> summary.totalFiles.toString() + " juegos encontrados · " +
                summary.newFiles + " nuevos · " +
                summary.changedFiles + " modificados · " +
                summary.missingFiles + " ausentes"
        },
    )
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
private fun ReadyPage(scanSummary: LibraryScanSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "La biblioteca está preparada",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = scanSummary.totalFiles.toString() +
                " archivos están listos para la siguiente etapa: identificación y revisión de versiones.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        NoticeCard("La selección será reproducible y priorizará juegos nunca ofrecidos.")
        NoticeCard("Las variantes del mismo juego no podrán ocupar dos lugares por accidente.")
        NoticeCard("El scraping se hará sólo para candidatos y juegos visibles.")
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
