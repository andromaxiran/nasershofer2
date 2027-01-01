package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameUiState
import com.example.data.GraphicsQuality
import com.example.data.PlayerProgress
import com.example.ui.components.formatTomans
import com.example.ui.theme.CopperRust
import com.example.ui.theme.CrimsonWarn
import com.example.ui.theme.DeepLapis
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.WarmIvory
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((PlayerProgress) -> PlayerProgress) -> Unit,
    onNextRandomTrack: () -> Unit,
    onResetSettings: () -> Unit,
    onResetAllProgress: () -> Unit
) {
    BackHandler { onBack() }

    val progress = state.progress
    var selectedTab by remember { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        Triple("گرافیک", Icons.Rounded.AutoAwesome, "settings_tab_graphics"),
        Triple("صدا و موزیک", Icons.Rounded.MusicNote, "settings_tab_audio"),
        Triple("کنترل و گیم‌پلی", Icons.Rounded.Gamepad, "settings_tab_controls"),
        Triple("پروفایل", Icons.Rounded.Person, "settings_tab_profile")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianAsphalt.copy(alpha = 0.86f),
                        NightPlum.copy(alpha = 0.90f),
                        ObsidianAsphalt.copy(alpha = 0.96f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = NightPlum.copy(alpha = 0.9f),
                        modifier = Modifier.border(1.dp, SaffronGold.copy(alpha = 0.45f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = WarmIvory
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "تنظیمات حرفه‌ای",
                            style = MaterialTheme.typography.headlineMedium,
                            color = WarmIvory
                        )
                        Text(
                            text = "کیفیت سه‌بعدی، صدا، موزیک رندوم و کنترل",
                            style = MaterialTheme.typography.labelMedium,
                            color = SandMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepLapis.copy(alpha = 0.85f),
                    modifier = Modifier.border(1.dp, TurquoiseGlow.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = TurquoiseGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${state.measuredFps} FPS",
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmIvory
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Category Pill Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, (title, icon, tag) ->
                    val active = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) SaffronAmber else NightPlum.copy(alpha = 0.85f),
                        onClick = { selectedTab = idx },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(
                                1.dp,
                                if (active) SaffronGold else WarmIvory.copy(alpha = 0.16f),
                                RoundedCornerShape(16.dp)
                            )
                            .testTag(tag)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) ObsidianAsphalt else TurquoiseGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) ObsidianAsphalt else WarmIvory,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Settings Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> GraphicsTab(
                        progress = progress,
                        onUpdateSettings = onUpdateSettings
                    )
                    1 -> AudioAndMusicTab(
                        progress = progress,
                        currentTrackNameFa = state.currentTrackNameFa,
                        onUpdateSettings = onUpdateSettings,
                        onNextRandomTrack = onNextRandomTrack
                    )
                    2 -> ControlsAndGameplayTab(
                        progress = progress,
                        onUpdateSettings = onUpdateSettings
                    )
                    3 -> ProfileAndResetTab(
                        state = state,
                        onResetSettings = onResetSettings,
                        onRequestResetAll = { showResetDialog = true }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                containerColor = NightPlum,
                titleContentColor = WarmIvory,
                textContentColor = SandMuted,
                modifier = Modifier.testTag("confirm_reset_dialog"),
                title = { Text("پاک کردن پیشرفت بازی؟") },
                text = {
                    Text("با تایید این گزینه، پول، سطح تجربه، رنگ‌های خریداری‌شده و ارتقاهای کامیون به حالت اولیه بازمی‌گردند.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showResetDialog = false
                            onResetAllProgress()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonWarn, contentColor = WarmIvory),
                        modifier = Modifier.testTag("confirm_reset_yes")
                    ) {
                        Text("بله، پاک کن")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showResetDialog = false },
                        modifier = Modifier.testTag("confirm_reset_no")
                    ) {
                        Text("انصراف", color = TurquoiseGlow)
                    }
                }
            )
        }
    }
}

@Composable
private fun GraphicsTab(
    progress: PlayerProgress,
    onUpdateSettings: ((PlayerProgress) -> PlayerProgress) -> Unit
) {
    SettingsSectionCard(title = "کیفیت موتور سه‌بعدی", icon = Icons.Rounded.AutoAwesome) {
        Text(
            text = "تنظیم سایه زیر کامیون، جزئیات آسفالت، ابرهای چندلایه و وضوح رنگ متالیک",
            style = MaterialTheme.typography.bodySmall,
            color = SandMuted
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GraphicsQuality.entries.forEach { q ->
                val selected = progress.graphicsQuality == q
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) PersianTurquoise else ObsidianAsphalt.copy(alpha = 0.65f),
                    onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(
                            1.dp,
                            if (selected) TurquoiseGlow else WarmIvory.copy(alpha = 0.14f),
                            RoundedCornerShape(14.dp)
                        )
                        .testTag("setting_quality_${q.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
                        Text(
                            text = q.titleFa,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ObsidianAsphalt else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    SettingsSectionCard(title = "جلوه‌های بصری و فریم‌ریت", icon = Icons.Rounded.Videocam) {
        SettingsSwitchRow(
            title = "بازتاب آسمان و بدنه شفاف",
            subtitle = "افزودن برق متالیک و انعکاس شیشه کابین",
            icon = Icons.Rounded.AutoAwesome,
            checked = progress.reflectionsEnabled,
            tag = "setting_reflections",
            onCheckedChange = { v -> onUpdateSettings { it.copy(reflectionsEnabled = v) } }
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "نرخ فریم هدف (Target FPS)",
            style = MaterialTheme.typography.titleSmall,
            color = WarmIvory
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(30 to "۳۰ فریم (بهینه باتری)", 60 to "۶۰ فریم (فوق روان)").forEach { (fps, label) ->
                val selected = progress.targetFps == fps
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) SaffronAmber else ObsidianAsphalt.copy(alpha = 0.65f),
                    onClick = { onUpdateSettings { it.copy(targetFps = fps) } },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("setting_fps_$fps")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ObsidianAsphalt else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingsSliderRow(
            title = "زاویه دید دوربین (FOV)",
            valueLabel = "${progress.cameraFovDeg}°",
            value = progress.cameraFovDeg.toFloat(),
            valueRange = 46f..70f,
            tag = "setting_fov_slider",
            onValueChange = { v -> onUpdateSettings { it.copy(cameraFovDeg = v.roundToInt()) } }
        )

        Spacer(Modifier.height(6.dp))

        SettingsSwitchRow(
            title = "نمایش شمارنده FPS در بازی",
            subtitle = "نمایش نرخ فریم لحظه‌ای در گوشه بالای صفحه",
            icon = Icons.Rounded.Speed,
            checked = progress.showFpsCounter,
            tag = "setting_show_fps",
            onCheckedChange = { v -> onUpdateSettings { it.copy(showFpsCounter = v) } }
        )
    }
}

@Composable
private fun AudioAndMusicTab(
    progress: PlayerProgress,
    currentTrackNameFa: String,
    onUpdateSettings: ((PlayerProgress) -> PlayerProgress) -> Unit,
    onNextRandomTrack: () -> Unit
) {
    SettingsSectionCard(title = "پخش‌کننده رندوم موسیقی متن", icon = Icons.Rounded.MusicNote) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianAsphalt.copy(alpha = 0.72f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, TurquoiseGlow.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "آهنگ فعال:",
                        style = MaterialTheme.typography.labelSmall,
                        color = SandMuted
                    )
                    Text(
                        text = currentTrackNameFa.ifBlank { "ترک ۱: جاده طلایی" },
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronGold
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onNextRandomTrack,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PersianTurquoise,
                        contentColor = ObsidianAsphalt
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("setting_next_random_track")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.cd_next_track),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("آهنگ رندوم بعدی", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        SettingsSwitchRow(
            title = "موسیقی متن بازی",
            subtitle = "پخش آهنگ‌های جاده‌ای حین رانندگی و منو",
            icon = Icons.Rounded.MusicNote,
            checked = progress.musicEnabled,
            tag = "setting_music_enabled",
            onCheckedChange = { v -> onUpdateSettings { it.copy(musicEnabled = v) } }
        )

        Spacer(Modifier.height(6.dp))

        SettingsSwitchRow(
            title = "تعویض رندوم در هر بار جدید",
            subtitle = "با قبول هر قرارداد، یک آهنگ تصادفی تازه پخش می‌شود",
            icon = Icons.Rounded.Shuffle,
            checked = progress.autoShuffleMusic,
            tag = "setting_auto_shuffle",
            onCheckedChange = { v -> onUpdateSettings { it.copy(autoShuffleMusic = v) } }
        )
    }

    SettingsSectionCard(title = "تنظیم دقیق کانال‌های صدا", icon = Icons.Rounded.GraphicEq) {
        SettingsSwitchRow(
            title = "صدای کلی بازی (Master)",
            subtitle = "قطع یا وصل تمام صداها و دیالوگ‌ها",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            checked = progress.soundEnabled,
            tag = "setting_master_sound",
            onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
        )

        Spacer(Modifier.height(10.dp))

        SettingsSliderRow(
            title = "صدای موتور خاور، بوق و ترمز",
            valueLabel = "${(progress.sfxVolume * 100).roundToInt()}%",
            value = progress.sfxVolume,
            valueRange = 0f..1f,
            tag = "setting_sfx_slider",
            onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
        )

        SettingsSliderRow(
            title = "دیالوگ ناصر، اکبر و رحمان",
            valueLabel = "${(progress.voiceVolume * 100).roundToInt()}%",
            value = progress.voiceVolume,
            valueRange = 0f..1f,
            tag = "setting_voice_slider",
            onValueChange = { v -> onUpdateSettings { it.copy(voiceVolume = v) } }
        )

        SettingsSliderRow(
            title = "بلندی موسیقی متن",
            valueLabel = "${(progress.musicVolume * 100).roundToInt()}%",
            value = progress.musicVolume,
            valueRange = 0f..1f,
            tag = "setting_music_slider",
            onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } }
        )
    }
}

@Composable
private fun ControlsAndGameplayTab(
    progress: PlayerProgress,
    onUpdateSettings: ((PlayerProgress) -> PlayerProgress) -> Unit
) {
    SettingsSectionCard(title = "روش هدایت کامیون", icon = Icons.Rounded.Gamepad) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(false to "دکمه‌های چپ و راست", true to "فرمان چرخشی لمسی").forEach { (wheel, label) ->
                val selected = progress.steeringWheelMode == wheel
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) SaffronAmber else ObsidianAsphalt.copy(alpha = 0.65f),
                    onClick = { onUpdateSettings { it.copy(steeringWheelMode = wheel) } },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(if (wheel) "setting_steer_wheel" else "setting_steer_buttons")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ObsidianAsphalt else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingsSliderRow(
            title = "حساسیت فرمان",
            valueLabel = String.format("%.1fx", progress.steerSensitivity),
            value = progress.steerSensitivity,
            valueRange = 0.6f..1.6f,
            tag = "setting_steer_sensitivity",
            onValueChange = { v -> onUpdateSettings { it.copy(steerSensitivity = v) } }
        )
    }

    SettingsSectionCard(title = "امکانات رانندگی جاده‌ای", icon = Icons.Rounded.Tune) {
        SettingsSwitchRow(
            title = "چراغ خودکار در تونل",
            subtitle = "روشن کردن خودکار چراغ‌های جلو هنگام ورود به تونل کوهستانی",
            icon = Icons.Rounded.Highlight,
            checked = progress.autoHeadlights,
            tag = "setting_auto_headlights",
            onCheckedChange = { v -> onUpdateSettings { it.copy(autoHeadlights = v) } }
        )

        Spacer(Modifier.height(6.dp))

        SettingsSwitchRow(
            title = "لرزش در تصادف و بوق",
            subtitle = "بازخورد ویبره گوشی هنگام برخورد با چاله و تصادف",
            icon = Icons.Rounded.Vibration,
            checked = progress.vibrationEnabled,
            tag = "setting_vibration",
            onCheckedChange = { v -> onUpdateSettings { it.copy(vibrationEnabled = v) } }
        )
    }
}

@Composable
private fun ProfileAndResetTab(
    state: GameUiState,
    onResetSettings: () -> Unit,
    onRequestResetAll: () -> Unit
) {
    val p = state.progress
    SettingsSectionCard(title = "آمار راننده و ناوگان", icon = Icons.Rounded.Person) {
        ProfileStatRow("نام راننده", "استاد ناصر شوفر")
        ProfileStatRow("سطح و تجربه", "سطح ${p.level} (${p.xp} XP)")
        ProfileStatRow("موجودی حساب", formatTomans(p.moneyTomans))
        ProfileStatRow("قراردادهای تکمیل‌شده", "${p.completedContractIds.size} از ${state.contracts.size}")
        ProfileStatRow("سطح موتور / ترمز / تعلیق / باک", "${p.engineLevel} / ${p.brakesLevel} / ${p.suspensionLevel} / ${p.fuelLevel}")
    }

    SettingsSectionCard(title = "مدیریت و بازنشانی", icon = Icons.Rounded.Settings) {
        OutlinedButton(
            onClick = onResetSettings,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("setting_reset_defaults")
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = SaffronGold)
            Spacer(Modifier.width(8.dp))
            Text("بازگردانی تنظیمات به حالت پیش‌فرض", color = WarmIvory, style = MaterialTheme.typography.titleSmall)
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onRequestResetAll,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CopperRust, contentColor = WarmIvory),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("setting_reset_all_button")
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("پاک کردن کل پیشرفت و شروع دوباره", style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NightPlum.copy(alpha = 0.88f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SaffronGold.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = WarmIvory, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TurquoiseGlow, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = WarmIvory)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SandMuted)
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianAsphalt,
                checkedTrackColor = EmeraldOk,
                uncheckedThumbColor = SandMuted,
                uncheckedTrackColor = ObsidianAsphalt
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    tag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = WarmIvory)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = SaffronGold, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = SaffronAmber,
                activeTrackColor = PersianTurquoise,
                inactiveTrackColor = WarmIvory.copy(alpha = 0.2f)
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun ProfileStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = SandMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.labelLarge,
            color = WarmIvory,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
