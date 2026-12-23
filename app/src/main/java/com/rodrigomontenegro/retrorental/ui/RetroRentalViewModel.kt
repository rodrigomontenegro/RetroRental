package com.rodrigomontenegro.retrorental.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigomontenegro.retrorental.data.AppPreferences
import com.rodrigomontenegro.retrorental.data.backup.AppBackupStore
import com.rodrigomontenegro.retrorental.data.diagnostics.DeviceDiagnosticReport
import com.rodrigomontenegro.retrorental.data.diagnostics.DiagnosticAssetPack
import com.rodrigomontenegro.retrorental.data.diagnostics.DiagnosticEmulator
import com.rodrigomontenegro.retrorental.data.diagnostics.DiagnosticPlatform
import com.rodrigomontenegro.retrorental.data.diagnostics.DiagnosticReportInput
import com.rodrigomontenegro.retrorental.data.assets.PhysicalAssetPack
import com.rodrigomontenegro.retrorental.data.assets.PhysicalAssetPackStore
import com.rodrigomontenegro.retrorental.data.achievements.RetroAchievementsClient
import com.rodrigomontenegro.retrorental.data.achievements.RetroAchievementsCacheStore
import com.rodrigomontenegro.retrorental.data.achievements.RetroAchievementsCredentials
import com.rodrigomontenegro.retrorental.data.achievements.RetroAchievementsCredentialsStore
import com.rodrigomontenegro.retrorental.data.achievements.RetroAchievementsDashboard
import com.rodrigomontenegro.retrorental.data.achievements.RetroAchievementsUiState
import com.rodrigomontenegro.retrorental.data.library.LibraryScanSummary
import com.rodrigomontenegro.retrorental.data.library.LibrarySnapshotStore
import com.rodrigomontenegro.retrorental.data.library.RomFolderAutoDetector
import com.rodrigomontenegro.retrorental.data.library.RomFolderScanner
import com.rodrigomontenegro.retrorental.data.library.RomHashService
import com.rodrigomontenegro.retrorental.data.library.RomReviewStore
import com.rodrigomontenegro.retrorental.data.metadata.GameMetadata
import com.rodrigomontenegro.retrorental.data.metadata.MetadataCacheStore
import com.rodrigomontenegro.retrorental.data.metadata.MetadataLoadState
import com.rodrigomontenegro.retrorental.data.metadata.MetadataLoadStatus
import com.rodrigomontenegro.retrorental.data.metadata.MetadataProxyClient
import com.rodrigomontenegro.retrorental.data.player.EmulatorDefinition
import com.rodrigomontenegro.retrorental.data.player.EmulatorDiscovery
import com.rodrigomontenegro.retrorental.data.player.LaunchResult
import com.rodrigomontenegro.retrorental.data.player.LaunchStatus
import com.rodrigomontenegro.retrorental.data.player.diagnosticPlayer
import com.rodrigomontenegro.retrorental.data.player.reported
import com.rodrigomontenegro.retrorental.data.player.EmulatorLauncher
import com.rodrigomontenegro.retrorental.data.player.EmulatorPreferences
import com.rodrigomontenegro.retrorental.data.player.InstalledAppInfo
import com.rodrigomontenegro.retrorental.data.store.LibraryGame
import com.rodrigomontenegro.retrorental.data.store.LibraryGameBuilder
import com.rodrigomontenegro.retrorental.data.store.RentalSettingsStore
import com.rodrigomontenegro.retrorental.data.store.RentalStateStore
import com.rodrigomontenegro.retrorental.data.theme.BuiltInThemes
import com.rodrigomontenegro.retrorental.data.theme.ThemeDefinition
import com.rodrigomontenegro.retrorental.data.theme.ThemeStore
import com.rodrigomontenegro.retrorental.data.update.AppUpdateChecker
import com.rodrigomontenegro.retrorental.data.update.AppUpdateInfo
import com.rodrigomontenegro.retrorental.domain.CachedMetadataStatus
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import com.rodrigomontenegro.retrorental.domain.MetadataRequestPlanner
import com.rodrigomontenegro.retrorental.domain.RentResult
import com.rodrigomontenegro.retrorental.domain.RentalEngine
import com.rodrigomontenegro.retrorental.domain.RentalGame
import com.rodrigomontenegro.retrorental.domain.RentalSettings
import com.rodrigomontenegro.retrorental.domain.RentalStoreState
import com.rodrigomontenegro.retrorental.domain.ReturnOutcome
import com.rodrigomontenegro.retrorental.domain.RomConflict
import com.rodrigomontenegro.retrorental.domain.RomConflictDetector
import com.rodrigomontenegro.retrorental.domain.RomDescriptor
import com.rodrigomontenegro.retrorental.domain.RomResolution
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.provider.DocumentsContract

private const val RETRO_ACHIEVEMENTS_CACHE_MILLIS = 15 * 60 * 1_000L

data class RetroRentalUiState(
    val onboardingPage: Int = 0,
    val onboardingComplete: Boolean = false,
    val selectedPlatformIds: Set<String> = emptySet(),
    val folderUris: Map<String, Set<String>> = emptyMap(),
    val scanSummary: LibraryScanSummary = LibraryScanSummary(),
    val pendingConflicts: List<RomConflict> = emptyList(),
    val reviewedConflictCount: Int = 0,
    val installedEmulators: List<EmulatorDefinition> = emptyList(),
    val launchableApps: List<InstalledAppInfo> = emptyList(),
    val selectedPlayerIds: Map<String, String> = emptyMap(),
    val sampleRomUris: Map<String, String> = emptyMap(),
    val pendingTest: Boolean = false,
    val lastLaunch: LaunchResult? = null,
    val lastPlayer: String? = null,
    val launchMessage: String? = null,
    val libraryGames: List<LibraryGame> = emptyList(),
    val rentalState: RentalStoreState = RentalStoreState(),
    val storeMessage: String? = null,
    val metadataByGameId: Map<String, GameMetadata> = emptyMap(),
    val metadataRequestIds: List<String> = emptyList(),
    val metadataStates: Map<String, MetadataLoadState> = emptyMap(),
    val metadataProviderConfigured: Boolean = false,
    val rentalSettings: RentalSettings = RentalSettings(),
    val rentalsThisVisit: Int = 0,
    val retroAchievements: RetroAchievementsUiState = RetroAchievementsUiState(),
    val physicalAssetPacks: List<PhysicalAssetPack> = emptyList(),
    val appUpdate: AppUpdateInfo = AppUpdateInfo(),
    val themes: List<ThemeDefinition> = emptyList(),
    val selectedTheme: ThemeDefinition = BuiltInThemes.videoStore,
)

class RetroRentalViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = AppPreferences(application)
    private val scanner = RomFolderScanner(application)
    private val folderAutoDetector = RomFolderAutoDetector(application)
    private val snapshotStore = LibrarySnapshotStore(application)
    private val hashService = RomHashService(application)
    private val reviewStore = RomReviewStore(application)
    private val conflictDetector = RomConflictDetector()
    private val emulatorDiscovery = EmulatorDiscovery(application)
    private val emulatorPreferences = EmulatorPreferences(application)
    private val emulatorLauncher = EmulatorLauncher(application)
    private val libraryGameBuilder = LibraryGameBuilder()
    private val rentalStateStore = RentalStateStore(application)
    private val rentalEngine = RentalEngine()
    private val rentalSettingsStore = RentalSettingsStore(application)
    private val metadataCacheStore = MetadataCacheStore(application)
    private val metadataProxyClient = MetadataProxyClient()
    private val metadataRequestPlanner = MetadataRequestPlanner()
    private val retroAchievementsClient = RetroAchievementsClient()
    private val retroAchievementsCacheStore = RetroAchievementsCacheStore(application)
    private val retroAchievementsCredentialsStore =
        RetroAchievementsCredentialsStore(application)
    private val themeStore = ThemeStore(application)
    private val physicalAssetPackStore = PhysicalAssetPackStore(application)
    private val appBackupStore = AppBackupStore(application)
    private val appUpdateChecker = AppUpdateChecker()
    private val deviceDiagnosticReport = DeviceDiagnosticReport(application)

    private val initialSelectedPlatforms = preferences.selectedPlatformIds()
    private val initialRentalSettings = rentalSettingsStore.load()
    private val initialThemes = themeStore.themes()
    private val initialTheme = themeStore.selected()
    private val initialPhysicalAssetPacks = physicalAssetPackStore.installed()
    private val _state = MutableStateFlow(
        RetroRentalUiState(
            onboardingPage = preferences.onboardingPage().coerceIn(0, 6),
            onboardingComplete = preferences.onboardingComplete(),
            rentalSettings = initialRentalSettings,
            metadataProviderConfigured = metadataProxyClient.isConfigured,
            themes = initialThemes,
            selectedTheme = initialTheme,
            physicalAssetPacks = initialPhysicalAssetPacks,
            selectedPlatformIds = initialSelectedPlatforms,
            folderUris = InitialPlatforms.all.associate { platform ->
                platform.id to preferences.folderUris(platform.id)
            },
            selectedPlayerIds = InitialPlatforms.all.mapNotNull { platform ->
                emulatorPreferences.selectedPlayerId(platform.id)
                    ?.let { playerId -> platform.id to playerId }
            }.toMap(),
        ),
    )
    val state = _state.asStateFlow()

    init {
        refreshRetroAchievements()
        if (_state.value.folderUris.values.any { it.isNotEmpty() }) {
            rescanLibrary()
        }
    }

    fun setOnboardingPage(page: Int) {
        val safePage = page.coerceIn(0, 6)
        preferences.setOnboardingPage(safePage)
        _state.update { it.copy(onboardingPage = safePage, launchMessage = null) }
    }

    fun completeOnboarding() {
        preferences.setOnboardingComplete(true)
        _state.update { it.copy(onboardingComplete = true, storeMessage = null) }
    }

    fun togglePlatform(platformId: String) {
        val updated = _state.value.selectedPlatformIds.toMutableSet().apply {
            if (!add(platformId)) remove(platformId)
        }
        preferences.setSelectedPlatformIds(updated)
        _state.update { it.copy(selectedPlatformIds = updated) }
        autoSelectSinglePlayers()
        if (_state.value.onboardingComplete) rescanLibrary()
    }

    fun setAllPlatforms(selected: Boolean) {
        val updated = if (selected) {
            InitialPlatforms.all.mapTo(mutableSetOf()) { it.id }
        } else {
            emptySet()
        }
        preferences.setSelectedPlatformIds(updated)
        _state.update {
            it.copy(
                selectedPlatformIds = updated,
                launchMessage = if (selected) {
                    "Se seleccionaron todas las consolas"
                } else {
                    "Se deseleccionaron todas las consolas"
                },
            )
        }
        autoSelectSinglePlayers()
        if (_state.value.onboardingComplete) rescanLibrary()
    }

    private fun persistFolder(uri: Uri): Boolean {
        return runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }.onFailure {
            _state.update { it.copy(launchMessage = "Permiso denegado. Volvé a elegir la carpeta.") }
        }.isSuccess
    }

    fun autoDetectRomFolders(rootUri: Uri) {
        if (!persistFolder(rootUri)) return
        viewModelScope.launch {
            _state.update {
                it.copy(launchMessage = "Revisando carpetas y extensiones…")
            }
            val result = folderAutoDetector.detect(rootUri)
            if (result.foldersByPlatformId.isEmpty()) {
                releaseUnusedTree(rootUri)
                _state.update {
                    it.copy(
                        launchMessage =
                            "No se pudo reconocer ninguna consola. Podés elegirlas manualmente.",
                    )
                }
                return@launch
            }

            result.foldersByPlatformId.forEach { (platformId, folders) ->
                folders.forEach { folderUri ->
                    preferences.addFolderUri(platformId, folderUri)
                }
            }
            val detectedIds = result.foldersByPlatformId.keys
            val updatedSelection = _state.value.selectedPlatformIds + detectedIds
            preferences.setSelectedPlatformIds(updatedSelection)
            refreshFolders()
            _state.update {
                it.copy(
                    selectedPlatformIds = updatedSelection,
                    launchMessage = "Detectadas " + detectedIds.size +
                        if (detectedIds.size == 1) " consola" else " consolas",
                )
            }
            autoSelectSinglePlayers()
            rescanLibrary()
        }
    }

    fun addFolder(platformId: String, uri: Uri) {
        if (!persistFolder(uri)) return
        preferences.addFolderUri(platformId, uri.toString())
        refreshFolders()
        rescanLibrary()
    }

    fun removeFolder(platformId: String, uri: String) {
        preferences.removeFolderUri(platformId, uri)
        refreshFolders()
        releaseUnusedTree(Uri.parse(uri))
        rescanLibrary()
    }

    private fun releaseUnusedTree(uri: Uri) {
        fun tree(value: Uri) = DocumentsContract.buildTreeDocumentUri(
            requireNotNull(value.authority), DocumentsContract.getTreeDocumentId(value),
        )
        runCatching {
            val grant = tree(uri)
            if (_state.value.folderUris.values.flatten().none { tree(Uri.parse(it)) == grant }) {
                getApplication<Application>().contentResolver.releasePersistableUriPermission(
                    grant, Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }.onFailure {
            _state.update { it.copy(launchMessage = "Revisá los permisos de carpeta en Android.") }
        }
    }

    fun resolveConflict(conflictId: String, resolution: RomResolution) {
        reviewStore.save(conflictId, resolution)
        _state.update { current ->
            current.copy(
                pendingConflicts = current.pendingConflicts.filterNot { it.id == conflictId },
                reviewedConflictCount = current.reviewedConflictCount + 1,
            )
        }
        rescanLibrary()
    }

    fun selectPlayer(platformId: String, playerId: String) {
        emulatorPreferences.selectPlayer(platformId, playerId)
        _state.update {
            it.copy(
                selectedPlayerIds = it.selectedPlayerIds + (platformId to playerId),
                launchMessage = null,
            )
        }
    }

    fun testPlayer(platformId: String, launchContext: Context) {
        launchWithConfiguredPlayer(
            platformId, _state.value.sampleRomUris[platformId], launchContext, test = true,
        )
    }

    fun startStoreVisit() {
        _state.update { it.copy(rentalsThisVisit = 0, storeMessage = null) }
    }

    fun selectTheme(themeId: String) {
        runCatching {
            themeStore.select(themeId)
            val selected = themeStore.selected()
            _state.update { it.copy(selectedTheme = selected, storeMessage = "Tema aplicado") }
        }.onFailure { error ->
            _state.update { it.copy(storeMessage = error.message ?: "No se pudo aplicar el tema") }
        }
    }

    fun importPhysicalAssetPack(uri: Uri) {
        viewModelScope.launch {
            physicalAssetPackStore.import(uri)
                .onSuccess { pack ->
                    _state.update {
                        it.copy(
                            physicalAssetPacks = physicalAssetPackStore.installed(),
                            storeMessage = "Pack físico importado: " + pack.name,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            storeMessage = error.message ?: "No se pudo importar el pack físico",
                        )
                    }
                }
        }
    }

    fun checkForUpdates() {
        if (_state.value.appUpdate.isChecking) return
        _state.update {
            it.copy(
                appUpdate = it.appUpdate.copy(
                    isChecking = true,
                    message = "Buscando actualizaciones…",
                ),
            )
        }
        viewModelScope.launch {
            appUpdateChecker.check()
                .onSuccess { update ->
                    _state.update { it.copy(appUpdate = update) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            appUpdate = it.appUpdate.copy(
                                isChecking = false,
                                message = error.message
                                    ?: "No se pudo comprobar la versión",
                            ),
                        )
                    }
                }
        }
    }

    fun openUpdateDownload() {
        val url = _state.value.appUpdate.downloadUrl
            ?: _state.value.appUpdate.releasePageUrl
            ?: return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        }.onFailure { error ->
            _state.update {
                it.copy(
                    storeMessage = error.message
                        ?: "No se pudo abrir la descarga",
                )
            }
        }
    }

    fun exportDeviceDiagnostic(uri: Uri) {
        val current = _state.value
        val romCounts = current.libraryGames.groupingBy { it.platformId }.eachCount()
        val input = DiagnosticReportInput(
            platforms = current.selectedPlatformIds.map { platformId ->
                DiagnosticPlatform(
                    platformId = platformId,
                    romCount = romCounts[platformId] ?: 0,
                    folderCount = current.folderUris[platformId].orEmpty().size,
                    selectedPlayerId = diagnosticPlayer(current.selectedPlayerIds[platformId]),
                )
            },
            lastPlayer = current.lastPlayer,
            launchStatus = current.lastLaunch?.status,
            launchRoute = current.lastLaunch?.route,
            emulators = current.installedEmulators.map { emulator ->
                DiagnosticEmulator(
                    id = emulator.id,
                    displayName = emulator.displayName,
                    packageName = emulator.packageName,
                )
            },
            pendingConflictCount = current.pendingConflicts.size,
            metadataProviderConfigured = current.metadataProviderConfigured,
            retroAchievementsEnabled = current.retroAchievements.configured,
            assetPacks = current.physicalAssetPacks.map { pack ->
                DiagnosticAssetPack(
                    id = pack.id,
                    platformId = pack.platformId,
                    region = pack.region,
                    status = pack.status,
                )
            },
        )
        viewModelScope.launch {
            deviceDiagnosticReport.export(uri, input)
                .onSuccess {
                    _state.update {
                        it.copy(
                            storeMessage =
                                "Informe creado sin rutas, ROMs ni credenciales",
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            storeMessage = error.message
                                ?: "No se pudo crear el informe",
                        )
                    }
                }
        }
    }

    fun exportAppBackup(uri: Uri) {
        viewModelScope.launch {
            appBackupStore.export(uri)
                .onSuccess { summary ->
                    _state.update {
                        it.copy(
                            storeMessage = "Copia guardada: " + summary.preferenceCount +
                                " ajustes y " + summary.fileCount + " archivos de datos",
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            storeMessage = error.message ?: "No se pudo crear la copia",
                        )
                    }
                }
        }
    }

    fun importAppBackup(uri: Uri) {
        viewModelScope.launch {
            val result = appBackupStore.import(uri)
            if (result.isFailure) {
                val error = result.exceptionOrNull()
                _state.update {
                    it.copy(
                        storeMessage = error?.message ?: "No se pudo restaurar la copia",
                    )
                }
                return@launch
            }

            val summary = result.getOrThrow()
            reloadAfterBackupImport()
            _state.update {
                it.copy(
                    storeMessage = "Copia restaurada: " + summary.preferenceCount +
                        " ajustes y " + summary.fileCount +
                        " archivos. Si una carpeta no abre, volvé a autorizarla.",
                )
            }
        }
    }

    fun importTheme(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = getApplication<Application>().contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: error("No se pudo leer el archivo")
                val imported = ThemeDefinition.fromJson(raw, generateNewId = true)
                val themes = themeStore.saveCustom(imported)
                _state.update {
                    it.copy(
                        themes = themes,
                        selectedTheme = imported,
                        storeMessage = "Tema importado",
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(storeMessage = error.message ?: "El tema no es válido")
                }
            }
        }
    }

    fun exportSelectedTheme(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver
                    .openOutputStream(uri, "wt")
                    ?.bufferedWriter()
                    ?.use { it.write(_state.value.selectedTheme.toJson()) }
                    ?: error("No se pudo crear el archivo")
            }.onSuccess {
                _state.update { it.copy(storeMessage = "Tema exportado") }
            }.onFailure { error ->
                _state.update {
                    it.copy(storeMessage = error.message ?: "No se pudo exportar el tema")
                }
            }
        }
    }

    fun createTheme(
        name: String,
        primary: String,
        secondary: String,
        background: String,
        surface: String,
        surfaceVariant: String,
        text: String,
        mutedText: String,
        error: String,
    ) {
        runCatching {
            ThemeDefinition(
                id = "",
                name = name,
                dark = true,
                primary = primary,
                secondary = secondary,
                background = background,
                surface = surface,
                surfaceVariant = surfaceVariant,
                text = text,
                mutedText = mutedText,
                error = error,
            ).validated()
        }.onSuccess { theme ->
            val themes = themeStore.saveCustom(theme)
            _state.update {
                it.copy(
                    themes = themes,
                    selectedTheme = theme,
                    storeMessage = "Tema guardado",
                )
            }
        }.onFailure { failure ->
            _state.update {
                it.copy(storeMessage = failure.message ?: "Revisá los colores del tema")
            }
        }
    }

    fun connectRetroAchievements(username: String, apiKey: String) {
        val credentials = RetroAchievementsCredentials(username.trim(), apiKey.trim())
        if (credentials.username.isBlank() || credentials.apiKey.isBlank()) {
            _state.update {
                it.copy(
                    retroAchievements = it.retroAchievements.copy(
                        message = "Ingresá usuario y Web API Key",
                    ),
                )
            }
            return
        }
        validateRetroAchievements(credentials, saveOnSuccess = true)
    }

    fun disconnectRetroAchievements() {
        retroAchievementsCredentialsStore.clear()
        retroAchievementsCacheStore.clear()
        _state.update {
            it.copy(
                retroAchievements = RetroAchievementsUiState(
                    message = "Cuenta de RetroAchievements desconectada",
                ),
            )
        }
    }

    fun refreshRetroAchievementsActivity() {
        val credentials = retroAchievementsCredentialsStore.load() ?: return
        validateRetroAchievements(credentials, saveOnSuccess = false)
    }

    fun refreshGameMetadata(gameId: String) {
        if (!metadataProxyClient.isConfigured) {
            _state.update {
                it.copy(storeMessage = "El servicio de scraping todavía no está configurado")
            }
            return
        }
        val game = _state.value.libraryGames.firstOrNull { it.id == gameId } ?: return
        viewModelScope.launch { fetchMetadata(game) }
    }

    fun updateRentalSettings(settings: RentalSettings) {
        val safe = settings.normalized()
        rentalSettingsStore.save(safe)
        _state.update { it.copy(rentalSettings = safe, storeMessage = "Reglas actualizadas") }

        viewModelScope.launch {
            val invalidated = _state.value.rentalState.copy(cycle = null)
            rentalStateStore.save(invalidated)
            val refreshed = prepareStore(
                games = _state.value.libraryGames,
                metadataByGameId = _state.value.metadataByGameId,
            )
            _state.update { it.copy(rentalState = refreshed) }
        }
    }

    fun rentGame(gameId: String) {
        val current = _state.value
        if (current.rentalsThisVisit >= current.rentalSettings.maxRentalsPerVisit) {
            _state.update { it.copy(storeMessage = "Se alcanzó el límite de esta visita") }
            return
        }

        viewModelScope.launch {
            when (
                val result = rentalEngine.rent(
                    state = _state.value.rentalState,
                    gameId = gameId,
                    nowMillis = System.currentTimeMillis(),
                    maxActiveRentals = _state.value.rentalSettings.maxActiveRentals,
                )
            ) {
                is RentResult.Rejected -> {
                    _state.update { it.copy(storeMessage = result.reason) }
                }
                is RentResult.Success -> {
                    rentalStateStore.save(result.state)
                    _state.update {
                        it.copy(
                            rentalState = result.state,
                            rentalsThisVisit = it.rentalsThisVisit + 1,
                            storeMessage = "Juego alquilado",
                        )
                    }
                }
            }
        }
    }

    fun setReplayEnabled(gameId: String, enabled: Boolean) {
        viewModelScope.launch {
            val updated = rentalEngine.setReplayEnabled(
                state = _state.value.rentalState,
                gameId = gameId,
                enabled = enabled,
            )
            rentalStateStore.save(updated)
            _state.update {
                it.copy(
                    rentalState = updated,
                    storeMessage = if (enabled) {
                        "El juego terminado podrá volver a aparecer"
                    } else {
                        "El juego terminado vuelve a quedar fuera del mostrador"
                    },
                )
            }
        }
    }

    fun returnGame(gameId: String, outcome: ReturnOutcome) {
        viewModelScope.launch {
            val updated = rentalEngine.returnGame(
                state = _state.value.rentalState,
                gameId = gameId,
                outcome = outcome,
                nowMillis = System.currentTimeMillis(),
                abandonedCooldownCycles = _state.value.rentalSettings.abandonedCooldownCycles,
            )
            rentalStateStore.save(updated)
            _state.update {
                it.copy(
                    rentalState = updated,
                    storeMessage = when (outcome) {
                        ReturnOutcome.Completed -> "Marcado como terminado y devuelto"
                        ReturnOutcome.Abandoned -> "Devuelto; podrá reaparecer después del plazo configurado"
                        ReturnOutcome.Unfinished -> "Devuelto sin terminar"
                    },
                )
            }
        }
    }

    fun playGame(gameId: String, launchContext: Context) {
        val game = _state.value.libraryGames.firstOrNull { it.id == gameId }
        if (game == null) {
            _state.update { it.copy(storeMessage = "El archivo del juego ya no está disponible") }
            return
        }
        launchWithConfiguredPlayer(game.platformId, game.preferredRomUri, launchContext, test = false)
    }

    fun clearStoreMessage() {
        _state.update { it.copy(storeMessage = null) }
    }

    fun rescanLibrary() {
        if (_state.value.scanSummary.isScanning) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    scanSummary = it.scanSummary.copy(
                        isScanning = true,
                        progress = 0f,
                        progressStage = "Preparando el análisis…",
                        currentLocation = null,
                        errors = emptyList(),
                    ),
                )
            }

            val activePlatforms = InitialPlatforms.all.filter {
                it.id in _state.value.selectedPlatformIds
            }
            val output = scanner.scan(
                platforms = activePlatforms,
                folderUris = _state.value.folderUris,
            ) { progress ->
                val fraction = if (progress.totalFiles > 0) {
                    progress.completedFiles.toFloat() / progress.totalFiles
                } else {
                    0f
                }
                val location = listOfNotNull(
                    progress.platformName,
                    progress.folderName,
                ).joinToString(" · ").ifBlank { null }
                _state.update {
                    it.copy(
                        scanSummary = it.scanSummary.copy(
                            progress = 0.05f + fraction.coerceIn(0f, 1f) * 0.55f,
                            progressStage = if (progress.totalFiles > 0) {
                                "Leyendo ROMs (" + progress.completedFiles + "/" +
                                    progress.totalFiles + ")"
                            } else {
                                "Revisando carpetas…"
                            },
                            currentLocation = location,
                        ),
                    )
                }
            }
            val previous = snapshotStore.load()
            _state.update {
                it.copy(
                    scanSummary = it.scanSummary.copy(
                        progress = 0.62f,
                        progressStage = "Comparando posibles duplicados…",
                        currentLocation = null,
                    ),
                )
            }
            val files = hashService.hashPotentialExactDuplicates(
                current = output.files,
                previous = previous,
            ) { progress ->
                val fraction = if (progress.totalFiles > 0) {
                    progress.completedFiles.toFloat() / progress.totalFiles
                } else {
                    1f
                }
                _state.update {
                    it.copy(
                        scanSummary = it.scanSummary.copy(
                            progress = 0.62f + fraction.coerceIn(0f, 1f) * 0.28f,
                            progressStage = if (progress.totalFiles > 0) {
                                "Verificando duplicados (" + progress.completedFiles + "/" +
                                    progress.totalFiles + ")"
                            } else {
                                "No hay archivos que necesiten hash"
                            },
                            currentLocation = progress.currentFileName,
                        ),
                    )
                }
            }

            val previousByIdentity = previous.associateBy { it.identity }
            val currentByIdentity = files.associateBy { it.identity }

            val newFiles = currentByIdentity.keys.count { it !in previousByIdentity }
            val missingFiles = previousByIdentity.keys.count { it !in currentByIdentity }
            val changedFiles = currentByIdentity.values.count { current ->
                val old = previousByIdentity[current.identity]
                old != null && old.fingerprint != current.fingerprint
            }

            _state.update {
                it.copy(
                    scanSummary = it.scanSummary.copy(
                        progress = 0.94f,
                        progressStage = "Preparando resultados…",
                        currentLocation = null,
                    ),
                )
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
            val libraryGames = libraryGameBuilder.build(
                files = files,
                conflicts = conflicts,
                resolutionFor = reviewStore::resolution,
            )

            snapshotStore.save(files)
            val availableGameIds = libraryGames.mapTo(mutableSetOf()) { it.id }
            val cachedMetadata = metadataCacheStore.load()
                .filterKeys { it in availableGameIds }
            val rentalState = prepareStore(libraryGames, cachedMetadata)
            val plannedMetadataRequestIds = metadataRequestPlanner.plan(
                stockGameIds = rentalState.stockGameIds,
                activeRentalIds = rentalState.activeRentals.map { it.gameId },
                cached = cachedMetadata.values.map { item ->
                    CachedMetadataStatus(
                        gameId = item.gameId,
                        fetchedAtMillis = item.fetchedAtMillis,
                        complete = item.complete,
                    )
                },
                nowMillis = System.currentTimeMillis(),
            )
            val metadataRequestIds = if (metadataProxyClient.isConfigured) {
                plannedMetadataRequestIds
            } else {
                emptyList()
            }
            val metadataStates = libraryGames.associate { game ->
                game.id to when {
                    cachedMetadata[game.id] != null -> MetadataLoadState(MetadataLoadStatus.Ready)
                    game.id in metadataRequestIds -> MetadataLoadState(MetadataLoadStatus.Queued)
                    !metadataProxyClient.isConfigured -> MetadataLoadState(
                        MetadataLoadStatus.Disabled,
                        "Scraping desactivado hasta configurar el servicio",
                    )
                    else -> MetadataLoadState(MetadataLoadStatus.Idle)
                }
            }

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
                    sampleRomUris = files
                        .groupBy { file -> file.platformId }
                        .mapValues { entry -> entry.value.first().uri },
                    libraryGames = libraryGames,
                    rentalState = rentalState,
                    metadataByGameId = cachedMetadata,
                    metadataRequestIds = metadataRequestIds,
                    metadataStates = metadataStates,
                )
            }
            refreshVisibleMetadata(libraryGames, metadataRequestIds)
        }
    }

    private suspend fun refreshVisibleMetadata(
        games: List<LibraryGame>,
        requestIds: List<String>,
    ) {
        if (!metadataProxyClient.isConfigured || requestIds.isEmpty()) return
        val gamesById = games.associateBy { it.id }

        requestIds.forEach { gameId ->
            val game = gamesById[gameId] ?: return@forEach
            fetchMetadata(game)
        }
    }

    private suspend fun fetchMetadata(game: LibraryGame) {
        _state.update {
            it.copy(
                metadataStates = it.metadataStates +
                    (game.id to MetadataLoadState(MetadataLoadStatus.Loading)),
            )
        }
        val sha1 = game.preferredRomSha1 ?: hashService.sha1(game.preferredRomUri)
        if (sha1 == null) {
            markMetadataFailure(game.id, "No se pudo identificar el archivo de la ROM")
            return
        }

        metadataProxyClient.fetch(game, sha1)
            .onSuccess { metadata ->
                val updated = _state.value.metadataByGameId + (game.id to metadata)
                metadataCacheStore.save(updated.values)
                _state.update {
                    it.copy(
                        metadataByGameId = updated,
                        metadataRequestIds = it.metadataRequestIds - game.id,
                        metadataStates = it.metadataStates +
                            (game.id to MetadataLoadState(MetadataLoadStatus.Ready)),
                    )
                }
            }
            .onFailure { error ->
                markMetadataFailure(
                    game.id,
                    error.message ?: "No se pudo descargar la ficha",
                )
            }
    }

    private fun markMetadataFailure(gameId: String, message: String) {
        _state.update {
            it.copy(
                metadataRequestIds = it.metadataRequestIds - gameId,
                metadataStates = it.metadataStates +
                    (gameId to MetadataLoadState(MetadataLoadStatus.Failed, message)),
            )
        }
    }

    private suspend fun prepareStore(
        games: List<LibraryGame>,
        metadataByGameId: Map<String, GameMetadata>,
    ): RentalStoreState {
        val persisted = rentalStateStore.load()
        val availableIds = games.mapTo(mutableSetOf()) { it.id }
        val sanitized = persisted.copy(
            stockGameIds = persisted.stockGameIds.filter { it in availableIds },
            activeRentals = persisted.activeRentals.filter { it.gameId in availableIds },
        )
        val settings = _state.value.rentalSettings
        val cycle = LocalDate.now().toEpochDay() / settings.refreshEveryDays.toLong()
        val current = rentalEngine.ensureCurrentStock(
            state = sanitized,
            games = games.map { game ->
                RentalGame(
                    id = game.id,
                    title = game.title,
                    platformId = game.platformId,
                    primaryGenre = metadataByGameId[game.id]?.primaryGenre,
                    franchise = metadataByGameId[game.id]?.franchise,
                )
            },
            rules = settings.shelfRules(),
            cycle = cycle,
            seed = cycle xor 0x52454E54L,
        )
        rentalStateStore.save(current)
        return current
    }

    private var launching = false

    private fun launchWithConfiguredPlayer(
        platformId: String,
        romUri: String?,
        launchContext: Context,
        test: Boolean,
    ) {
        if (launching) return
        launching = true
        viewModelScope.launch {
            try {
                val playerId = _state.value.selectedPlayerIds[platformId]
                val emulator = playerId?.let(::resolvePlayer)
                val result = if (emulator == null) {
                    LaunchResult(LaunchStatus.MissingPlayer)
                } else {
                    emulatorLauncher.launch(emulator, platformId, romUri, launchContext)
                }
                val message = when (result.status) {
                    LaunchStatus.Requested -> "Solicitud enviada. Falta confirmar si el juego arrancó."
                    LaunchStatus.AppOnly -> if (result.route == null) {
                        "Solo se pidió abrir la aplicación. No se envió una ROM."
                    } else {
                        "Falló el envío de la ROM. Solo se pidió abrir la aplicación. Revisá la plantilla."
                    }
                    LaunchStatus.MissingPlayer -> "Elegí un emulador instalado en Biblioteca."
                    LaunchStatus.AccessDenied -> "Revisá los permisos del emulador y volvé a vincular la carpeta."
                    LaunchStatus.MissingCore -> "Indicá un core instalado en Opciones de lanzamiento."
                    LaunchStatus.PathUnavailable -> "No hay ruta local segura. Desactivá el modo de ruta y probá con URI."
                    LaunchStatus.InvalidSettings -> "Restablecé las opciones de lanzamiento."
                    LaunchStatus.Rejected -> "Android rechazó la solicitud. Revisá la actividad o elegí otra aplicación."
                    else -> return@launch
                }
                _state.update {
                    it.copy(
                        lastLaunch = result,
                        lastPlayer = diagnosticPlayer(playerId),
                        pendingTest = test && result.status == LaunchStatus.Requested,
                        launchMessage = if (test) message else it.launchMessage,
                        storeMessage = if (test) it.storeMessage else message,
                    )
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: RuntimeException) {
                val message = "No se pudo iniciar el emulador. Revisá las opciones de lanzamiento."
                _state.update {
                    it.copy(
                        lastLaunch = LaunchResult(LaunchStatus.Rejected),
                        lastPlayer = null,
                        launchMessage = message,
                        storeMessage = message,
                    )
                }
            } finally {
                launching = false
            }
        }
    }

    fun reportTest(played: Boolean?) {
        _state.update {
            if (!it.pendingTest) return@update it
            val status = it.lastLaunch?.status?.reported(played) ?: return@update it
            it.copy(
                pendingTest = false,
                lastLaunch = it.lastLaunch?.copy(status = status),
                launchMessage = when (played) {
                    true -> "Confirmaste que el juego arrancó en esta prueba."
                    false -> "El juego no arrancó. Revisá la plantilla, el core y los permisos."
                    null -> "Solicitud enviada sin confirmación."
                },
            )
        }
    }

    private fun refreshRetroAchievements() {
        val credentials = retroAchievementsCredentialsStore.load() ?: return
        _state.update {
            it.copy(
                retroAchievements = RetroAchievementsUiState(
                    username = credentials.username,
                    configured = true,
                    isChecking = true,
                ),
            )
        }
        viewModelScope.launch {
            val cached = retroAchievementsCacheStore.load()
                ?.takeIf { it.profile.username.equals(credentials.username, ignoreCase = true) }
            if (cached != null) {
                _state.update {
                    it.copy(
                        retroAchievements = cached.toUiState(
                            isChecking = !cached.isFresh(),
                            message = if (cached.isFresh()) {
                                "Actividad actualizada"
                            } else {
                                "Mostrando actividad guardada; actualizando…"
                            },
                        ),
                    )
                }
                if (cached.isFresh()) return@launch
            }
            validateRetroAchievements(credentials, saveOnSuccess = false)
        }
    }

    private fun validateRetroAchievements(
        credentials: RetroAchievementsCredentials,
        saveOnSuccess: Boolean,
    ) {
        _state.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    username = credentials.username,
                    configured = true,
                    isChecking = true,
                    message = "Comprobando cuenta…",
                ),
            )
        }
        viewModelScope.launch {
            retroAchievementsClient.dashboard(credentials)
                .onSuccess { dashboard ->
                    if (saveOnSuccess) retroAchievementsCredentialsStore.save(credentials)
                    retroAchievementsCacheStore.save(dashboard)
                    _state.update {
                        it.copy(
                            retroAchievements = dashboard.toUiState(
                                message = if (saveOnSuccess) {
                                    "Cuenta conectada"
                                } else {
                                    "Actividad actualizada"
                                },
                            ),
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        val previous = it.retroAchievements
                        it.copy(
                            retroAchievements = previous.copy(
                                username = credentials.username,
                                configured = previous.configured || !saveOnSuccess,
                                connected = previous.connected,
                                isChecking = false,
                                message = error.message ?: "No se pudo conectar",
                            ),
                        )
                    }
                }
        }
    }

    private fun RetroAchievementsDashboard.toUiState(
        isChecking: Boolean = false,
        message: String,
    ) = RetroAchievementsUiState(
        username = profile.username,
        configured = true,
        connected = true,
        isChecking = isChecking,
        totalPoints = profile.totalPoints,
        totalSoftcorePoints = profile.totalSoftcorePoints,
        motto = profile.motto,
        avatarUrl = profile.avatarUrl,
        richPresence = profile.richPresence,
        recentGames = recentGames,
        recentUnlocks = recentUnlocks,
        lastUpdatedMillis = fetchedAtMillis,
        message = message,
    )

    private fun RetroAchievementsDashboard.isFresh(): Boolean =
        System.currentTimeMillis() - fetchedAtMillis < RETRO_ACHIEVEMENTS_CACHE_MILLIS

    private var discoveryJob: kotlinx.coroutines.Job? = null

    fun refreshEmulators() {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            val (known, apps) = withContext(Dispatchers.IO) {
                emulatorDiscovery.installedKnownEmulators() to emulatorDiscovery.launchableApplications()
            }
            _state.update { it.copy(installedEmulators = known, launchableApps = apps) }
            autoSelectSinglePlayers()
        }
    }

    private fun autoSelectSinglePlayers() {
        val current = _state.value
        val selections = current.selectedPlayerIds.toMutableMap()
        var changed = false

        current.selectedPlatformIds.forEach { platformId ->
            if (selections[platformId] != null) return@forEach
            val compatible = current.installedEmulators.filter {
                platformId in it.platformIds
            }
            if (compatible.size == 1) {
                val emulator = compatible.single()
                emulatorPreferences.selectPlayer(platformId, emulator.id)
                selections[platformId] = emulator.id
                changed = true
            }
        }

        if (changed) {
            _state.update { it.copy(selectedPlayerIds = selections) }
        }
    }

    private fun resolvePlayer(playerId: String): EmulatorDefinition? =
        _state.value.installedEmulators.firstOrNull { it.id == playerId }
            ?: if (playerId.startsWith("generic:")) {
                val packageName = playerId.removePrefix("generic:")
                _state.value.launchableApps
                    .firstOrNull { it.packageName == packageName }
                    ?.let(EmulatorDefinition::generic)
            } else {
                null
            }

    private suspend fun reloadAfterBackupImport() {
        val selectedPlatforms = preferences.selectedPlatformIds()
        val restoredThemes = themeStore.themes()
        _state.update {
            it.copy(
                onboardingPage = preferences.onboardingPage().coerceIn(0, 6),
                onboardingComplete = preferences.onboardingComplete(),
                selectedPlatformIds = selectedPlatforms,
                folderUris = InitialPlatforms.all.associate { platform ->
                    platform.id to preferences.folderUris(platform.id)
                },
                selectedPlayerIds = InitialPlatforms.all.mapNotNull { platform ->
                    emulatorPreferences.selectedPlayerId(platform.id)
                        ?.let { playerId -> platform.id to playerId }
                }.toMap(),
                rentalSettings = rentalSettingsStore.load(),
                rentalState = rentalStateStore.load(),
                metadataByGameId = metadataCacheStore.load(),
                themes = restoredThemes,
                selectedTheme = themeStore.selected(),
            )
        }
        refreshEmulators()
        if (_state.value.folderUris.values.any { it.isNotEmpty() }) {
            rescanLibrary()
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
