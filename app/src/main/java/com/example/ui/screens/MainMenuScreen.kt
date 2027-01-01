package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameUiState
import com.example.ui.components.BalanceChip
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.NaserComicBubble
import com.example.ui.theme.CopperRust
import com.example.ui.theme.DeepLapis
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.WarmIvory

@Composable
fun MainMenuScreen(
    state: GameUiState,
    onQuickDrive: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenBazaarShop: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianAsphalt.copy(alpha = 0.55f),
                        Color.Transparent,
                        ObsidianAsphalt.copy(alpha = 0.72f),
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD bar: Wallet + Sound Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BalanceChip(
                    moneyTomans = state.progress.moneyTomans,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = NightPlum.copy(alpha = 0.85f),
                        modifier = Modifier.border(1.dp, PersianTurquoise.copy(alpha = 0.45f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onToggleMusic,
                            modifier = Modifier.testTag("menu_music_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.progress.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                contentDescription = stringResource(R.string.cd_music_toggle),
                                tint = if (state.progress.musicEnabled) TurquoiseGlow else SandMuted
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = NightPlum.copy(alpha = 0.85f),
                        modifier = Modifier.border(1.dp, SaffronGold.copy(alpha = 0.45f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("menu_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.progress.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = stringResource(R.string.cd_sound_toggle),
                                tint = if (state.progress.soundEnabled) SaffronGold else SandMuted
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = NightPlum.copy(alpha = 0.85f),
                        modifier = Modifier.border(1.dp, TurquoiseGlow.copy(alpha = 0.45f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("menu_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings_button),
                                tint = TurquoiseGlow
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bold Persian Game Title Emblem floating over live 3D highway!
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = DeepLapis.copy(alpha = 0.85f),
                    modifier = Modifier.border(1.dp, TurquoiseGlow.copy(alpha = 0.55f), RoundedCornerShape(50.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = TurquoiseGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "شبیه‌ساز ۳ بعدی حمل بار ایران",
                            style = MaterialTheme.typography.labelMedium,
                            color = TurquoiseGlow
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.game_title_fa),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                    color = WarmIvory
                )
            }

            Spacer(Modifier.weight(1f))

            // Live comedic bubble from Naser
            NaserComicBubble(
                dialogue = state.dialogue,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .padding(bottom = 12.dp)
            )

            // Driver Profile & Progress Card (tappable to open Leaderboard & Personal Records)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NightPlum.copy(alpha = 0.88f),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, SaffronGold.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenLeaderboard)
                    .testTag("menu_leaderboard_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    LocalArtworkImage(
                        resId = R.drawable.img_naser_portrait_1798588459546,
                        contentDescription = stringResource(R.string.cd_naser_portrait),
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, SaffronAmber, CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "استاد ناصر • سطح ${state.progress.level}",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${state.progress.completedContractIds.size}/${state.contracts.size} بار",
                                style = MaterialTheme.typography.labelMedium,
                                color = TurquoiseGlow,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { state.progress.xpInLevel },
                            color = SaffronAmber,
                            trackColor = WarmIvory.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SaffronGold.copy(alpha = 0.18f),
                        modifier = Modifier.border(1.dp, SaffronGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = stringResource(R.string.cd_leaderboard_button),
                                tint = SaffronGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "رکوردها",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronGold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Primary Action CTA: Drive!
            Button(
                onClick = onQuickDrive,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaffronAmber,
                    contentColor = ObsidianAsphalt
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(60.dp)
                    .testTag("play_drive_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_button),
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "بزن بریم جاده!",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            Spacer(Modifier.height(12.dp))

            // Secondary row: Cargo Marketplace + Truck Garage
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onOpenMarketplace,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PersianTurquoise,
                        contentColor = ObsidianAsphalt
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("open_marketplace_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "بازار بار",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Button(
                    onClick = onOpenGarage,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CopperRust,
                        contentColor = WarmIvory
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("open_garage_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "گاراژ و ارتقا",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Story Mode & Cafe Bazaar Store row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenStory,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepLapis,
                        contentColor = WarmIvory
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(52.dp)
                        .border(1.5.dp, SaffronGold.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .testTag("open_story_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = SaffronGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "حالت داستانی",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Button(
                    onClick = onOpenBazaarShop,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = com.example.ui.theme.EmeraldOk,
                        contentColor = ObsidianAsphalt
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("menu_bazaar_shop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = stringResource(R.string.cd_bazaar_shop),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "فروشگاه بازار",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}
