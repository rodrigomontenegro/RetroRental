package com.rodrigomontenegro.retrorental.data

import android.content.Context
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences(
        "retro_rental_preferences",
        Context.MODE_PRIVATE,
    )

    fun onboardingPage(): Int = preferences.getInt(KEY_ONBOARDING_PAGE, 0)

    fun onboardingComplete(): Boolean = preferences.getBoolean(KEY_ONBOARDING_COMPLETE, false)

    fun setOnboardingComplete(complete: Boolean) {
        preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETE, complete).apply()
    }

    fun setOnboardingPage(page: Int) {
        preferences.edit().putInt(KEY_ONBOARDING_PAGE, page).apply()
    }

    fun selectedPlatformIds(): Set<String> =
        preferences.getStringSet(KEY_SELECTED_PLATFORMS, null)
            ?.toSet()
            ?: InitialPlatforms.all.mapTo(mutableSetOf()) { it.id }

    fun setSelectedPlatformIds(platformIds: Set<String>) {
        preferences.edit()
            .putStringSet(KEY_SELECTED_PLATFORMS, platformIds.toSet())
            .apply()
    }

    fun folderUris(platformId: String): Set<String> =
        preferences.getStringSet(folderKey(platformId), emptySet())
            ?.toSet()
            .orEmpty()

    fun addFolderUri(platformId: String, uri: String) {
        val updated = folderUris(platformId) + uri
        preferences.edit().putStringSet(folderKey(platformId), updated).apply()
    }

    fun removeFolderUri(platformId: String, uri: String) {
        val updated = folderUris(platformId) - uri
        preferences.edit().putStringSet(folderKey(platformId), updated).apply()
    }

    private fun folderKey(platformId: String) = "folders_" + platformId

    private companion object {
        const val KEY_ONBOARDING_PAGE = "onboarding_page"
        const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        const val KEY_SELECTED_PLATFORMS = "selected_platforms"
    }
}
