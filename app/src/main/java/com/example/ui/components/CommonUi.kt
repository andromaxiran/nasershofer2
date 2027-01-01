package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.NaserDialogue
import com.example.data.NaserMood
import com.example.ui.theme.CrimsonWarn
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NightPlum
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmIvory
import java.text.NumberFormat
import java.util.Locale

fun formatTomans(value: Int): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    return "${nf.format(value)}\u00A0تومان"
}

@Composable
fun LocalArtworkImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun BalanceChip(
    moneyTomans: Int,
    modifier: Modifier = Modifier
) {
    val formatted = formatTomans(moneyTomans)
    val baseStyle = MaterialTheme.typography.labelLarge
    val baseSp = if (baseStyle.fontSize.isSp) baseStyle.fontSize.value else 14f
    val initialSp = when {
        formatted.length >= 19 -> (baseSp * 0.72f).coerceAtLeast(10f)
        formatted.length >= 16 -> (baseSp * 0.80f).coerceAtLeast(10.5f)
        formatted.length >= 13 -> (baseSp * 0.88f).coerceAtLeast(11.5f)
        else -> baseSp
    }
    var fontSizeSp by remember(formatted, baseSp) { mutableFloatStateOf(initialSp) }
    val compact = formatted.length >= 13

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = NightPlum.copy(alpha = 0.88f),
        modifier = modifier.border(1.dp, SaffronGold.copy(alpha = 0.55f), RoundedCornerShape(50.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = 7.dp
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = SaffronGold,
                modifier = Modifier.size(if (compact) 16.dp else 18.dp)
            )
            Spacer(Modifier.width(if (compact) 5.dp else 6.dp))
            Text(
                text = formatted,
                style = baseStyle.copy(fontSize = fontSizeSp.sp),
                color = WarmIvory,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (result.didOverflowWidth && fontSizeSp > 9.5f) {
                        fontSizeSp = (fontSizeSp - 0.5f).coerceAtLeast(9.5f)
                    }
                }
            )
        }
    }
}

@Composable
fun StarRatingRow(
    stars: Int,
    maxStars: Int = 3,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        for (i in 1..maxStars) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (i <= stars) SaffronGold else WarmIvory.copy(alpha = 0.22f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun NaserComicBubble(
    dialogue: NaserDialogue?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = dialogue != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        if (dialogue != null) {
            val moodColor = when (dialogue.mood) {
                NaserMood.HAPPY -> PersianTurquoise
                NaserMood.LAUGHING -> SaffronGold
                NaserMood.PROUD -> EmeraldOk
                NaserMood.WORRIED -> SaffronAmber
                NaserMood.ANGRY -> CrimsonWarn
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                NightPlum.copy(alpha = 0.94f),
                                Color(0xFF28203B).copy(alpha = 0.94f)
                            )
                        )
                    )
                    .border(1.5.dp, moodColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        dialogue.isMechanic -> {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E4E79))
                                    .border(2.dp, SaffronAmber, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "اکبر",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        dialogue.isRahman -> {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2E5A44))
                                    .border(2.dp, SaffronGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "رحمان",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WarmIvory,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        else -> {
                            LocalArtworkImage(
                                resId = R.drawable.img_naser_portrait_1798588459546,
                                contentDescription = stringResource(R.string.cd_naser_portrait),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, moodColor, CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = dialogue.speakerNameFa,
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    dialogue.isMechanic -> Color(0xFF38BDF8)
                                    dialogue.isRahman -> Color(0xFF4ADE80)
                                    else -> SaffronGold
                                },
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = moodColor.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = when {
                                        dialogue.isMechanic -> "مکانیک"
                                        dialogue.isRahman -> "مسئول بار"
                                        else -> dialogue.mood.labelFa
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = moodColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = dialogue.textFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmIvory,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
