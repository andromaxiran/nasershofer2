package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeliverySummary
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.formatTomans
import com.example.ui.theme.CopperRust
import com.example.ui.theme.CrimsonWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.WarmIvory

@Composable
fun PauseOverlay(
    musicEnabled: Boolean,
    currentTrackNameFa: String,
    onToggleMusic: () -> Unit,
    onNextRandomTrack: () -> Unit,
    onOpenSettings: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onExitToMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianAsphalt.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = NightPlum,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .border(1.5.dp, SaffronGold.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("استراحت کوتاه!", style = MaterialTheme.typography.headlineLarge, color = WarmIvory)
                Text("یه استکان چایی بزن و برگرد به جاده.", style = MaterialTheme.typography.bodyMedium, color = SandMuted)
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronAmber, contentColor = ObsidianAsphalt),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pause_resume_button")
                ) { Text("ادامه رانندگی", style = MaterialTheme.typography.titleMedium) }
                OutlinedButton(
                    onClick = onToggleMusic,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_music_button")
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = null,
                        tint = if (musicEnabled) SaffronGold else SandMuted
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (musicEnabled) "موسیقی متن: روشن" else "موسیقی متن: خاموش",
                        color = WarmIvory,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                OutlinedButton(
                    onClick = onNextRandomTrack,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_next_track_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = PersianTurquoise
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "آهنگ رندوم بعدی (${currentTrackNameFa.ifBlank { "تصادفی" }})",
                        color = WarmIvory,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = SaffronGold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "تنظیمات حرفه‌ای بازی",
                        color = WarmIvory,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PersianTurquoise, contentColor = ObsidianAsphalt),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pause_retry_button")
                ) { Text("شروع مجدد مسیر", style = MaterialTheme.typography.titleMedium) }
                OutlinedButton(
                    onClick = onExitToMenu,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pause_menu_button")
                ) { Text("بازگشت به منوی اصلی", color = WarmIvory, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
fun DeliveryCompleteOverlay(
    summary: DeliverySummary,
    onOpenMarketplace: () -> Unit,
    onOpenGarage: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianAsphalt.copy(alpha = 0.80f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = NightPlum,
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .border(2.dp, SaffronGold, RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LocalArtworkImage(
                    resId = R.drawable.img_naser_portrait_1798588459546,
                    contentDescription = stringResource(R.string.cd_naser_portrait),
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(3.dp, SaffronGold, CircleShape)
                )
                Spacer(Modifier.height(10.dp))
                Text("بار با موفقیت تحویل شد!", style = MaterialTheme.typography.headlineLarge, color = EmeraldOk)
                Text(summary.contractTitleFa, style = MaterialTheme.typography.bodyMedium, color = SandMuted)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (i <= summary.stars) SaffronGold else WarmIvory.copy(alpha = 0.2f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = summary.verdictFa,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvory
                )
                Spacer(Modifier.height(14.dp))
                RewardRow("کرایه پایه", formatTomans(summary.baseReward))
                RewardRow("پاداش سلامت بار (${summary.cargoIntegrityPct}%)", "+ ${formatTomans(summary.integrityBonus)}")
                RewardRow("پاداش سرعت تحویل", "+ ${formatTomans(summary.speedBonus)}")
                if (summary.fineDeducted > 0) {
                    RewardRow("جریمه پلیس راه (کسر شده)", "- ${formatTomans(summary.fineDeducted)}")
                }
                RewardRow("تجربه (XP)", "+ ${summary.xpGained}")
                HorizontalDivider(color = WarmIvory.copy(alpha = 0.16f), modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "جمع کل درآمد",
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        formatTomans(summary.totalEarned),
                        style = MaterialTheme.typography.titleLarge,
                        color = SaffronGold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenMarketplace,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronAmber, contentColor = ObsidianAsphalt),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("reward_marketplace_button")
                    ) { Text("بار بعدی", style = MaterialTheme.typography.titleMedium) }
                    Button(
                        onClick = onOpenGarage,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CopperRust, contentColor = WarmIvory),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("reward_garage_button")
                    ) { Text("گاراژ", style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}

@Composable
fun DeliveryFailedOverlay(
    reasonFa: String,
    onRetry: () -> Unit,
    onExitToMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianAsphalt.copy(alpha = 0.80f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = NightPlum,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .border(2.dp, CrimsonWarn, RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("قرارداد ناموفق!", style = MaterialTheme.typography.headlineLarge, color = CrimsonWarn)
                Text(reasonFa, style = MaterialTheme.typography.bodyLarge, color = WarmIvory)
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronAmber, contentColor = ObsidianAsphalt),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("fail_retry_button")
                ) { Text("تلاش دوباره", style = MaterialTheme.typography.titleMedium) }
                OutlinedButton(
                    onClick = onExitToMenu,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("fail_menu_button")
                ) { Text("منوی اصلی", color = WarmIvory, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
private fun RewardRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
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
