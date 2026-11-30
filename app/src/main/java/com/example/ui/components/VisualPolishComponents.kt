package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SurahCatalog
import com.example.ui.QuranUiState

data class PrayerHeroMood(
    val gradientColors: List<Color>,
    val accentGlowColor: Color,
    val phaseLabel: String
)

fun resolvePrayerHeroMood(currentPrayerLabel: String, isToday: Boolean): PrayerHeroMood {
    if (!isToday) {
        return PrayerHeroMood(
            gradientColors = listOf(Color(0xFF134B3D), Color(0xFF0B3228)),
            accentGlowColor = Color(0xFFD6B97A),
            phaseLabel = "SCHEDULE PREVIEW"
        )
    }
    val lower = currentPrayerLabel.lowercase()
    return when {
        "fajr" in lower -> PrayerHeroMood(
            gradientColors = listOf(Color(0xFF1A2F4F), Color(0xFF114039)),
            accentGlowColor = Color(0xFF9EC5FF),
            phaseLabel = "DAWN · FAJR"
        )
        "sunrise" in lower || "dhuhr" in lower -> PrayerHeroMood(
            gradientColors = listOf(Color(0xFF0E5A47), Color(0xFF144235)),
            accentGlowColor = Color(0xFFEBD28F),
            phaseLabel = if ("sunrise" in lower) "MORNING · DUHA" else "MIDDAY · DHUHR"
        )
        "asr" in lower -> PrayerHeroMood(
            gradientColors = listOf(Color(0xFF125245), Color(0xFF284834)),
            accentGlowColor = Color(0xFFF0C97D),
            phaseLabel = "AFTERNOON · ASR"
        )
        "maghrib" in lower -> PrayerHeroMood(
            gradientColors = listOf(Color(0xFF472742), Color(0xFF183D37)),
            accentGlowColor = Color(0xFFF4B284),
            phaseLabel = "TWILIGHT · MAGHRIB"
        )
        else -> PrayerHeroMood(
            gradientColors = listOf(Color(0xFF0D2E2A), Color(0xFF081F26)),
            accentGlowColor = Color(0xFFAAD8C8),
            phaseLabel = "NIGHT · ISHA"
        )
    }
}

@Composable
fun CircularPrayerCountdownRing(
    progress: Float,
    accentColor: Color,
    trackColor: Color,
    size: Dp = 74.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.02f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "prayer_ring_progress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 4.5.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

@Composable
fun ShimmerSkeletonCard(
    height: Dp = 112.dp,
    cornerRadius: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = MaterialTheme.colorScheme.surfaceContainerLow
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 160f)
    )
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        Column(
            modifier = Modifier
                .background(brush)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            )
        }
    }
}

@Composable
fun ShimmerSkeletonFeed(
    count: Int = 4,
    cardHeight: Dp = 124.dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(count) {
            ShimmerSkeletonCard(
                height = cardHeight,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }
    }
}

@Composable
fun GlobalQuranMiniPlayer(
    quranState: QuranUiState,
    onOpenListeningPage: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextAyah: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = quranState.playingSurah != null && !quranState.isListeningPageVisible
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(
            animationSpec = tween(260, easing = FastOutSlowInEasing),
            initialOffsetY = { it / 2 }
        ),
        exit = fadeOut(tween(180)) + slideOutVertically(
            animationSpec = tween(200),
            targetOffsetY = { it / 2 }
        ),
        modifier = modifier
    ) {
        val surahNum = quranState.playingSurah ?: return@AnimatedVisibility
        val ayahNum = quranState.playingAyah ?: 1
        val surahInfo = SurahCatalog.byNumber(surahNum)
        val loopBadge = when {
            quranState.loopRangeStartAyah != null && quranState.loopRangeEndAyah != null ->
                " · Loop ${quranState.loopRangeStartAyah}-${quranState.loopRangeEndAyah}"
            quranState.ayahRepeatTarget == 0 -> " · ∞"
            quranState.ayahRepeatTarget > 1 -> " · ${quranState.ayahRepeatTarget}×"
            else -> ""
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.97f),
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenListeningPage)
                .testTag("global_quran_mini_player")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { quranState.audioProgressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (quranState.isBufferingAudio) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${surahInfo.nameEnglish} · Ayah $ayahNum/${surahInfo.ayahCount}$loopBadge",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = quranState.selectedReciter.shortLabel +
                                if (quranState.playbackSpeed != 1.0f) " · ${quranState.playbackSpeed}x" else " · Tap for player",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("global_mini_play_pause")
                    ) {
                        Icon(
                            imageVector = if (quranState.isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (quranState.isPlayingAudio) "Pause recitation" else "Resume recitation",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onNextAyah,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("global_mini_next")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next Ayah",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onStop,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("global_mini_stop")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Stop recitation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
