package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CargoContract
import com.example.data.GameUiState
import com.example.data.LeaderboardEntry
import com.example.data.PlayerProgress
import com.example.ui.components.StarRatingRow
import com.example.ui.components.formatTomans
import com.example.ui.theme.DeepLapis
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.WarmIvory
import java.text.NumberFormat
import java.util.Locale

private val LEGEND_BENCHMARKS = listOf(
    LeaderboardEntry("npc_1", "حاج مرتضی خاورباز", "اسطوره جاده‌های ایران", 14800, 42, 18),
    LeaderboardEntry("npc_2", "داش اکبر کویرنورد", "سالار بزرگراه کویر", 11200, 31, 14),
    LeaderboardEntry("npc_3", "ممد آقا گردنه‌بر", "قهرمان گردنه زاگرس", 8600, 24, 11),
    LeaderboardEntry("npc_4", "علیرضا زاگرس‌سوار", "استاد دنده سنگین", 6400, 18, 9),
    LeaderboardEntry("npc_5", "رضا تریلی‌دار", "راننده بی‌خطای ترمینال", 4500, 13, 7),
    LeaderboardEntry("npc_6", "حمید شمال‌رو", "مسافر مه‌آلود شمال", 2950, 9, 5),
    LeaderboardEntry("npc_7", "سعید دنده‌سنگین", "راننده باسابقه", 1850, 6, 4),
    LeaderboardEntry("npc_8", "فرهاد جاده‌پیما", "جویای نام", 1050, 3, 2),
    LeaderboardEntry("npc_9", "کریم تازه‌کار", "تازه‌نفس ترمینال", 450, 1, 1)
)

private fun formatScore(score: Int): String =
    NumberFormat.getNumberInstance(Locale.US).format(score)

private fun formatDurationMmSs(seconds: Int): String {
    if (seconds <= 0) return "—"
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun formatDistanceKm(meters: Long): String {
    if (meters <= 0L) return "۰.۰ کیلومتر"
    val km = meters / 1000.0
    return String.format(Locale.US, "%.1f کیلومتر", km)
}

@Composable
fun LeaderboardScreen(
    state: GameUiState,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val p = state.progress

    val rankedEntries = remember(p.leaderboardScore, p.totalDeliveries, p.completedContractIds.size, p.level) {
        val playerEntry = LeaderboardEntry(
            id = "player",
            driverNameFa = "استاد ناصر (شما)",
            titleFa = when {
                p.leaderboardScore >= 14800 -> "پادشاه جاده‌های ایران"
                p.leaderboardScore >= 8600 -> "سالار افسانه‌ای"
                p.leaderboardScore >= 4500 -> "استاد جاده"
                p.leaderboardScore >= 1850 -> "راننده باتجربه"
                else -> "در مسیر قهرمانی"
            },
            score = p.leaderboardScore,
            deliveries = maxOf(p.totalDeliveries, p.completedContractIds.size),
            level = p.level,
            isCurrentPlayer = true
        )
        (LEGEND_BENCHMARKS + playerEntry).sortedByDescending { it.score }
    }

    val playerRankIndex = rankedEntries.indexOfFirst { it.isCurrentPlayer }.coerceAtLeast(0)
    val playerRank = playerRankIndex + 1
    val nextRival = if (playerRankIndex > 0) rankedEntries[playerRankIndex - 1] else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianAsphalt.copy(alpha = 0.88f),
                        NightPlum.copy(alpha = 0.94f),
                        ObsidianAsphalt.copy(alpha = 0.98f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightPlum.copy(alpha = 0.9f),
                    modifier = Modifier.border(1.dp, WarmIvory.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("leaderboard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = WarmIvory
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = SaffronGold,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "جدول امتیازات و رکوردها",
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Player Rank Hero Banner
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = DeepLapis.copy(alpha = 0.92f),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .border(1.5.dp, SaffronGold.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(SaffronGold, SaffronAmber))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#$playerRank",
                                style = MaterialTheme.typography.titleLarge,
                                color = ObsidianAsphalt,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "رتبه فعلی شما بین ${rankedEntries.size} راننده",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (nextRival != null) {
                                    "${formatScore((nextRival.score - p.leaderboardScore).coerceAtLeast(1))} امتیاز تا سبقت از ${nextRival.driverNameFa}"
                                } else {
                                    "تبریک! شما نفر اول جاده‌های ایران هستید!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TurquoiseGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NightPlum.copy(alpha = 0.85f),
                            modifier = Modifier.border(1.dp, SaffronGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = formatScore(p.leaderboardScore),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SaffronGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "امتیاز کل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SandMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (nextRival != null && nextRival.score > 0) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (p.leaderboardScore.toFloat() / nextRival.score.toFloat()).coerceIn(0f, 1f) },
                            color = SaffronGold,
                            trackColor = WarmIvory.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Tabs: Rankings / Personal Records
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NightPlum.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = SaffronGold
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                "جدول امتیازات",
                                maxLines = 1,
                                style = MaterialTheme.typography.titleSmall
                            )
                        },
                        modifier = Modifier.testTag("leaderboard_tab_ranking")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                "رکوردهای من",
                                maxLines = 1,
                                style = MaterialTheme.typography.titleSmall
                            )
                        },
                        modifier = Modifier.testTag("leaderboard_tab_records")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    item {
                        Text(
                            text = "رده‌بندی آفلاین در برابر رکوردهای افسانه‌ای جاده — با تحویل بار، ستاره بیشتر و رانندگی بی‌جریمه امتیاز بگیرید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SandMuted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    itemsIndexed(rankedEntries, key = { _, item -> item.id }) { idx, entry ->
                        LeaderboardRowCard(rank = idx + 1, entry = entry)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    item {
                        PersonalRecordsGrid(progress = p)
                    }
                    item {
                        Text(
                            text = "بهترین رکورد هر مسیر",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
                        )
                    }
                    items(state.contracts, key = { it.id }) { contract ->
                        RouteRecordCard(
                            contract = contract,
                            bestTimeSec = p.routeBestTimes[contract.id] ?: 0,
                            bestStars = p.routeBestStars[contract.id] ?: if (contract.id in p.completedContractIds) 1 else 0,
                            completed = contract.id in p.completedContractIds
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry
) {
    val medalColor = when (rank) {
        1 -> Color(0xFFFFD54F)
        2 -> Color(0xFFCFD8DC)
        3 -> Color(0xFFD9945E)
        else -> if (entry.isCurrentPlayer) PersianTurquoise else WarmIvory.copy(alpha = 0.2f)
    }
    val borderColor = if (entry.isCurrentPlayer) SaffronGold else medalColor.copy(alpha = 0.35f)
    val bgColor = if (entry.isCurrentPlayer) {
        DeepLapis.copy(alpha = 0.94f)
    } else {
        ElevatedCardSurface.copy(alpha = 0.9f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (entry.isCurrentPlayer) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(medalColor.copy(alpha = if (rank <= 3) 0.92f else 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                if (rank <= 3) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = "رتبه $rank",
                        tint = ObsidianAsphalt,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmIvory,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.driverNameFa,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (entry.isCurrentPlayer) SaffronGold else WarmIvory,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${entry.titleFa}  •  سطح ${entry.level}  •  ${entry.deliveries} بار",
                    style = MaterialTheme.typography.labelSmall,
                    color = SandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = formatScore(entry.score),
                style = MaterialTheme.typography.titleMedium,
                color = if (entry.isCurrentPlayer) SaffronGold else TurquoiseGlow,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun PersonalRecordsGrid(progress: PlayerProgress) {
    val rows = listOf(
        Pair(
            Triple("کل تحویل‌های موفق", "${progress.totalDeliveries} سفر", Icons.Rounded.LocalShipping),
            Triple("مسافت پیموده‌شده", formatDistanceKm(progress.totalDistanceMeters), Icons.Rounded.Route)
        ),
        Pair(
            Triple("بیشترین کرایه یک سفر", if (progress.bestDeliveryPayout > 0) formatTomans(progress.bestDeliveryPayout) else "—", Icons.Rounded.Paid),
            Triple("بهترین سلامت بار", if (progress.bestDeliveryIntegrityPct > 0) "${progress.bestDeliveryIntegrityPct}%" else "—", Icons.Rounded.Shield)
        ),
        Pair(
            Triple("سریع‌ترین تحویل", formatDurationMmSs(progress.fastestDeliverySec), Icons.Rounded.Timer),
            Triple("تحویل بدون جریمه", "${progress.cleanDeliveries} سفر", Icons.Rounded.CheckCircle)
        ),
        Pair(
            Triple("مجموع ستاره‌ها", "${progress.totalStarsEarned} ستاره", Icons.Rounded.Star),
            Triple("بهترین امتیاز یک سفر", if (progress.bestScore > 0) formatScore(progress.bestScore) else "—", Icons.Rounded.Bolt)
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { (left, right) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecordStatCard(
                    label = left.first,
                    value = left.second,
                    icon = left.third,
                    modifier = Modifier.weight(1f)
                )
                RecordStatCard(
                    label = right.first,
                    value = right.second,
                    icon = right.third,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RecordStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCardSurface.copy(alpha = 0.92f),
        modifier = modifier.border(1.dp, WarmIvory.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SaffronGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = SandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = WarmIvory,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RouteRecordCard(
    contract: CargoContract,
    bestTimeSec: Int,
    bestStars: Int,
    completed: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCardSurface.copy(alpha = 0.88f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (completed) EmeraldOk.copy(alpha = 0.45f) else WarmIvory.copy(alpha = 0.10f),
                RoundedCornerShape(16.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contract.titleFa,
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${contract.biome.titleFa}  •  ${contract.originFa} به ${contract.destinationFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StarRatingRow(stars = bestStars)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (bestTimeSec > 0) {
                        "زمان: ${formatDurationMmSs(bestTimeSec)}"
                    } else if (completed) {
                        "تکمیل‌شده"
                    } else {
                        "ثبت‌نشده"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bestTimeSec > 0 || completed) EmeraldOk else SandMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
