package com.rodrigomontenegro.retrorental.data.theme

import android.content.Context
import org.json.JSONArray

class ThemeStore(context: Context) {
    private val preferences = context.getSharedPreferences("themes", Context.MODE_PRIVATE)

    fun themes(): List<ThemeDefinition> {
        val raw = preferences.getString(KEY_CUSTOM_THEMES, null) ?: return BuiltInThemes.all
        val custom = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    add(ThemeDefinition.fromJson(array.getJSONObject(index).toString()))
                }
            }
        }.getOrDefault(emptyList())
        return BuiltInThemes.all + custom
    }

    fun selected(): ThemeDefinition {
        val all = themes()
        val selectedId = preferences.getString(KEY_SELECTED_THEME, null)
        return all.firstOrNull { it.id == selectedId } ?: BuiltInThemes.videoStore
    }

    fun select(themeId: String) {
        require(themes().any { it.id == themeId })
        preferences.edit().putString(KEY_SELECTED_THEME, themeId).apply()
    }

    fun saveCustom(theme: ThemeDefinition): List<ThemeDefinition> {
        val safe = theme.validated()
        val custom = themes()
            .filterNot { it.id.startsWith("builtin-") }
            .filterNot { it.id == safe.id } + safe
        val array = JSONArray()
        custom.forEach { array.put(org.json.JSONObject(it.toJson())) }
        preferences.edit()
            .putString(KEY_CUSTOM_THEMES, array.toString())
            .putString(KEY_SELECTED_THEME, safe.id)
            .apply()
        return BuiltInThemes.all + custom
    }

    private companion object {
        const val KEY_CUSTOM_THEMES = "custom_themes"
        const val KEY_SELECTED_THEME = "selected_theme"
    }
}
