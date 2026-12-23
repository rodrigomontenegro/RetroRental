package com.rodrigomontenegro.retrorental.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.rodrigomontenegro.retrorental.data.player.LaunchMode
import com.rodrigomontenegro.retrorental.data.player.LaunchOptions
import com.rodrigomontenegro.retrorental.data.player.LaunchSettings

@Composable
fun LaunchEditor(platform: String, player: String) {
    val context = LocalContext.current
    var editing by remember(platform, player) { mutableStateOf(false) }
    TextButton(onClick = { editing = true }) { Text("Opciones de lanzamiento") }
    if (!editing) return
    val settings = remember(platform, player) { LaunchSettings(context, platform, player) }
    var value by remember(settings) { mutableStateOf(settings.read()) }
    val retro = value.mode == LaunchMode.RetroArch ||
        (value.mode == LaunchMode.Default && player.startsWith("retroarch"))
    AlertDialog(
        onDismissRequest = { editing = false },
        title = { Text("Lanzamiento · $platform") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Solo compartí la ROM con aplicaciones de confianza.")
                LaunchMode.entries.forEach { mode ->
                    TextButton(onClick = { if (mode != value.mode) value = LaunchOptions(mode = mode) }) {
                        Text((if (mode == value.mode) "✓ " else "") + mode.label)
                    }
                }
                if (retro || value.mode == LaunchMode.View || value.mode == LaunchMode.MainExtra) {
                    Field("Actividad opcional", value.activity) { value = value.copy(activity = it) }
                }
                if (value.mode == LaunchMode.View) {
                    Field("MIME opcional", value.mime) { value = value.copy(mime = it) }
                }
                if (value.mode == LaunchMode.MainExtra) {
                    Field("Nombre del extra (ROM)", value.extra) { value = value.copy(extra = it) }
                }
                if (retro) {
                    Text("Instalá el core en RetroArch. Dejá los campos vacíos para usar los valores predeterminados.")
                    Field("Archivo .so o ruta absoluta", value.core) { value = value.copy(core = it) }
                    Field("Ruta absoluta de retroarch.cfg", value.config) { value = value.copy(config = it) }
                }
                if (retro || value.mode == LaunchMode.MainExtra || player.startsWith("dolphin") && value.mode == LaunchMode.Default) {
                    Row {
                        Checkbox(value.usePath, { value = value.copy(usePath = it) })
                        Text("Usar ruta local en vez de URI. El emulador necesita acceso propio.")
                    }
                }
                if (!value.valid()) Text("Revisá la actividad, el MIME y las rutas. No se admite ../")
                TextButton(onClick = { value = LaunchOptions() }) { Text("Restablecer valores") }
            }
        },
        confirmButton = {
            TextButton(enabled = value.valid(), onClick = { settings.save(value); editing = false }) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun Field(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, singleLine = true, label = { Text(label) })
}
