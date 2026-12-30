package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.CameraMode
import com.example.data.CargoContract
import com.example.data.DeliverySummary
import com.example.data.DrivePhase
import com.example.data.GameCatalog
import com.example.data.GameRepository
import com.example.data.GameScreen
import com.example.data.GameUiState
import com.example.data.GearMode
import com.example.data.NaserDialogue
import com.example.data.NaserMood
import com.example.data.PlayerProgress
import com.example.data.RouteBiome
import com.example.data.TruckLivery
import com.example.data.UpgradeType
import com.example.engine.NaserGLRenderer
import com.example.engine.TruckPhysicsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GameRepository(application)
    val soundEngine = SoundEngine(application)
    val physics = TruckPhysicsEngine()

    val renderer: NaserGLRenderer = NaserGLRenderer(
        physics = physics,
        onTick = ::syncFromEngine
    )

    private val _uiState = MutableStateFlow(
        GameUiState(
            contracts = GameCatalog.contracts,
            selectedContract = GameCatalog.contracts.first(),
            activeBiome = RouteBiome.ZAGROS_PASS
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var dialogueClearAtMs = 0L
    private var completedHandled = false
    private var failedHandled = false
    private var lastPhaseObserved = DrivePhase.APPROACHING_PICKUP

    init {
        physics.setupMenuShowcase(RouteBiome.ZAGROS_PASS)
        viewModelScope.launch {
            val saved = repo.progressFlow.first()
            applyProgress(saved)
        }
    }

    private fun applyProgress(progress: PlayerProgress) {
        soundEngine.enabled = progress.soundEnabled
        soundEngine.musicEnabled = progress.musicEnabled
        soundEngine.syncMusicPlayback()
        renderer.playerProgress = progress
        renderer.currentLiveryId = progress.activeLiveryId
        _uiState.update { it.copy(progress = progress) }
    }

    private fun persist(progress: PlayerProgress) {
        applyProgress(progress)
        viewModelScope.launch {
            repo.saveProgress(progress)
        }
    }

    private fun syncFromEngine() {
        val state = _uiState.value
        val inGameplay = state.screen == GameScreen.GAMEPLAY && !state.isPaused

        // Update live procedural engine sound
        soundEngine.engineActive = inGameplay &&
            physics.phase != DrivePhase.COMPLETED &&
            physics.phase != DrivePhase.FAILED
        soundEngine.rpmRatio = physics.rpmRatio
        soundEngine.throttle = if (physics.gasPressed) 1f else 0f
        soundEngine.screechLevel = if (physics.brakePressed && kotlin.math.abs(physics.speedMps) > 8f) 0.7f else 0f

        if (physics.lastBumpEvent) {
            soundEngine.playImpact()
            soundEngine.playNaserBreakdown()
            showDialogue(GameCatalog.bumpLines.random(), NaserMood.WORRIED)
        }
        if (physics.lastPotholeEvent) {
            soundEngine.playImpact()
            soundEngine.playNaserPothole()
            showDialogue(GameCatalog.potholeLines.random(), NaserMood.ANGRY)
        }
        if (physics.lastGearShiftEvent) {
            soundEngine.playGearShift()
        }
        if (physics.lastRefuelEvent) {
            soundEngine.playUiClick(high = true)
            showDialogue(GameCatalog.fuelLines.random(), NaserMood.HAPPY)
        }
        if (physics.lastHighSpeedEvent) {
            soundEngine.playNaserHighSpeed()
            showDialogue(GameCatalog.speedLines.random(), NaserMood.LAUGHING)
        }
        if (physics.lastLowFuelEvent) {
            soundEngine.playNaserLowFuel()
            showDialogue(GameCatalog.lowFuelLines.random(), NaserMood.WORRIED)
        }
        if (physics.lastHardBrakeEvent) {
            soundEngine.playNaserBrake()
            showDialogue(GameCatalog.brakeLines.random(), NaserMood.WORRIED)
        }
        if (physics.lastTunnelNightEvent) {
            soundEngine.playNaserNight()
            showDialogue(GameCatalog.nightLines.random(), NaserMood.HAPPY)
        }

        // Phase transition cues
        if (inGameplay && physics.phase != lastPhaseObserved) {
            lastPhaseObserved = physics.phase
            if (physics.phase == DrivePhase.HAULING) {
                soundEngine.playCargoClang()
                soundEngine.playNaserStart()
                showDialogue(GameCatalog.startDriveLines.random(), NaserMood.PROUD)
            }
        }

        val hud = physics.snapshotHud()
        var newSummary = state.deliverySummary
        var newFailReason = state.failReasonFa

        if (inGameplay && physics.phase == DrivePhase.COMPLETED && !completedHandled) {
            completedHandled = true
            val contract = state.selectedContract
            if (contract != null) {
                val integrityPct = (physics.cargoIntegrity * 100).toInt().coerceIn(0, 100)
                val base = contract.rewardTomans
                val integrityBonus = (base * 0.25f * physics.cargoIntegrity).toInt()
                val timeLeftRatio = ((contract.timeLimitSec - physics.elapsedSec) / contract.timeLimitSec.toFloat()).coerceIn(0f, 1f)
                val speedBonus = (base * 0.20f * timeLeftRatio).toInt()
                val total = base + integrityBonus + speedBonus
                val stars = when {
                    integrityPct >= 88 && timeLeftRatio >= 0.22f -> 3
                    integrityPct >= 65 -> 2
                    else -> 1
                }
                val xpGain = 90 + stars * 45
                val verdict = GameCatalog.deliveryWinLines.random()
                newSummary = DeliverySummary(
                    contractTitleFa = contract.titleFa,
                    baseReward = base,
                    integrityBonus = integrityBonus,
                    speedBonus = speedBonus,
                    totalEarned = total,
                    xpGained = xpGain,
                    stars = stars,
                    cargoIntegrityPct = integrityPct,
                    verdictFa = verdict
                )
                soundEngine.playFanfare()
                showDialogue(verdict, NaserMood.LAUGHING, speak = true)
                val updated = state.progress.copy(
                    moneyTomans = state.progress.moneyTomans + total,
                    xp = state.progress.xp + xpGain,
                    completedContractIds = state.progress.completedContractIds + contract.id
                )
                persist(updated)
            }
        } else if (inGameplay && physics.phase == DrivePhase.FAILED && !failedHandled) {
            failedHandled = true
            newFailReason = if (physics.fuelPct <= 0.001f) {
                "سوخت کامیون تمام شد! یادت باشه کنار پمپ‌بنزین توقف کنی."
            } else {
                "مهلت تحویل بار تمام شد! دفعه بعد یکم گاز بیشتری بده!"
            }
            soundEngine.playImpact()
            showDialogue("ای داد بیداد! این بار دیگه جور درنیومد…", NaserMood.ANGRY, speak = true)
        }

        val currentDialogue = if (state.dialogue != null && System.currentTimeMillis() > dialogueClearAtMs) {
            null
        } else {
            state.dialogue
        }

        _uiState.update {
            it.copy(
                hud = hud,
                dialogue = currentDialogue,
                deliverySummary = newSummary,
                failReasonFa = newFailReason
            )
        }
    }

    fun showDialogue(
        textFa: String,
        mood: NaserMood,
        speak: Boolean = false,
        speakerNameFa: String = "ناصر شوفر",
        isMechanic: Boolean = false,
        isRahman: Boolean = false
    ) {
        dialogueClearAtMs = System.currentTimeMillis() + 5200L
        _uiState.update {
            it.copy(
                dialogue = NaserDialogue(
                    textFa = textFa,
                    mood = mood,
                    speakerNameFa = speakerNameFa,
                    isMechanic = isMechanic,
                    isRahman = isRahman
                )
            )
        }
        if (speak) {
            soundEngine.speakNaser(textFa)
        }
    }

    fun triggerAkbarMechanicBanter() {
        showDialogue(
            textFa = GameCatalog.akbarMechanicLines.random(),
            mood = NaserMood.HAPPY,
            speakerNameFa = "اکبر مکانیک",
            isMechanic = true
        )
        soundEngine.playAkbarMechanic {
            showDialogue(
                textFa = GameCatalog.naserReplyMechanicLines.random(),
                mood = NaserMood.LAUGHING,
                speakerNameFa = "ناصر شوفر",
                isMechanic = false
            )
            soundEngine.playNaserReplyToAkbar()
        }
    }

    fun navigateTo(screen: GameScreen) {
        soundEngine.playUiClick()
        soundEngine.stopVoice()
        physics.isPaused = false
        renderer.currentScreen = screen
        if (screen == GameScreen.MAIN_MENU) {
            soundEngine.engineActive = false
            physics.setupMenuShowcase(_uiState.value.activeBiome)
            showDialogue("سلام رفیق! امروز کجا بار ببریم؟", NaserMood.HAPPY)
        } else if (screen == GameScreen.GARAGE) {
            soundEngine.engineActive = false
            triggerAkbarMechanicBanter()
        }
        _uiState.update {
            it.copy(
                screen = screen,
                isPaused = false,
                deliverySummary = null,
                failReasonFa = null
            )
        }
    }

    fun startContract(contract: CargoContract) {
        soundEngine.playUiClick(high = true)
        completedHandled = false
        failedHandled = false
        lastPhaseObserved = DrivePhase.APPROACHING_PICKUP

        renderer.currentBiome = contract.biome
        renderer.currentCargoType = contract.cargoType
        renderer.routeLengthMeters = contract.routeLengthMeters

        physics.isPaused = false
        physics.startContract(contract)
        renderer.currentScreen = GameScreen.GAMEPLAY

        _uiState.update {
            it.copy(
                screen = GameScreen.GAMEPLAY,
                selectedContract = contract,
                activeBiome = contract.biome,
                isPaused = false,
                deliverySummary = null,
                failReasonFa = null,
                hud = physics.snapshotHud()
            )
        }
        showDialogue(contract.comedyIntroFa, NaserMood.HAPPY)
        soundEngine.playNaserStart()
    }

    fun quickDrive() {
        val next = _uiState.value.contracts.firstOrNull {
            it.id !in _uiState.value.progress.completedContractIds
        } ?: _uiState.value.contracts.first()
        startContract(next)
    }

    fun retryContract() {
        val c = _uiState.value.selectedContract ?: GameCatalog.contracts.first()
        startContract(c)
    }

    fun setRouteFilter(biome: RouteBiome?) {
        soundEngine.playUiClick()
        _uiState.update { it.copy(selectedRouteFilter = biome) }
    }

    fun setGarageTab(tab: Int) {
        soundEngine.playUiClick()
        _uiState.update { it.copy(garageTab = tab) }
    }

    fun togglePause() {
        soundEngine.playUiClick()
        val next = !_uiState.value.isPaused
        physics.isPaused = next
        _uiState.update { it.copy(isPaused = next) }
    }

    fun toggleSound() {
        val updated = _uiState.value.progress.copy(soundEnabled = !_uiState.value.progress.soundEnabled)
        if (!updated.soundEnabled) soundEngine.stopVoice()
        persist(updated)
        if (updated.soundEnabled) soundEngine.playUiClick(high = true)
    }

    fun toggleMusic() {
        val updated = _uiState.value.progress.copy(musicEnabled = !_uiState.value.progress.musicEnabled)
        persist(updated)
        if (updated.soundEnabled) soundEngine.playUiClick(high = true)
    }

    fun setAppForeground(foreground: Boolean) {
        soundEngine.appForeground = foreground
        if (!foreground) {
            soundEngine.stopVoice()
            soundEngine.engineActive = false
        }
        soundEngine.syncMusicPlayback()
    }

    fun toggleSteeringMode() {
        soundEngine.playUiClick()
        val updated = _uiState.value.progress.copy(steeringWheelMode = !_uiState.value.progress.steeringWheelMode)
        persist(updated)
    }

    fun toggleHeadlights() {
        soundEngine.playUiClick()
        physics.headlightsOn = !physics.headlightsOn
        if (physics.headlightsOn && !soundEngine.isVoicePlaying) {
            soundEngine.playNaserNight()
            showDialogue(GameCatalog.nightLines.random(), NaserMood.HAPPY)
        }
        _uiState.update { it.copy(hud = it.hud.copy(headlightsOn = physics.headlightsOn)) }
    }

    fun cycleCamera() {
        soundEngine.playUiClick()
        val modes = CameraMode.entries
        val next = modes[(physics.cameraMode.ordinal + 1) % modes.size]
        physics.cameraMode = next
        _uiState.update { it.copy(hud = it.hud.copy(cameraMode = next)) }
    }

    fun setGearMode(mode: GearMode) {
        soundEngine.playGearShift()
        physics.gearMode = mode
        _uiState.update { it.copy(hud = it.hud.copy(gearMode = mode)) }
    }

    fun pressHorn() {
        soundEngine.playHorn()
        showDialogue(GameCatalog.hornLines.random(), NaserMood.LAUGHING, speak = true)
    }

    fun triggerCargoAction() {
        if (physics.isInPickupZone()) {
            soundEngine.playCargoClang()
            physics.triggerStartLoading()
            physics.cameraMode = CameraMode.INSPECTION
            showDialogue(
                textFa = GameCatalog.rahmanLines.random(),
                mood = NaserMood.HAPPY,
                speakerNameFa = "رحمان (مسئول بار)",
                isRahman = true
            )
            soundEngine.playRahman()
        } else if (physics.isInDeliveryZone()) {
            soundEngine.playCargoClang()
            physics.triggerStartUnloading()
            physics.cameraMode = CameraMode.INSPECTION
            showDialogue(
                textFa = "بار سالم رسید! دستت طلا ناصر جان، الان برگه‌ی تحویل رو امضا می‌کنم!",
                mood = NaserMood.PROUD,
                speakerNameFa = "رحمان (انبار مقصد)",
                isRahman = true
            )
            soundEngine.playRahman()
        }
    }

    fun purchaseUpgrade(type: UpgradeType) {
        val p = _uiState.value.progress
        val lvl = p.levelFor(type)
        if (lvl >= 5) return
        val cost = p.upgradeCost(type)
        if (p.moneyTomans < cost) {
            showDialogue("پول کم آوردیم رفیق! یه بار دیگه ببر پول درآریم!", NaserMood.WORRIED)
            return
        }
        soundEngine.playFanfare()
        val updated = when (type) {
            UpgradeType.ENGINE -> p.copy(moneyTomans = p.moneyTomans - cost, engineLevel = lvl + 1, xp = p.xp + 30)
            UpgradeType.BRAKES -> p.copy(moneyTomans = p.moneyTomans - cost, brakesLevel = lvl + 1, xp = p.xp + 30)
            UpgradeType.SUSPENSION -> p.copy(moneyTomans = p.moneyTomans - cost, suspensionLevel = lvl + 1, xp = p.xp + 30)
            UpgradeType.FUEL_TANK -> p.copy(moneyTomans = p.moneyTomans - cost, fuelLevel = lvl + 1, xp = p.xp + 30)
        }
        persist(updated)
        triggerAkbarMechanicBanter()
    }

    fun selectOrBuyLivery(livery: TruckLivery) {
        val p = _uiState.value.progress
        if (livery.id in p.ownedLiveryIds) {
            soundEngine.playUiClick(high = true)
            persist(p.copy(activeLiveryId = livery.id))
            showDialogue("چه رنگی! جاده می‌درخشه!", NaserMood.HAPPY)
        } else if (p.moneyTomans >= livery.priceTomans) {
            soundEngine.playFanfare()
            persist(
                p.copy(
                    moneyTomans = p.moneyTomans - livery.priceTomans,
                    ownedLiveryIds = p.ownedLiveryIds + livery.id,
                    activeLiveryId = livery.id,
                    xp = p.xp + 40
                )
            )
            showDialogue("رنگ جدید مبارکه! باکلاس‌ترین کامیون ایران شد!", NaserMood.LAUGHING)
        } else {
            showDialogue("برای این رنگ باید یه قرارداد دیگه بزنیم!", NaserMood.WORRIED)
        }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}
