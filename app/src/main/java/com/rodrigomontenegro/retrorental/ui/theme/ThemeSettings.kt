package com.rodrigomontenegro.retrorental.ui.theme

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rodrigomontenegro.retrorental.data.theme.ThemeDefinition

@Composable
fun ThemeSettings(
    themes: List<ThemeDefinition>,
    selectedTheme: ThemeDefinition,
    onSelect: (String) -> Unit,
    onImport: (Uri) -> Unit,
    onExport: (Uri) -> Unit,
    onCreate: (
        name: String,
        primary: String,
        secondary: String,
        background: String,
        surface: String,
        surfaceVariant: String,
        text: String,
        mutedText: String,
        error: String,
    ) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.name + " personalizado") }
    var primary by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.primary) }
    var secondary by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.secondary) }
    var background by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.background) }
    var surface by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.surface) }
    var surfaceVariant by rememberSaveable(selectedTheme.id) {
        mutableStateOf(selectedTheme.surfaceVariant)
    }
    var text by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.text) }
    var mutedText by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.mutedText) }
    var error by rememberSaveable(selectedTheme.id) { mutableStateOf(selectedTheme.error) }

    val importer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImport(uri) }
    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onExport(uri) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Tema visual", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
        themes.forEach { theme ->
            if (theme.id == selectedTheme.id) {
                Button(onClick = { onSelect(theme.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(theme.name)
                }
            } else {
                OutlinedButton(
                    onClick = { onSelect(theme.id) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(theme.name)
                }
            }
        }

        OutlinedButton(
            onClick = { importer.launch(arrayOf("application/json", "text/plain")) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Importar tema JSON")
        }
        OutlinedButton(
            onClick = { exporter.launch(selectedTheme.name + ".json") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Exportar tema actual")
        }
        OutlinedButton(
            onClick = { editing = !editing },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (editing) "Cerrar editor" else "Crear a partir del tema actual")
        }

        if (editing) {
            ThemeField("Nombre", name) { name = it }
            ThemeField("Color principal", primary) { primary = it }
            ThemeField("Color secundario", secondary) { secondary = it }
            ThemeField("Fondo", background) { background = it }
            ThemeField("Superficie", surface) { surface = it }
            ThemeField("Superficie alternativa", surfaceVariant) { surfaceVariant = it }
            ThemeField("Texto", text) { text = it }
            ThemeField("Texto secundario", mutedText) { mutedText = it }
            ThemeField("Error", error) { error = it }
            Button(
                onClick = {
                    onCreate(
                        name,
                        primary,
                        secondary,
                        background,
                        surface,
                        surfaceVariant,
                        text,
                        mutedText,
                        error,
                    )
                    editing = false
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Guardar y aplicar")
            }
        }
    }
}

@Composable
private fun ThemeField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label + " (#RRGGBB)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
