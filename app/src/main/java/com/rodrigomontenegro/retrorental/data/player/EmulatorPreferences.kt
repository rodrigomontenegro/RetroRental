package com.rodrigomontenegro.retrorental.data.player

import android.content.Context

class EmulatorPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(
        "retro_rental_emulators",
        Context.MODE_PRIVATE,
    )

    fun selectedPlayerId(platformId: String): String? =
        preferences.getString("player_" + platformId, null)

    fun selectPlayer(platformId: String, playerId: String) {
        preferences.edit().putString("player_" + platformId, playerId).apply()
    }
}
