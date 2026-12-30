package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.StorySlide
import com.example.ui.components.LocalArtworkImage
import com.example.ui.theme.NightPlum
import com.example.ui.theme.ObsidianAsphalt
import com.example.ui.theme.PersianTurquoise
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SandMuted
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.WarmIvory

@Composable
fun StoryScreen(
    onBack: () -> Unit,
    onSlideChanged: (StorySlide) -> Unit,
    onStartStoryMission: () -> Unit
) {
    BackHandler { onBack() }

    val slides = GameCatalog.storySlides
    var index by remember { mutableIntStateOf(0) }
    val slide = slides[index]
    val isLast = index == slides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianAsphalt.copy(alpha = 0.94f),
                        Color(0xFF211734).copy(alpha = 0.97f),
                        ObsidianAsphalt
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = NightPlum.copy(alpha = 0.85f)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("story_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = WarmIvory
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = SaffronGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "حالت داستانی ناصر شوفر",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WarmIvory
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = PersianTurquoise.copy(alpha = 0.2f),
                    modifier = Modifier.border(1.dp, TurquoiseGlow.copy(alpha = 0.5f), RoundedCornerShape(50.dp))
                ) {
                    Text(
                        text = "${index + 1} / ${slides.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TurquoiseGlow,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Dual Story Scene Switcher Thumbnails (lets player inspect both illustrations anytime!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StorySceneTabChip(
                    title = "صحنه ۱: خاور بنز ناصر",
                    selected = slide.sceneImageIndex == 0,
                    onClick = {
                        val targetIdx = slides.indexOfFirst { it.sceneImageIndex == 0 }.coerceAtLeast(0)
                        index = targetIdx
                        onSlideChanged(slides[targetIdx])
                    },
                    modifier = Modifier.weight(1f)
                )
                StorySceneTabChip(
                    title = "صحنه ۲: پایانه و رحمان",
                    selected = slide.sceneImageIndex == 1,
                    onClick = {
                        val targetIdx = slides.indexOfFirst { it.sceneImageIndex == 1 }.coerceAtLeast(0)
                        index = targetIdx
                        onSlideChanged(slides[targetIdx])
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Main Animated Comic Illustration Frame
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NightPlum,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .border(2.dp, SaffronGold.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
            ) {
                AnimatedContent(
                    targetState = slide.sceneImageIndex,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "story_scene_anim"
                ) { sceneIdx ->
                    val imgRes = if (sceneIdx == 0) {
                        R.drawable.img_story_scene_1
                    } else {
                        R.drawable.img_story_scene_2_1798598501248
                    }
                    Box {
                        LocalArtworkImage(
                            resId = imgRes,
                            contentDescription = slide.chapterTitleFa,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(22.dp))
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianAsphalt.copy(alpha = 0.82f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .border(1.dp, SaffronAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                text = slide.chapterTitleFa,
                                style = MaterialTheme.typography.labelLarge,
                                color = SaffronGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Expressive Comic Dialogue Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NightPlum.copy(alpha = 0.96f),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .border(
                        1.5.dp,
                        if (slide.isRahman) PersianTurquoise else SaffronAmber,
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (slide.isRahman) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2E5A44))
                                    .border(2.dp, TurquoiseGlow, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "رحمان",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WarmIvory,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            LocalArtworkImage(
                                resId = R.drawable.img_naser_portrait_1798588459546,
                                contentDescription = stringResource(R.string.cd_naser_portrait),
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, SaffronGold, CircleShape)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = slide.speakerFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (slide.isRahman) TurquoiseGlow else SaffronGold
                            )
                            Text(
                                text = slide.roleBadgeFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = SandMuted
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedContent(
                        targetState = slide.dialogueFa,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "story_text_anim"
                    ) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyLarge,
                            color = WarmIvory
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Progress Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                slides.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .size(if (idx == index) 12.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (idx == index) SaffronGold else WarmIvory.copy(alpha = 0.25f))
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Navigation Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (index > 0) {
                    OutlinedButton(
                        onClick = {
                            index--
                            onSlideChanged(slides[index])
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(0.42f)
                            .height(54.dp)
                            .testTag("story_prev_button")
                    ) {
                        Text("قبلی", style = MaterialTheme.typography.titleMedium, color = WarmIvory)
                    }
                }

                Button(
                    onClick = {
                        if (isLast) {
                            onStartStoryMission()
                        } else {
                            index++
                            onSlideChanged(slides[index])
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLast) PersianTurquoise else SaffronAmber,
                        contentColor = ObsidianAsphalt
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("story_next_button")
                ) {
                    Icon(
                        imageVector = if (isLast) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isLast) "شروع اولین قرارداد (۵ میلیون تومان)" else "ادامه داستان",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun StorySceneTabChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PersianTurquoise.copy(alpha = 0.25f) else NightPlum.copy(alpha = 0.78f),
        modifier = modifier
            .height(48.dp)
            .border(
                1.dp,
                if (selected) TurquoiseGlow else WarmIvory.copy(alpha = 0.16f),
                RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TurquoiseGlow else SandMuted,
                maxLines = 1
            )
        }
    }
}
