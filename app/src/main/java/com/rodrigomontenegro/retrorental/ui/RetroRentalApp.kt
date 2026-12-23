package com.rodrigomontenegro.retrorental.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rodrigomontenegro.retrorental.ui.main.MainExperience
import com.rodrigomontenegro.retrorental.ui.onboarding.OnboardingPage
import com.rodrigomontenegro.retrorental.ui.onboarding.OnboardingScreen
import com.rodrigomontenegro.retrorental.ui.theme.RetroRentalTheme

@Composable
fun RetroRentalApp(viewModel: RetroRentalViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val launchContext = LocalContext.current
    val pages = OnboardingPage.entries
    val currentPage = state.onboardingPage.coerceIn(0, pages.lastIndex)

    RetroRentalTheme(theme = state.selectedTheme) {
        if (state.pendingTest) {
            AlertDialog(
                onDismissRequest = { viewModel.reportTest(null) },
                title = { Text("¿Arrancó el juego?") },
                text = { Text("Confirmá solo si viste el juego en ejecución. Abrir el menú del emulador no alcanza.") },
                confirmButton = {
                    TextButton(onClick = { viewModel.reportTest(true) }) { Text("Sí, arrancó") }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.reportTest(false) }) { Text("No arrancó") }
                },
            )
        }
        Surface(modifier = Modifier.fillMaxSize()) {
        if (state.onboardingComplete) {
            MainExperience(
                games = state.libraryGames,
                rentalState = state.rentalState,
                scanSummary = state.scanSummary,
                metadataByGameId = state.metadataByGameId,
                metadataQueuedCount = state.metadataRequestIds.size,
                metadataStates = state.metadataStates,
                metadataProviderConfigured = state.metadataProviderConfigured,
                rentalSettings = state.rentalSettings,
                rentalsThisVisit = state.rentalsThisVisit,
                pendingConflicts = state.pendingConflicts,
                selectedPlatformIds = state.selectedPlatformIds,
                folderUris = state.folderUris,
                installedEmulators = state.installedEmulators,
                launchableApps = state.launchableApps,
                selectedPlayerIds = state.selectedPlayerIds,
                launchMessage = state.launchMessage,
                retroAchievements = state.retroAchievements,
                physicalAssetPacks = state.physicalAssetPacks,
                appUpdate = state.appUpdate,
                themes = state.themes,
                selectedTheme = state.selectedTheme,
                message = state.storeMessage,
                onRent = viewModel::rentGame,
                onPlay = { gameId -> viewModel.playGame(gameId, launchContext) },
                onReturn = viewModel::returnGame,
                onSetReplayEnabled = viewModel::setReplayEnabled,
                onRescan = viewModel::rescanLibrary,
                onStartStoreVisit = viewModel::startStoreVisit,
                onUpdateSettings = viewModel::updateRentalSettings,
                onResolveConflict = viewModel::resolveConflict,
                onTogglePlatform = viewModel::togglePlatform,
                onFolderSelected = viewModel::addFolder,
                onRemoveFolder = viewModel::removeFolder,
                onSelectPlayer = viewModel::selectPlayer,
                onTestPlayer = { platformId ->
                    viewModel.testPlayer(platformId, launchContext)
                },
                onConnectRetroAchievements = viewModel::connectRetroAchievements,
                onDisconnectRetroAchievements = viewModel::disconnectRetroAchievements,
                onRefreshRetroAchievements = viewModel::refreshRetroAchievementsActivity,
                onRefreshGameMetadata = viewModel::refreshGameMetadata,
                onImportPhysicalAssetPack = viewModel::importPhysicalAssetPack,
                onCheckForUpdates = viewModel::checkForUpdates,
                onOpenUpdateDownload = viewModel::openUpdateDownload,
                onExportDeviceDiagnostic = viewModel::exportDeviceDiagnostic,
                onExportAppBackup = viewModel::exportAppBackup,
                onImportAppBackup = viewModel::importAppBackup,
                onSelectTheme = viewModel::selectTheme,
                onImportTheme = viewModel::importTheme,
                onExportTheme = viewModel::exportSelectedTheme,
                onCreateTheme = viewModel::createTheme,
            )
        } else {
            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    val direction = if (targetState > initialState) {
                        AnimatedContentTransitionScope.SlideDirection.Left
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.Right
                    }
                    (slideIntoContainer(direction, tween(280)) + fadeIn(tween(180)))
                        .togetherWith(slideOutOfContainer(direction, tween(280)) + fadeOut(tween(140)))
                },
                label = "onboarding-page",
            ) { pageIndex ->
                OnboardingScreen(
                    page = pages[pageIndex],
                    pageNumber = pageIndex + 1,
                    pageCount = pages.size,
                    selectedPlatformIds = state.selectedPlatformIds,
                    folderUris = state.folderUris,
                    scanSummary = state.scanSummary,
                    pendingConflicts = state.pendingConflicts,
                    reviewedConflictCount = state.reviewedConflictCount,
                    installedEmulators = state.installedEmulators,
                    launchableApps = state.launchableApps,
                    selectedPlayerIds = state.selectedPlayerIds,
                    sampleRomUris = state.sampleRomUris,
                    launchMessage = state.launchMessage,
                    onTogglePlatform = viewModel::togglePlatform,
                    onSetAllPlatforms = viewModel::setAllPlatforms,
                    onAutoDetectRomFolders = viewModel::autoDetectRomFolders,
                    onFolderSelected = viewModel::addFolder,
                    onRemoveFolder = viewModel::removeFolder,
                    onResolveConflict = viewModel::resolveConflict,
                    onSelectPlayer = viewModel::selectPlayer,
                    onTestPlayer = { platformId ->
                        viewModel.testPlayer(platformId, launchContext)
                    },
                    onRescan = viewModel::rescanLibrary,
                    onBack = { viewModel.setOnboardingPage(pageIndex - 1) },
                    onNext = { viewModel.setOnboardingPage(pageIndex + 1) },
                    onFinish = viewModel::completeOnboarding,
                )
            }
        }
        }
    }
}
