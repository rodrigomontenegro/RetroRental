package com.rodrigomontenegro.retrorental.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigomontenegro.retrorental.data.AppPreferences
import com.rodrigomontenegro.retrorental.data.library.LibraryScanSummary
import com.rodrigomontenegro.retrorental.data.library.LibrarySnapshotStore
import com.rodrigomontenegro.retrorental.data.library.RomFolderScanner
import com.rodrigomontenegro.retrorental.data.library.RomHashService
import com.rodrigomontenegro.retrorental.data.library.RomReviewStore
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.RomConflict
import com.rodrigomontenegro.retrorental.domain.RomConflictDetector
import com.rodrigomontenegro.retrorental.domain.RomDescriptor
import com.rodrigomontenegro.retrorental.domain.RomResolution
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RetroRentalUiState(
    val onboardingPage: Int = 0,
    val selectedPlatformIds: Set<String> = emptySet(),
    val folderUris: Map<String, Set<String>> = emptyMap(),
    val scanSummary: LibraryScanSummary = LibraryScanSummary(),
    val pendingConflicts: List<RomConflict> = emptyList(),
    val reviewedConflictCount: Int = 0,
)

class RetroRentalViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = AppPreferences(application)
    private val scanner = RomFolderScanner(application)
    private val snapshotStore = LibrarySnapshotStore(application)
    private val hashService = RomHashService(application)
    private val reviewStore = RomReviewStore(application)
    private val conflictDetector = RomConflictDetector()

    private val initialSelectedPlatforms = preferences.selectedPlatformIds()
    private val _state = MutableStateFlow(
        RetroRentalUiState(
            onboardingPage = preferences.onboardingPage().coerceIn(0, 5),
            selectedPlatformIds = initialSelectedPlatforms,
            folderUris = InitialPlatforms.all.associate { platform ->
                platform.id to preferences.folderUris(platform.id)
            },
        ),
    )
    val state = _state.asStateFlow()

    init {
        if (_state.value.folderUris.values.any { it.isNotEmpty() }) {
            rescanLibrary()
        }
    }

    fun setOnboardingPage(page: Int) {
        val safePage = page.coerceIn(0, 5)
        preferences.setOnboardingPage(safePage)
        _state.update { it.copy(onboardingPage = safePage) }
    }

    fun togglePlatform(platformId: String) {
        val updated = _state.value.selectedPlatformIds.toMutableSet().apply {
            if (!add(platformId)) remove(platformId)
        }
        preferences.setSelectedPlatformIds(updated)
        _state.update { it.copy(selectedPlatformIds = updated) }
    }

    fun addFolder(platformId: String, uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }

        preferences.addFolderUri(platformId, uri.toString())
        refreshFolders()
        rescanLibrary()
    }

    fun removeFolder(platformId: String, uri: String) {
        preferences.removeFolderUri(platformId, uri)
        runCatching {
            getApplication<Application>().contentResolver.releasePersistableUriPermission(
                Uri.parse(uri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        refreshFolders()
        rescanLibrary()
    }

    fun resolveConflict(conflictId: String, resolution: RomResolution) {
        reviewStore.save(conflictId, resolution)
        _state.update { current ->
            current.copy(
                pendingConflicts = current.pendingConflicts.filterNot { it.id == conflictId },
                reviewedConflictCount = current.reviewedConflictCount + 1,
            )
        }
    }

    fun rescanLibrary() {
        if (_state.value.scanSummary.isScanning) return

        viewModelScope.launch {
            _state.update {
                it.copy(scanSummary = it.scanSummary.copy(isScanning = true, errors = emptyList()))
            }

            val activePlatforms = InitialPlatforms.all.filter {
                it.id in _state.value.selectedPlatformIds
            }
            val output = scanner.scan(activePlatforms, _state.value.folderUris)
            val previous = snapshotStore.load()
            val files = hashService.hashPotentialExactDuplicates(output.files, previous)

            val previousByIdentity = previous.associateBy { it.identity }
            val currentByIdentity = files.associateBy { it.identity }

            val newFiles = currentByIdentity.keys.count { it !in previousByIdentity }
            val missingFiles = previousByIdentity.keys.count { it !in currentByIdentity }
            val changedFiles = currentByIdentity.values.count { current ->
                val old = previousByIdentity[current.identity]
                old != null && old.fingerprint != current.fingerprint
            }

            val conflicts = conflictDetector.detect(
                files.map { file ->
                    RomDescriptor(
                        id = file.identity,
                        platformId = file.platformId,
                        fileName = file.fileName,
                        size = file.size,
                        sha1 = file.sha1,
                    )
                },
            )
            val pending = conflicts.filter { reviewStore.resolution(it.id) == null }

            snapshotStore.save(files)

            _state.update {
                it.copy(
                    scanSummary = LibraryScanSummary(
                        isScanning = false,
                        totalFiles = files.size,
                        newFiles = newFiles,
                        changedFiles = changedFiles,
                        missingFiles = missingFiles,
                        filesPerPlatform = files.groupingBy { file -> file.platformId }.eachCount(),
                        errors = output.errors,
                    ),
                    pendingConflicts = pending,
                    reviewedConflictCount = conflicts.size - pending.size,
                )
            }
        }
    }

    private fun refreshFolders() {
        _state.update { current ->
            current.copy(
                folderUris = InitialPlatforms.all.associate { platform ->
                    platform.id to preferences.folderUris(platform.id)
                },
            )
        }
    }
}
