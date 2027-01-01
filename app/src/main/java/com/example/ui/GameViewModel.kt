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
import com.example.data.StorySlide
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
        context = application,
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
    private var policeAlertClearAtMs = 0L
    private var lastCrashSpeechAtMs = 0L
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
        soundEngine.sfxVolume = progress.sfxVolume
        soundEngine.voiceVolume = progress.voiceVolume
        soundEngine.musicVolume = progress.musicVolume
        soundEngine.vibrationEnabled = progress.vibrationEnabled
        soundEngine.refreshVolumes()
        soundEngine.syncMusicPlayback()
        renderer.playerProgress = progress
        renderer.currentLiveryId = progress.activeLiveryId
        _uiState.update {
            it.copy(
                progress = progress,
                currentTrackNameFa = soundEngine.currentTrackTitleFa
            )
        }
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

        soundEngine.engineActive = inGameplay &&
            physics.phase != DrivePhase.COMPLETED &&
            physics.phase != DrivePhase.FAILED
        soundEngine.rpmRatio = physics.rpmRatio
        soundEngine.throttle = if (physics.gasPressed) 1f else 0f
        soundEngine.screechLevel = if (physics.brakePressed && kotlin.math.abs(physics.speedMps) > 8f) 0.7f else 0f

        if (physics.lastBumpEvent) {
            soundEngine.playImpact()
            val nowCrashMs = System.currentTimeMillis()
            val shouldSpeakCrash = !soundEngine.isVoicePlaying &&
                (nowCrashMs - lastCrashSpeechAtMs) > 14_000L &&
                kotlin.random.Random.nextFloat() < 0.25f
            if (shouldSpeakCrash) {
                lastCrashSpeechAtMs = nowCrashMs
                soundEngine.playNaserBreakdown(queueIfBusy = false)
                showDialogue(GameCatalog.bumpLines.random(), NaserMood.WORRIED)
            }
        }
        if (physics.lastPotholeEvent) {
            soundEngine.playImpact()
            soundEngine.playNaserPothole()
            showDialogue(GameCatalog.potholeLines.random(), NaserMood.ANGRY)
        }
        if (physics.lastPoliceFineEvent) {
            soundEngine.playImpact()
            soundEngine.playNaserBreakdown(queueIfBusy = true)
            policeAlertClearAtMs = System.currentTimeMillis() + 4500L
            val fineText = "جریمه سرعت غیرمجاز پلیس راه: ۴۵۰,۰۰۰ تومان!"
            _uiState.update { it.copy(policeFineAlertFa = fineText) }
            showDialogue(GameCatalog.policeFineLines.random(), NaserMood.ANGRY)
            val afterFine = state.progress.copy(
                moneyTomans = (state.progress.moneyTomans - 450000).coerceAtLeast(0)
            )
            persist(afterFine)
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

        // Phase transition cues — wait cleanly for Rahman to finish before Naser's start voice plays!
        if (inGameplay && physics.phase != lastPhaseObserved) {
            lastPhaseObserved = physics.phase
            if (physics.phase == DrivePhase.HAULING) {
                soundEngine.playCargoClang()
                soundEngine.playNaserStart(
                    queueIfBusy = true,
                    onStarted = {
                        showDialogue(GameCatalog.startDriveLines.random(), NaserMood.PROUD)
                    }
                )
            }
        }

        val hud = physics.snapshotHud()
        val latestProgress = _uiState.value.progress
        var newSummary = state.deliverySummary
        var newFailReason = state.failReasonFa

        if (inGameplay && physics.phase == DrivePhase.COMPLETED && !completedHandled) {
            completedHandled = true
            val contract = state.selectedContract
            if (contract != null) {
                val integrityPct = (physics.cargoIntegrity * 100).toInt().coerceIn(0, 100)
                val base = contract.rewardTomans
                val integrityBonus = (base * 0.20f * physics.cargoIntegrity).toInt()
                val timeLeftRatio = ((contract.timeLimitSec - physics.elapsedSec) / contract.timeLimitSec.toFloat()).coerceIn(0f, 1f)
                val speedBonus = (base * 0.15f * timeLeftRatio).toInt()
                val total = base + integrityBonus + speedBonus
                val stars = when {
                    integrityPct >= 88 && timeLeftRatio >= 0.20f -> 3
                    integrityPct >= 62 -> 2
                    else -> 1
                }
                val xpGain = 110 + stars * 50
                val verdict = GameCatalog.deliveryWinLines.random()
                newSummary = DeliverySummary(
                    contractTitleFa = contract.titleFa,
                    baseReward = base,
                    integrityBonus = integrityBonus,
                    speedBonus = speedBonus,
                    fineDeducted = physics.totalFinesTomans,
                    totalEarned = total,
                    xpGained = xpGain,
                    stars = stars,
                    cargoIntegrityPct = integrityPct,
                    verdictFa = verdict
                )
                soundEngine.playFanfare()
                showDialogue(verdict, NaserMood.LAUGHING, speak = true)
                val updated = latestProgress.copy(
                    moneyTomans = latestProgress.moneyTomans + total,
                    xp = latestProgress.xp + xpGain,
                    completedContractIds = latestProgress.completedContractIds + contract.id
                )
                persist(updated)
            }
        } else if (inGameplay && physics.phase == DrivePhase.FAILED && !failedHandled) {
            failedHandled = true
            newFailReason = when {
                physics.truckHealthPct <= 0.04f ->
                    "کامیون در تصادف آسیب جدی دید و از کار افتاد! با احتیاط بیشتر برون."
                physics.fuelPct <= 0.001f ->
                    "سوخت کامیون تمام شد! یادت باشه کنار پمپ‌بنزین توقف کنی."
                else ->
                    "مهلت تحویل بار تمام شد! دفعه بعد یکم گاز بیشتری بده!"
            }
            soundEngine.playImpact()
            showDialogue("ای داد بیداد! این بار دیگه جور درنیومد…", NaserMood.ANGRY, speak = true)
        }

        val nowMs = System.currentTimeMillis()
        val currentDialogue = if (state.dialogue != null && nowMs > dialogueClearAtMs) null else state.dialogue
        val currentPoliceAlert = if (_uiState.value.policeFineAlertFa != null && nowMs > policeAlertClearAtMs) {
            null
        } else {
            _uiState.value.policeFineAlertFa
        }

        _uiState.update {
            it.copy(
                hud = hud,
                dialogue = currentDialogue,
                policeFineAlertFa = currentPoliceAlert,
                deliverySummary = newSummary,
                failReasonFa = newFailReason,
                measuredFps = renderer.measuredFps,
                currentTrackNameFa = soundEngine.currentTrackTitleFa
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

    fun playStorySlideAudio(slide: StorySlide) {
        soundEngine.playUiClick()
        if (slide.isRahman) {
            soundEngine.playRahman()
        } else {
            soundEngine.playNaserStart()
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
        } else if (screen == GameScreen.STORY) {
            soundEngine.engineActive = false
            playStorySlideAudio(GameCatalog.storySlides.first())
        }
        _uiState.update {
            it.copy(
                screen = screen,
                isPaused = false,
                policeFineAlertFa = null,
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
                policeFineAlertFa = null,
                deliverySummary = null,
                failReasonFa = null,
                hud = physics.snapshotHud()
            )
        }
        soundEngine.onContractStarted(_uiState.value.progress.autoShuffleMusic)
        _uiState.update { it.copy(currentTrackNameFa = soundEngine.currentTrackTitleFa) }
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

    fun openSettings(fromScreen: GameScreen) {
        soundEngine.playUiClick()
        renderer.currentScreen = GameScreen.SETTINGS
        _uiState.update {
            it.copy(
                screen = GameScreen.SETTINGS,
                settingsReturnScreen = fromScreen,
                currentTrackNameFa = soundEngine.currentTrackTitleFa
            )
        }
    }

    fun closeSettings() {
        soundEngine.playUiClick()
        val returnScreen = _uiState.value.settingsReturnScreen
        renderer.currentScreen = returnScreen
        physics.isPaused = (returnScreen == GameScreen.GAMEPLAY)
        _uiState.update {
            it.copy(
                screen = returnScreen,
                isPaused = (returnScreen == GameScreen.GAMEPLAY)
            )
        }
    }

    fun updateSettings(transform: (PlayerProgress) -> PlayerProgress) {
        val current = _uiState.value.progress
        val updated = transform(current)
        if (!updated.soundEnabled) soundEngine.stopVoice()
        persist(updated)
    }

    fun nextRandomMusicTrack() {
        soundEngine.playUiClick(high = true)
        soundEngine.nextRandomTrack()
        _uiState.update { it.copy(currentTrackNameFa = soundEngine.currentTrackTitleFa) }
    }

    fun resetSettingsToDefaults() {
        soundEngine.playUiClick(high = true)
        val p = _uiState.value.progress
        val defaults = PlayerProgress()
        persist(
            p.copy(
                soundEnabled = defaults.soundEnabled,
                musicEnabled = defaults.musicEnabled,
                steeringWheelMode = defaults.steeringWheelMode,
                graphicsQuality = defaults.graphicsQuality,
                reflectionsEnabled = defaults.reflectionsEnabled,
                targetFps = defaults.targetFps,
                cameraFovDeg = defaults.cameraFovDeg,
                sfxVolume = defaults.sfxVolume,
                voiceVolume = defaults.voiceVolume,
                musicVolume = defaults.musicVolume,
                autoShuffleMusic = defaults.autoShuffleMusic,
                steerSensitivity = defaults.steerSensitivity,
                vibrationEnabled = defaults.vibrationEnabled,
                autoHeadlights = defaults.autoHeadlights,
                showFpsCounter = defaults.showFpsCounter
            )
        )
    }

    fun resetAllProgress() {
        soundEngine.playImpact()
        val fresh = PlayerProgress()
        applyProgress(fresh)
        viewModelScope.launch {
            repo.resetAll(fresh)
        }
    }

    fun toggleHeadlights() {
        soundEngine.playUiClick()
        physics.setManualHeadlights(!physics.headlightsOn)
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
        if (physics.phase == DrivePhase.APPROACHING_PICKUP && physics.isInPickupZone()) {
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
        } else if (physics.phase == DrivePhase.HAULING && physics.isInDeliveryZone()) {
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
