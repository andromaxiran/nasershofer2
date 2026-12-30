package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DrivePhase
import com.example.data.GameUiState
import com.example.data.GearMode
import com.example.engine.TruckPhysicsEngine
import com.example.ui.components.NaserComicBubble
import com.example.ui.theme.CrimsonWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.WarmIvory

@Composable
fun GameplayScreen(
    state: GameUiState,
    physics: TruckPhysicsEngine,
    onTogglePause: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleSteeringMode: () -> Unit,
    onSetGearMode: (GearMode) -> Unit,
    onPressHorn: () -> Unit,
    onCargoAction: () -> Unit
) {
    BackHandler { onTogglePause() }

    val hud = state.hud
    var leftPressed by remember { mutableStateOf(false) }
    var rightPressed by remember { mutableStateOf(false) }
    var wheelAngle by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // === TOP HUD CLUSTER ===
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudIconButton(
                        icon = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_pause_button),
                        onClick = onTogglePause,
                        tag = "hud_pause_button"
                    )
                    HudIconButton(
                        icon = Icons.Rounded.Videocam,
                        contentDescription = stringResource(R.string.cd_camera_button),
                        tint = TurquoiseGlow,
                        onClick = onCycleCamera,
                        tag = "hud_camera_button"
                    )
                    HudIconButton(
                        icon = Icons.Rounded.Highlight,
                        contentDescription = stringResource(R.string.cd_lights_button),
                        tint = if (hud.headlightsOn) SaffronGold else SandMuted,
                        onClick = onToggleHeadlights,
                        tag = "hud_lights_button"
                    )
                    HudIconButton(
                        icon = if (state.progress.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = if (state.progress.soundEnabled) WarmIvory else SandMuted,
                        onClick = onToggleSound,
                        tag = "hud_sound_button"
                    )
                }

                // Active Camera Badge + optional FPS + Time Remaining
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightPlum.copy(alpha = 0.82f),
                    modifier = Modifier.border(1.dp, SaffronGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.progress.showFpsCounter) {
                            Text(
                                text = "${state.measuredFps} FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOk,
                                modifier = Modifier.testTag("hud_fps_badge")
                            )
                        }
                        Text(
                            text = hud.cameraMode.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = TurquoiseGlow
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (hud.timeRemainingSec < 25) CrimsonWarn else SaffronGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${hud.timeRemainingSec}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hud.timeRemainingSec < 25) CrimsonWarn else WarmIvory
                            )
                        }
                    }
                }
            }

            // Route progress bar + Fuel & Cargo Integrity meters
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NightPlum.copy(alpha = 0.82f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, WarmIvory.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (hud.phase) {
                                DrivePhase.APPROACHING_PICKUP -> "حرکت به محل بارگیری (${hud.distanceRemainingMeters} متر)"
                                DrivePhase.LOADING -> "در حال بارگیری..."
                                DrivePhase.HAULING -> "مانده تا مقصد: ${hud.distanceRemainingMeters} متر"
                                DrivePhase.UNLOADING -> "در حال تخلیه بار..."
                                else -> state.activeBiome.titleFa
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmIvory
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniGauge(
                                icon = Icons.Rounded.LocalGasStation,
                                value = hud.fuelPct,
                                color = if (hud.fuelPct < 0.25f) CrimsonWarn else SaffronAmber
                            )
                            MiniGauge(
                                icon = Icons.Rounded.Shield,
                                value = hud.cargoIntegrityPct,
                                color = if (hud.cargoIntegrityPct < 0.5f) CrimsonWarn else EmeraldOk
                            )
                            MiniGauge(
                                icon = Icons.Rounded.Build,
                                value = hud.truckHealthPct,
                                color = if (hud.truckHealthPct < 0.45f) CrimsonWarn else TurquoiseGlow
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { hud.routeProgress },
                        color = if (hud.phase == DrivePhase.APPROACHING_PICKUP) TurquoiseGlow else SaffronAmber,
                        trackColor = WarmIvory.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Naser's comedic Persian voice bubble
            NaserComicBubble(dialogue = state.dialogue)

            // Police speed-trap proximity radar warning
            AnimatedVisibility(visible = hud.nearPoliceCheckpoint && state.policeFineAlertFa == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1A3A7A).copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .border(1.5.dp, SaffronGold, RoundedCornerShape(12.dp))
                        .testTag("police_radar_warning")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalPolice,
                            contentDescription = null,
                            tint = SaffronGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "پلیس راه پیش رو! سرعت مجاز: ۷۵ km/h",
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmIvory
                        )
                    }
                }
            }

            // Speeding ticket alert banner
            AnimatedVisibility(visible = state.policeFineAlertFa != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonWarn.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .border(1.5.dp, WarmIvory, RoundedCornerShape(12.dp))
                        .testTag("police_fine_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalPolice,
                            contentDescription = null,
                            tint = WarmIvory,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.policeFineAlertFa.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmIvory
                        )
                    }
                }
            }

            // Fuel station indicator
            AnimatedVisibility(visible = hud.inFuelZone && hud.fuelPct < 0.99f) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldOk.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "در حال سوخت‌گیری خودکار...",
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianAsphalt,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // === CENTER INTERACTIVE LOADING / DELIVERY ACTION OR PROGRESS ===
        if (hud.phase == DrivePhase.LOADING || hud.phase == DrivePhase.UNLOADING) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NightPlum.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(1.5.dp, SaffronGold, RoundedCornerShape(22.dp))
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(240.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = SaffronGold,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (hud.phase == DrivePhase.LOADING) "ناصر مشغول بستن بار است..." else "در حال تخلیه در انبار...",
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { hud.loadingProgress },
                        color = PersianTurquoise,
                        trackColor = WarmIvory.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        } else if (hud.inPickupZone || hud.inDeliveryZone) {
            Button(
                onClick = onCargoAction,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hud.inPickupZone) PersianTurquoise else SaffronAmber,
                    contentColor = ObsidianAsphalt
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .height(60.dp)
                    .testTag("cargo_zone_action_button")
            ) {
                Icon(Icons.Rounded.Inventory2, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (hud.inPickupZone) "شروع بارگیری" else "تحویل بار و دریافت کرایه",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        // === BOTTOM MOBILE DRIVING CONTROLS ===
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Speedometer & Gear pill row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Steering mode toggle chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NightPlum.copy(alpha = 0.78f),
                    onClick = onToggleSteeringMode,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_steering_mode")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (state.progress.steeringWheelMode) "فرمان چرخشی" else "دکمه جهت",
                            style = MaterialTheme.typography.labelSmall,
                            color = SandMuted
                        )
                    }
                }

                // Digital Speed + Gear display
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NightPlum.copy(alpha = 0.88f),
                    modifier = Modifier.border(1.dp, SaffronGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (hud.gearMode == GearMode.REVERSE) "R" else "${hud.gearNumber}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TurquoiseGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${hud.speedKmh}",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 28.sp),
                            color = WarmIvory
                        )
                        Text(
                            text = "km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = SandMuted
                        )
                    }
                }

                // Horn Button!
                Surface(
                    shape = CircleShape,
                    color = SaffronGold.copy(alpha = 0.92f),
                    onClick = onPressHorn,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("horn_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = stringResource(R.string.cd_horn_button),
                            tint = ObsidianAsphalt,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Main Pedals + Steering Controls (explicit LTR so steering stays on left thumb and pedals on right thumb!)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isCompactPortrait = maxWidth < 450.dp
                    val steerBtnSize = if (isCompactPortrait) 58.dp else 76.dp
                    val steerGap = if (isCompactPortrait) 6.dp else 10.dp
                    val wheelOuterSize = if (isCompactPortrait) 102.dp else 124.dp
                    val wheelInnerSize = if (isCompactPortrait) 74.dp else 92.dp
                    val wheelBarWidth = if (isCompactPortrait) 60.dp else 76.dp
                    val brakeWidth = if (isCompactPortrait) 54.dp else 66.dp
                    val brakeHeight = if (isCompactPortrait) 74.dp else 82.dp
                    val gasWidth = if (isCompactPortrait) 62.dp else 74.dp
                    val gasHeight = if (isCompactPortrait) 96.dp else 106.dp
                    val pedalGap = if (isCompactPortrait) 6.dp else 10.dp

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Steering Side
                        if (state.progress.steeringWheelMode) {
                            Box(
                                modifier = Modifier
                                    .size(wheelOuterSize)
                                    .clip(CircleShape)
                                    .background(NightPlum.copy(alpha = 0.85f))
                                    .border(4.dp, SaffronAmber, CircleShape)
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var totalDrag = 0f
                                            drag(down.id) { change ->
                                                change.consume()
                                                totalDrag += change.position.x - change.previousPosition.x
                                                val norm = (totalDrag / 100f).coerceIn(-1f, 1f)
                                                wheelAngle = norm * 65f
                                                physics.steerInput = -norm
                                            }
                                            wheelAngle = 0f
                                            physics.steerInput = 0f
                                        }
                                    }
                                    .testTag("steering_wheel"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(wheelInnerSize)
                                        .rotate(wheelAngle)
                                        .border(7.dp, WarmIvory.copy(alpha = 0.85f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(wheelBarWidth)
                                            .height(9.dp)
                                            .background(SaffronGold, RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(steerGap)) {
                                DriveHoldButton(
                                    label = "چپ",
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    activeColor = PersianTurquoise,
                                    onHoldChanged = { pressed ->
                                        leftPressed = pressed
                                        physics.steerInput = when {
                                            leftPressed && !rightPressed -> 1f
                                            rightPressed && !leftPressed -> -1f
                                            else -> 0f
                                        }
                                    },
                                    modifier = Modifier
                                        .size(steerBtnSize)
                                        .testTag("steer_left_button")
                                )
                                DriveHoldButton(
                                    label = "راست",
                                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    activeColor = PersianTurquoise,
                                    onHoldChanged = { pressed ->
                                        rightPressed = pressed
                                        physics.steerInput = when {
                                            leftPressed && !rightPressed -> 1f
                                            rightPressed && !leftPressed -> -1f
                                            else -> 0f
                                        }
                                    },
                                    modifier = Modifier
                                        .size(steerBtnSize)
                                        .testTag("steer_right_button")
                                )
                            }
                        }

                        // Gear D / N / R stacked mini selector
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            GearMode.entries.forEach { gm ->
                                val active = hud.gearMode == gm
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) SaffronAmber else NightPlum.copy(alpha = 0.82f),
                                    onClick = { onSetGearMode(gm) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("gear_${gm.label.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = gm.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (active) ObsidianAsphalt else WarmIvory
                                        )
                                    }
                                }
                            }
                        }

                        // Brake + Gas Pedals
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(pedalGap),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            PedalHoldButton(
                                label = "ترمز",
                                baseColor = CrimsonWarn,
                                onHoldChanged = { physics.brakePressed = it },
                                modifier = Modifier
                                    .width(brakeWidth)
                                    .height(brakeHeight)
                                    .testTag("brake_pedal")
                            )
                            PedalHoldButton(
                                label = "گاز",
                                baseColor = EmeraldOk,
                                onHoldChanged = { physics.gasPressed = it },
                                modifier = Modifier
                                    .width(gasWidth)
                                    .height(gasHeight)
                                    .testTag("gas_pedal")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = WarmIvory,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NightPlum.copy(alpha = 0.82f),
        modifier = Modifier.border(1.dp, WarmIvory.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
    ) {
        IconButton(onClick = onClick, modifier = Modifier.testTag(tag)) {
            Icon(icon, contentDescription = contentDescription, tint = tint)
        }
    }
}

@Composable
private fun MiniGauge(icon: ImageVector, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            color = color,
            trackColor = WarmIvory.copy(alpha = 0.16f),
            modifier = Modifier
                .width(42.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun DriveHoldButton(
    label: String,
    icon: ImageVector,
    activeColor: Color,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var held by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (held) activeColor else NightPlum.copy(alpha = 0.86f))
            .border(2.dp, if (held) WarmIvory else activeColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    held = true
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    held = false
                    onHoldChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (held) ObsidianAsphalt else WarmIvory,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (held) ObsidianAsphalt else SandMuted
            )
        }
    }
}

@Composable
private fun PedalHoldButton(
    label: String,
    baseColor: Color,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var held by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (held) baseColor else NightPlum.copy(alpha = 0.88f))
            .border(2.5.dp, if (held) WarmIvory else baseColor.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    held = true
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    held = false
                    onHoldChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Grip lines echoing real heavy truck pedals
            repeat(3) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (held) ObsidianAsphalt.copy(0.45f) else baseColor.copy(0.6f))
                )
                Spacer(Modifier.height(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (held) ObsidianAsphalt else WarmIvory
            )
        }
    }
}
