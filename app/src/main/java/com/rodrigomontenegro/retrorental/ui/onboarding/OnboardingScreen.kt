package com.rodrigomontenegro.retrorental.ui.onboarding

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.ShelfRules

enum class OnboardingPage {
    Welcome,
    Platforms,
    RentalRules,
    Ready,
}

@Composable
fun OnboardingScreen(
    page: OnboardingPage,
    pageNumber: Int,
    pageCount: Int,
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
                OnboardingPage.Platforms -> PlatformsPage()
                OnboardingPage.RentalRules -> RentalRulesPage()
                OnboardingPage.Ready -> ReadyPage()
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
                Button(onClick = onNext) {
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
private fun PlatformsPage() {
    var selectedIds by rememberSaveable {
        mutableStateOf(InitialPlatforms.all.map { it.id }.toSet())
    }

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
                onClick = {
                    selectedIds = if (platform.id in selectedIds) {
                        selectedIds - platform.id
                    } else {
                        selectedIds + platform.id
                    }
                },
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
                        checked = platform.id in selectedIds,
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
private fun ReadyPage() {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "La base está lista",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "El siguiente bloque conectará este asistente con carpetas reales, detección de ROMs y emuladores instalados.",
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
