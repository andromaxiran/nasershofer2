package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameScreen
import com.example.engine.Naser3DViewport
import com.example.ui.screens.BazaarShopScreen
import com.example.ui.screens.DeliveryCompleteOverlay
import com.example.ui.screens.DeliveryFailedOverlay
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoryScreen

@Composable
fun NaserShooferApp(
    viewModel: GameViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.setAppForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live 3D OpenGL ES world shared seamlessly across Main Menu, Garage & Gameplay!
        Naser3DViewport(
            renderer = viewModel.renderer,
            modifier = Modifier.fillMaxSize()
        )

        when (state.screen) {
            GameScreen.MAIN_MENU -> MainMenuScreen(
                state = state,
                onQuickDrive = viewModel::quickDrive,
                onOpenStory = { viewModel.navigateTo(GameScreen.STORY) },
                onOpenMarketplace = { viewModel.navigateTo(GameScreen.MARKETPLACE) },
                onOpenGarage = { viewModel.navigateTo(GameScreen.GARAGE) },
                onOpenBazaarShop = { viewModel.navigateTo(GameScreen.BAZAAR_SHOP) },
                onOpenLeaderboard = { viewModel.navigateTo(GameScreen.LEADERBOARD) },
                onOpenSettings = { viewModel.openSettings(GameScreen.MAIN_MENU) },
                onToggleSound = viewModel::toggleSound,
                onToggleMusic = viewModel::toggleMusic
            )

            GameScreen.STORY -> StoryScreen(
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                onSlideChanged = viewModel::playStorySlideAudio,
                onStartStoryMission = viewModel::quickDrive
            )

            GameScreen.MARKETPLACE -> MarketplaceScreen(
                state = state,
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                onFilterBiome = viewModel::setRouteFilter,
                onAcceptContract = viewModel::startContract
            )

            GameScreen.GARAGE -> GarageScreen(
                state = state,
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                onSelectTab = viewModel::setGarageTab,
                onPurchaseUpgrade = viewModel::purchaseUpgrade,
                onSelectLivery = viewModel::selectOrBuyLivery,
                onOpenBazaarShop = { viewModel.navigateTo(GameScreen.BAZAAR_SHOP) },
                onTalkToAkbar = viewModel::triggerAkbarMechanicBanter
            )

            GameScreen.BAZAAR_SHOP -> BazaarShopScreen(
                state = state,
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                onConnect = viewModel::connectBazaar,
                onRestorePurchases = viewModel::restoreBazaarPurchases,
                onPurchase = viewModel::buyBazaarProduct
            )

            GameScreen.LEADERBOARD -> LeaderboardScreen(
                state = state,
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
            )

            GameScreen.SETTINGS -> SettingsScreen(
                state = state,
                onBack = viewModel::closeSettings,
                onUpdateSettings = viewModel::updateSettings,
                onNextRandomTrack = viewModel::nextRandomMusicTrack,
                onResetSettings = viewModel::resetSettingsToDefaults,
                onResetAllProgress = viewModel::resetAllProgress
            )

            GameScreen.GAMEPLAY -> {
                GameplayScreen(
                    state = state,
                    physics = viewModel.physics,
                    onTogglePause = viewModel::togglePause,
                    onCycleCamera = viewModel::cycleCamera,
                    onToggleHeadlights = viewModel::toggleHeadlights,
                    onToggleSound = viewModel::toggleSound,
                    onToggleSteeringMode = viewModel::toggleSteeringMode,
                    onSetGearMode = viewModel::setGearMode,
                    onPressHorn = viewModel::pressHorn,
                    onCargoAction = viewModel::triggerCargoAction
                )
                if (state.isPaused) {
                    PauseOverlay(
                        musicEnabled = state.progress.musicEnabled,
                        currentTrackNameFa = state.currentTrackNameFa,
                        onToggleMusic = viewModel::toggleMusic,
                        onNextRandomTrack = viewModel::nextRandomMusicTrack,
                        onOpenSettings = { viewModel.openSettings(GameScreen.GAMEPLAY) },
                        onResume = viewModel::togglePause,
                        onRetry = viewModel::retryContract,
                        onExitToMenu = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
                    )
                }
                state.deliverySummary?.let { summary ->
                    DeliveryCompleteOverlay(
                        summary = summary,
                        onOpenMarketplace = { viewModel.navigateTo(GameScreen.MARKETPLACE) },
                        onOpenGarage = { viewModel.navigateTo(GameScreen.GARAGE) }
                    )
                }
                state.failReasonFa?.let { reason ->
                    DeliveryFailedOverlay(
                        reasonFa = reason,
                        onRetry = viewModel::retryContract,
                        onExitToMenu = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
                    )
                }
            }
        }
    }
}
