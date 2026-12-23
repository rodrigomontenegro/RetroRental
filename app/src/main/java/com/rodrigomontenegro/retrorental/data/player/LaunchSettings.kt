package com.rodrigomontenegro.retrorental.data.player

import android.content.Context

class LaunchSettings(context: Context, platform: String, player: String) {
    private val prefs = context.getSharedPreferences("launch:$platform:$player", Context.MODE_PRIVATE)

    fun read() = LaunchOptions(
        mode = LaunchMode.entries.firstOrNull { it.name == prefs.getString("mode", "") } ?: LaunchMode.Default,
        activity = prefs.getString("activity", "").orEmpty(),
        extra = prefs.getString("extra", "").orEmpty(),
        mime = prefs.getString("mime", "").orEmpty(),
        core = prefs.getString("core", "").orEmpty(),
        config = prefs.getString("config", "").orEmpty(),
        usePath = prefs.getBoolean("path", false),
    )

    fun save(value: LaunchOptions) {
        require(value.valid())
        prefs.edit().putString("mode", value.mode.name)
            .putString("activity", value.activity).putString("extra", value.extra)
            .putString("mime", value.mime).putString("core", value.core)
            .putString("config", value.config).putBoolean("path", value.usePath).apply()
    }
}
