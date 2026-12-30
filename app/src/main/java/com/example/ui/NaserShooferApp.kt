package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameScreen
import com.example.engine.Naser3DViewport
import com.example.ui.screens.DeliveryCompleteOverlay
import com.example.ui.screens.DeliveryFailedOverlay
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.PauseOverlay

@Composable
fun NaserShooferApp(
    viewModel: GameViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
                onOpenMarketplace = { viewModel.navigateTo(GameScreen.MARKETPLACE) },
                onOpenGarage = { viewModel.navigateTo(GameScreen.GARAGE) },
                onToggleSound = viewModel::toggleSound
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
                onTalkToAkbar = viewModel::triggerAkbarMechanicBanter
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
