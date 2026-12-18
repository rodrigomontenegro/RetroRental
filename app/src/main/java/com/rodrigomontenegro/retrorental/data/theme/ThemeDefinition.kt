package com.rodrigomontenegro.retrorental.data.theme

import java.util.UUID
import org.json.JSONObject

data class ThemeDefinition(
    val id: String,
    val name: String,
    val dark: Boolean,
    val primary: String,
    val secondary: String,
    val background: String,
    val surface: String,
    val surfaceVariant: String,
    val text: String,
    val mutedText: String,
    val error: String,
) {
    fun validated(): ThemeDefinition {
        require(name.isNotBlank()) { "El tema necesita un nombre" }
        listOf(
            primary,
            secondary,
            background,
            surface,
            surfaceVariant,
            text,
            mutedText,
            error,
        ).forEach { require(COLOR_REGEX.matches(it)) { "Color inválido: " + it } }
        return copy(
            id = id.ifBlank { UUID.randomUUID().toString() },
            name = name.trim(),
        )
    }

    fun toJson(): String = JSONObject()
        .put("formatVersion", 1)
        .put("id", id)
        .put("name", name)
        .put("dark", dark)
        .put("primary", primary)
        .put("secondary", secondary)
        .put("background", background)
        .put("surface", surface)
        .put("surfaceVariant", surfaceVariant)
        .put("text", text)
        .put("mutedText", mutedText)
        .put("error", error)
        .toString(2)

    companion object {
        private val COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        fun fromJson(raw: String, generateNewId: Boolean = false): ThemeDefinition {
            val json = JSONObject(raw)
            require(json.optInt("formatVersion", 1) == 1) {
                "Versión de tema no compatible"
            }
            return ThemeDefinition(
                id = if (generateNewId) UUID.randomUUID().toString() else json.optString("id"),
                name = json.getString("name"),
                dark = json.optBoolean("dark", true),
                primary = json.getString("primary"),
                secondary = json.getString("secondary"),
                background = json.getString("background"),
                surface = json.getString("surface"),
                surfaceVariant = json.getString("surfaceVariant"),
                text = json.getString("text"),
                mutedText = json.getString("mutedText"),
                error = json.getString("error"),
            ).validated()
        }
    }
}

object BuiltInThemes {
    val videoStore = ThemeDefinition(
        id = "builtin-video-store",
        name = "Videoclub nocturno",
        dark = true,
        primary = "#FFC857",
        secondary = "#6DD3CE",
        background = "#10141C",
        surface = "#1A202B",
        surfaceVariant = "#272F3D",
        text = "#F4EFE2",
        mutedText = "#C8CED8",
        error = "#FF6B6B",
    )

    val nightDrive = ThemeDefinition(
        id = "builtin-night-drive",
        name = "Viaje nocturno",
        dark = true,
        primary = "#B99CFF",
        secondary = "#64D8FF",
        background = "#0C0B14",
        surface = "#181525",
        surfaceVariant = "#29233D",
        text = "#F5F1FF",
        mutedText = "#C8BFDC",
        error = "#FF6F91",
    )

    val paperCatalog = ThemeDefinition(
        id = "builtin-paper-catalog",
        name = "Catálogo de papel",
        dark = false,
        primary = "#9C3D2E",
        secondary = "#176B63",
        background = "#F3EBDD",
        surface = "#FFF9EE",
        surfaceVariant = "#E5D7C3",
        text = "#2B2118",
        mutedText = "#6D5D4F",
        error = "#B3261E",
    )

    val all = listOf(videoStore, nightDrive, paperCatalog)
}
