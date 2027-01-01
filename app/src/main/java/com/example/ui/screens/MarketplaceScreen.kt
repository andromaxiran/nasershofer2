package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.R
import com.example.data.CargoContract
import com.example.data.GameUiState
import com.example.data.RouteBiome
import com.example.ui.components.BalanceChip
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.StarRatingRow
import com.example.ui.components.formatTomans
import com.example.ui.theme.DeepLapis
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
fun MarketplaceScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onFilterBiome: (RouteBiome?) -> Unit,
    onAcceptContract: (CargoContract) -> Unit
) {
    BackHandler { onBack() }

    val filtered = if (state.selectedRouteFilter == null) {
        state.contracts
    } else {
        state.contracts.filter { it.biome == state.selectedRouteFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianAsphalt)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
    ) {
        // Header with generated terminal banner art
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2.35f)
        ) {
            LocalArtworkImage(
                resId = R.drawable.img_cargo_terminal_1798588460673,
                contentDescription = stringResource(R.string.cd_terminal_bg),
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianAsphalt.copy(alpha = 0.65f),
                                ObsidianAsphalt.copy(alpha = 0.25f),
                                ObsidianAsphalt
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = NightPlum.copy(alpha = 0.85f)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("marketplace_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = WarmIvory
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                BalanceChip(
                    moneyTomans = state.progress.moneyTomans,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "بازار باربری ایران",
                    style = MaterialTheme.typography.headlineLarge,
                    color = WarmIvory
                )
                Text(
                    text = "یک قرارداد انتخاب کن، تریلر رو ببند و بزن به جاده!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SandMuted
                )
            }
        }

        // Route biome filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.selectedRouteFilter == null,
                onClick = { onFilterBiome(null) },
                label = { Text("همه مسیرها") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SaffronAmber,
                    selectedLabelColor = ObsidianAsphalt,
                    containerColor = GarageCharcoal,
                    labelColor = WarmIvory
                ),
                modifier = Modifier.testTag("filter_all_routes")
            )
            RouteBiome.entries.forEach { biome ->
                FilterChip(
                    selected = state.selectedRouteFilter == biome,
                    onClick = { onFilterBiome(biome) },
                    label = { Text(biome.titleFa) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PersianTurquoise,
                        selectedLabelColor = ObsidianAsphalt,
                        containerColor = GarageCharcoal,
                        labelColor = WarmIvory
                    ),
                    modifier = Modifier.testTag("filter_${biome.name.lowercase()}")
                )
            }
        }

        // Scrollable cargo contracts
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { contract ->
                val done = contract.id in state.progress.completedContractIds
                ContractCard(
                    contract = contract,
                    completed = done,
                    onAccept = { onAcceptContract(contract) }
                )
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ContractCard(
    contract: CargoContract,
    completed: Boolean,
    onAccept: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (completed) EmeraldOk.copy(alpha = 0.45f) else SaffronGold.copy(alpha = 0.28f),
                RoundedCornerShape(20.dp)
            )
            .clickable { onAccept() }
            .testTag("contract_card_${contract.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepLapis),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = TurquoiseGlow,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = contract.cargoType.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "تکمیل‌شده",
                                    tint = EmeraldOk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = contract.biome.titleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = TurquoiseGlow
                        )
                    }
                }
                StarRatingRow(stars = contract.difficultyStars)
            }

            Spacer(Modifier.height(10.dp))

            // Route origin -> destination
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NightPlum.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = SaffronAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${contract.originFa} ← ${contract.destinationFa}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvory,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatBadge(icon = Icons.Rounded.Scale, label = "${contract.weightTons} تن")
                StatBadge(icon = Icons.Rounded.Schedule, label = "${contract.timeLimitSec} ثانیه")
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatTomans(contract.rewardTomans),
                    style = MaterialTheme.typography.titleMedium,
                    color = SaffronGold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onAccept,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaffronAmber,
                    contentColor = ObsidianAsphalt
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("accept_${contract.id}")
            ) {
                Text(
                    text = if (completed) "تکرار قرارداد" else "قبول قرارداد و حرکت",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StatBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = SandMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = SandMuted)
    }
}
