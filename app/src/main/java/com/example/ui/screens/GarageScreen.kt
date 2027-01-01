package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.GameUiState
import com.example.data.TruckLivery
import com.example.data.UpgradeType
import com.example.ui.components.BalanceChip
import com.example.ui.components.NaserComicBubble
import com.example.ui.components.formatTomans
import java.util.Locale
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GarageCharcoal
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.WarmIvory

@Composable
fun GarageScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onPurchaseUpgrade: (UpgradeType) -> Unit,
    onSelectLivery: (TruckLivery) -> Unit,
    onOpenBazaarShop: () -> Unit,
    onTalkToAkbar: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
    ) {
        // Transparent top area showcasing the live rotatable 3D truck turntable!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = NightPlum.copy(alpha = 0.85f)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("garage_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = WarmIvory
                        )
                    }
                }
                Text(
                    text = "گاراژ سالار",
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                BalanceChip(
                    moneyTomans = state.progress.moneyTomans,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .clickable { onOpenBazaarShop() }
                        .testTag("garage_balance_shop_button")
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NaserComicBubble(dialogue = state.dialogue)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = NightPlum.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = "برای چرخاندن کامیون، انگشتت را بکش",
                            style = MaterialTheme.typography.labelSmall,
                            color = SandMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = Color(0xFF1E4E79).copy(alpha = 0.92f),
                        onClick = onTalkToAkbar,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(1.dp, SaffronGold.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
                            .testTag("akbar_talk_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "صحبت با اکبر مکانیک",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmIvory
                            )
                        }
                    }
                }
            }
        }

        // Bottom garage control panel
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = NightPlum.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.54f)
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(listOf(SaffronGold.copy(0.45f), PersianTurquoise.copy(0.45f))),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                PrimaryTabRow(
                    selectedTabIndex = state.garageTab,
                    containerColor = Color.Transparent,
                    contentColor = SaffronAmber,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Tab(
                        selected = state.garageTab == 0,
                        onClick = { onSelectTab(0) },
                        text = { Text("ارتقای فنی", style = MaterialTheme.typography.titleMedium) },
                        icon = { Icon(Icons.Rounded.Build, contentDescription = null) },
                        modifier = Modifier.testTag("garage_tab_upgrades")
                    )
                    Tab(
                        selected = state.garageTab == 1,
                        onClick = { onSelectTab(1) },
                        text = { Text("رنگ بدنه", style = MaterialTheme.typography.titleMedium) },
                        icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                        modifier = Modifier.testTag("garage_tab_paint")
                    )
                }

                if (state.garageTab == 0) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(UpgradeType.entries) { type ->
                            val level = state.progress.levelFor(type)
                            val cost = state.progress.upgradeCost(type)
                            val isMax = level >= 5
                            val canAfford = state.progress.moneyTomans >= cost

                            val icon = when (type) {
                                UpgradeType.ENGINE -> Icons.Rounded.Speed
                                UpgradeType.BRAKES -> Icons.Rounded.Warning
                                UpgradeType.SUSPENSION -> Icons.Rounded.Tune
                                UpgradeType.FUEL_TANK -> Icons.Rounded.LocalGasStation
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ElevatedCardSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, SaffronGold.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(GarageCharcoal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = SaffronAmber)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(type.titleFa, style = MaterialTheme.typography.titleMedium, color = WarmIvory)
                                        Text(type.descFa, style = MaterialTheme.typography.labelSmall, color = SandMuted)
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            for (s in 1..5) {
                                                Box(
                                                    modifier = Modifier
                                                        .height(6.dp)
                                                        .width(22.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (s <= level) PersianTurquoise else WarmIvory.copy(alpha = 0.14f))
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onPurchaseUpgrade(type) },
                                        enabled = !isMax,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (canAfford) SaffronAmber else GarageCharcoal,
                                            contentColor = if (canAfford) ObsidianAsphalt else SandMuted,
                                            disabledContainerColor = EmeraldOk.copy(alpha = 0.2f),
                                            disabledContentColor = EmeraldOk
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("upgrade_${type.name.lowercase()}")
                                    ) {
                                        val costLabel = when {
                                            isMax -> "حداکثر"
                                            cost >= 1_000_000 -> "${String.format(Locale.US, "%.1f", cost / 1_000_000f)}M"
                                            else -> "${cost / 1000}K"
                                        }
                                        Text(
                                            text = costLabel,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(GameCatalog.liveries, key = { it.id }) { livery ->
                            val owned = livery.id in state.progress.ownedLiveryIds
                            val active = livery.id == state.progress.activeLiveryId
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ElevatedCardSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) TurquoiseGlow else SaffronGold.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectLivery(livery) }
                                    .testTag("livery_${livery.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val baseCol = Color(livery.primaryColorHex)
                                    val metallicBrush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.55f),
                                            baseCol,
                                            baseCol.copy(
                                                red = (baseCol.red * 0.62f).coerceIn(0f, 1f),
                                                green = (baseCol.green * 0.62f).coerceIn(0f, 1f),
                                                blue = (baseCol.blue * 0.62f).coerceIn(0f, 1f)
                                            ),
                                            Color(livery.stripeColorHex).copy(alpha = 0.72f)
                                        )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(metallicBrush)
                                            .border(3.dp, Color(livery.stripeColorHex), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "فعال",
                                                tint = WarmIvory
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(livery.nameFa, style = MaterialTheme.typography.titleMedium, color = WarmIvory)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = when {
                                            active -> "نصب شده"
                                            owned -> "انتخاب"
                                            else -> formatTomans(livery.priceTomans)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) TurquoiseGlow else if (owned) EmeraldOk else SaffronGold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
