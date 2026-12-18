package com.rodrigomontenegro.retrorental.data.library

import android.content.Context
import com.rodrigomontenegro.retrorental.domain.RomResolution
import com.rodrigomontenegro.retrorental.domain.RomResolutionKind

class RomReviewStore(context: Context) {
    private val preferences = context.getSharedPreferences(
        "retro_rental_rom_reviews",
        Context.MODE_PRIVATE,
    )

    fun resolution(conflictId: String): RomResolution? {
        val raw = preferences.getString(conflictId, null) ?: return null
        val parts = raw.split("|", limit = 2)
        val kind = runCatching { RomResolutionKind.valueOf(parts.first()) }.getOrNull()
            ?: return null
        return RomResolution(kind, parts.getOrNull(1)?.ifBlank { null })
    }

    fun save(conflictId: String, resolution: RomResolution) {
        val raw = resolution.kind.name + "|" + resolution.selectedRomId.orEmpty()
        preferences.edit().putString(conflictId, raw).apply()
    }
}
