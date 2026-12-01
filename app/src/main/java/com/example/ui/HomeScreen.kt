package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AppSoundEffects
import com.example.audio.SoundEffectType
import com.example.domain.DailyWorshipLog
import com.example.domain.HadithEntry
import com.example.domain.IslamicCalendar
import com.example.domain.JumuahSunnahItem
import com.example.domain.OfflineDownloadEstimator
import com.example.domain.PrayerLogStatus
import com.example.domain.PrayerName
import com.example.domain.PrayerTimeCalculator
import com.example.domain.SolarHorizonState
import com.example.domain.SurahCatalog
import com.example.sharing.ShareCardPayload
import com.example.ui.components.CircularPrayerCountdownRing
import com.example.ui.components.IslamicAmbientBackground
import com.example.ui.components.IslamicHeroBackdropOverlay
import com.example.ui.components.LocalShareCardLauncher
import com.example.ui.components.resolvePrayerHeroMood
import com.example.ui.components.walkthroughTarget
import com.example.ui.theme.LocalReadingTypography
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: MasjidMapUiState,
    onRequestLocation: () -> Unit,
    onOpenOfflineSheet: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenHijriDialog: () -> Unit,
    onOpenWorship: () -> Unit,
    onOpenMoreTools: () -> Unit,
    onOpenTopicsSearch: () -> Unit,
    onQuickCyclePrayer: (PrayerName) -> Unit,
    onContinueQuran: (surah: Int, ayah: Int) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onToggleHadithBookmark: () -> Unit,
    onOpenHomeMasjidTimes: () -> Unit,
    onNavigateToHomeMasjid: () -> Unit,
    onExitGeofenceQuietMode: () -> Unit,
    onShiftPrayerDate: (Int) -> Unit,
    onResetPrayerDate: () -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    isPlayingKahf: Boolean = false,
    onListenAlKahf: () -> Unit = {},
    onMarkJumuahKahfStarted: (String) -> Unit = {},
    onToggleJumuahSunnah: (JumuahSunnahItem, String) -> Unit = { _, _ -> },
    onIncrementJumuahSalawat: (String) -> Unit = {},
    activeWalkthroughStepId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val launchShareCard = LocalShareCardLauncher.current
    val reading = LocalReadingTypography.current
    val borderAlpha = if (reading.highContrastLargePrint) 0.9f else 0.48f
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = borderAlpha)
    val cardSurface = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
    val schedule = state.homePrayerSchedule
    val nextPrayer = schedule.nextPrayer
    val isTodaySelected = state.selectedHomeDateOffsetDays == 0
    val hijriSelected = state.homeSelectedHijri
    val jumuahStatus = remember(state.selectedHomeDateOffsetDays, schedule) {
        IslamicCalendar.resolveJumuahWindowStatus(
            nowMillis = System.currentTimeMillis(),
            todayMaghribMillis = schedule.entries.firstOrNull { it.name == PrayerName.MAGHRIB }?.timeMillis,
            todayAsrMillis = schedule.entries.firstOrNull { it.name == PrayerName.ASR }?.timeMillis,
            targetDayOffsetDays = state.selectedHomeDateOffsetDays
        )
    }
    val lastSurahInfo = remember(state.lastReadSurah) {
        SurahCatalog.surahs.firstOrNull { it.number == state.lastReadSurah }
            ?: SurahCatalog.surahs.first()
    }
    val heroMood = remember(schedule.currentPrayerLabel, isTodaySelected) {
        resolvePrayerHeroMood(schedule.currentPrayerLabel, isTodaySelected)
    }
    val ringProgress = remember(schedule.millisUntilNext, isTodaySelected) {
        if (!isTodaySelected) 1f
        else (1f - (schedule.millisUntilNext.toFloat() / (5f * 3_600_000f))).coerceIn(0.08f, 0.98f)
    }

    val scrollState = rememberScrollState()
    val salahRecordRequester = remember { BringIntoViewRequester() }
    val quickDockRequester = remember { BringIntoViewRequester() }
    val solarHorizonRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(activeWalkthroughStepId) {
        when (activeWalkthroughStepId) {
            "prayer_hero", "download_all", "settings_button", "solar_horizon" -> scrollState.animateScrollTo(0)
            "salah_record" -> salahRecordRequester.bringIntoView()
            "quick_dock" -> quickDockRequester.bringIntoView()
        }
    }

    IslamicAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 1. Serene Header + Global Search Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Assalamu Alaikum",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable(enabled = !state.hasLocationPermission) {
                                onRequestLocation()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = state.homeLocationLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!state.isOnline) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.clickable(onClick = onOpenOfflineSheet)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudOff,
                                        contentDescription = "Offline mode",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        val remainingMb = OfflineDownloadEstimator.estimateTotalAllRemainingMb(state.offlineLibraryStatus)
                        if (state.isDownloadingOfflineBatch ||
                            (!state.offlineLibraryStatus.isEverythingDownloaded && remainingMb > 0.05)
                        ) {
                            val sizeLabel = OfflineDownloadEstimator.formatSizeLabel(remainingMb)
                            IconButton(
                                onClick = onOpenOfflineSheet,
                                modifier = Modifier
                                    .size(48.dp)
                                    .walkthroughTarget("download_all")
                                    .testTag("home_download_all_button")
                            ) {
                                if (state.isDownloadingOfflineBatch) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { state.offlineBatchProgressFraction.coerceIn(0f, 1f) },
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${(state.offlineBatchProgressFraction * 100).toInt()}%",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDownload,
                                            contentDescription = "Download offline library ($sizeLabel)",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = sizeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                lineHeight = 9.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .walkthroughTarget("settings_button")
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Quiet Global Unified Search & Topics Bar
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardSurface,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                            onOpenTopicsSearch()
                        }
                        .testTag("home_global_search_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Search Surahs, verses, Hadiths, Duas & Topics…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Topics Hub",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (state.activeGeofenceMasjidName != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onExitGeofenceQuietMode)
                            .testTag("home_geofence_dnd_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DoNotDisturbOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Quiet Mode active · Near ${state.activeGeofenceMasjidName} · Tap to exit",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Time-of-Day Dynamic Prayer Hero Card + Integrated Hijri Chip + Solar Horizon
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                contentColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .walkthroughTarget("prayer_hero")
                    .testTag("home_prayer_hero_card")
            ) {
                Box(
                    modifier = Modifier.background(Brush.verticalGradient(heroMood.gradientColors))
                ) {
                    IslamicHeroBackdropOverlay(alpha = 0.22f)
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Top Meta Row: Phase label + Integrated Hijri Calendar Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = heroMood.phaseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp,
                                color = Color.White.copy(alpha = 0.78f)
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                                        onOpenHijriDialog()
                                    }
                                    .testTag("home_hijri_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = "Open Hijri calendar",
                                        tint = heroMood.accentGlowColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${hijriSelected.day} ${hijriSelected.monthName} ${hijriSelected.year}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                    if (jumuahStatus.isActive) {
                                        Text(
                                            text = "· ${jumuahStatus.badgeLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = heroMood.accentGlowColor
                                        )
                                    }
                                }
                            }
                        }

                        // Focal Current Prayer + Animated Radial Countdown Ring
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTodaySelected) schedule.currentPrayerLabel else state.homeSelectedDateLabel,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isTodaySelected) {
                                        "Started ${schedule.currentPrayerTimeFormatted}"
                                    } else {
                                        hijriSelected.formatted
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                                if (isTodaySelected && nextPrayer != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Next: ${nextPrayer.name.displayName} at ${nextPrayer.formattedTime}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = heroMood.accentGlowColor
                                    )
                                }
                            }

                            if (isTodaySelected) {
                                CircularPrayerCountdownRing(
                                    progress = ringProgress,
                                    accentColor = heroMood.accentGlowColor,
                                    trackColor = Color.White.copy(alpha = 0.16f),
                                    size = 86.dp
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = formatCompactCountdown(schedule.millisUntilNext),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = nextPrayer?.name?.displayName?.take(4)?.uppercase() ?: "LEFT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            color = heroMood.accentGlowColor
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onResetPrayerDate)
                                        .testTag("home_date_reset")
                                ) {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        // Compact Date Scrubber
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_date_scrubber"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onShiftPrayerDate(-1) }
                                    .testTag("home_date_prev")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous day prayer times",
                                        tint = Color.White
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isTodaySelected, onClick = onResetPrayerDate)
                                ) {
                                    Text(
                                        text = state.homeSelectedDateLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onShiftPrayerDate(7) }
                                        .testTag("home_date_plus7")
                                ) {
                                    Text(
                                        text = "+7d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = heroMood.accentGlowColor,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onShiftPrayerDate(1) }
                                    .testTag("home_date_next")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next day prayer times",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.16f))

                        // 6-Column Prayer Times Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            schedule.entries.forEach { entry ->
                                val isCurrent = entry.isCurrent
                                val isNext = entry.isNext
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isCurrent -> Color.White.copy(alpha = 0.22f)
                                        isNext -> heroMood.accentGlowColor.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = entry.name.displayName.take(4),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isCurrent || isNext) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent || isNext) Color.White else Color.White.copy(alpha = 0.72f),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = entry.formattedTime.replace(" AM", "").replace(" PM", ""),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = if (isCurrent || isNext) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isCurrent) heroMood.accentGlowColor else Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Integrated Compact Solar Horizon & Nafl Safety Strip
                        IntegratedHeroHorizonStrip(
                            horizon = state.homeSolarHorizon,
                            isTodaySelected = isTodaySelected,
                            accentColor = heroMood.accentGlowColor,
                            onClick = {
                                AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                                onOpenMoreTools()
                            },
                            modifier = Modifier
                                .bringIntoViewRequester(solarHorizonRequester)
                                .walkthroughTarget("solar_horizon")
                                .testTag("home_solar_horizon_card")
                        )

                        if (!state.hasLocationPermission) {
                            Button(
                                onClick = onRequestLocation,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_enable_location_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Use My Location for Accurate Times")
                            }
                        }
                    }
                }
            }

            // 3. Unified "Today's Rhythm" Card (Salah Record + Continue Qur'an + Home Masjid/Jumu'ah)
            val todayLog = state.worshipTrackerState.todayLog
            val nightWindows = state.nightWorshipWindows
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .bringIntoViewRequester(salahRecordRequester)
                    .walkthroughTarget("salah_record")
                    .testTag("home_worship_summary_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Salah Header + Streak
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                                onOpenWorship()
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Rhythm · ${todayLog.completedPrayersCount}/5 Salah",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Suhoor ${nightWindows.suhoorEndsFormatted} · Tahajjud ${nightWindows.lastThirdStartFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${state.worshipTrackerState.currentStreakDays}d · Planner ›",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // 5 Interactive Prayer Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DailyWorshipLog.trackedPrayers.forEach { prayer ->
                            val status = todayLog.prayerStatuses[prayer] ?: PrayerLogStatus.UNLOGGED
                            val bg = when (status) {
                                PrayerLogStatus.IN_MASJID -> MaterialTheme.colorScheme.primary
                                PrayerLogStatus.ON_TIME -> MaterialTheme.colorScheme.primaryContainer
                                PrayerLogStatus.LATE -> MaterialTheme.colorScheme.secondaryContainer
                                PrayerLogStatus.QADA -> MaterialTheme.colorScheme.tertiaryContainer
                                PrayerLogStatus.UNLOGGED -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val fg = when (status) {
                                PrayerLogStatus.IN_MASJID -> MaterialTheme.colorScheme.onPrimary
                                PrayerLogStatus.ON_TIME -> MaterialTheme.colorScheme.onPrimaryContainer
                                PrayerLogStatus.LATE -> MaterialTheme.colorScheme.onSecondaryContainer
                                PrayerLogStatus.QADA -> MaterialTheme.colorScheme.onTertiaryContainer
                                PrayerLogStatus.UNLOGGED -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                border = if (status == PrayerLogStatus.UNLOGGED) BorderStroke(1.dp, borderColor) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                        onQuickCyclePrayer(prayer)
                                    }
                                    .testTag("home_salah_chip_${prayer.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = when (status) {
                                            PrayerLogStatus.IN_MASJID -> Icons.Outlined.Mosque
                                            PrayerLogStatus.UNLOGGED -> Icons.Filled.RadioButtonUnchecked
                                            else -> Icons.Filled.CheckCircle
                                        },
                                        contentDescription = "${prayer.displayName}: ${status.displayName}",
                                        tint = fg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = prayer.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = status.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = fg.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = borderColor.copy(alpha = 0.55f))

                    // Inline Continue Reading Qur'an Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                onContinueQuran(lastSurahInfo.number, state.lastReadAyah)
                            }
                            .padding(vertical = 4.dp)
                            .testTag("home_continue_quran_card"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Continue Qur'an",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Surah ${lastSurahInfo.nameEnglish} · Ayah ${state.lastReadAyah}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = lastSurahInfo.nameArabic,
                            fontFamily = reading.arabicFontFamily,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Inline Pinned Home Masjid Row (if pinned)
                    state.homeMasjid?.let { homeMasjid ->
                        val leaveInfo = state.leaveForMasjidInfo
                        HorizontalDivider(color = borderColor.copy(alpha = 0.45f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_masjid_commute_card"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenHomeMasjidTimes)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = homeMasjid.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (leaveInfo != null) {
                                        Text(
                                            text = if (leaveInfo.shouldLeaveNow) {
                                                "Leave now · ${leaveInfo.prayerName.displayName}"
                                            } else {
                                                "Leave in ${leaveInfo.leaveInMinutes}m · ${leaveInfo.iqamahFormatted ?: leaveInfo.adhanFormatted}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = onOpenHomeMasjidTimes,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("home_times_home_masjid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = "Masjid times",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onNavigateToHomeMasjid,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("home_guide_home_masjid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Navigation,
                                        contentDescription = "Guide to masjid",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                }
            }

            // Automatic Jumu'ah Mode Card (Thursday after Maghrib through Friday)
            if (state.autoJumuahModeEnabled && jumuahStatus.isActive) {
                val checklist = state.worshipTrackerState.jumuahChecklist.takeIf {
                    it.weekKey == jumuahStatus.weekKey
                } ?: com.example.domain.JumuahChecklistState(weekKey = jumuahStatus.weekKey)
                val homeMasjid = state.homeMasjid
                val homeJumuahTimes = homeMasjid?.let { state.jumuahByMasjid[it.id] }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardSurface,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = if (reading.highContrastLargePrint) 0.9f else 0.38f
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .testTag("home_jumuah_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = jumuahStatus.badgeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Text(
                                text = "${checklist.completedCount}/${JumuahSunnahItem.entries.size} Sunnahs",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = jumuahStatus.headline,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = jumuahStatus.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (homeMasjid != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenHomeMasjidTimes)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Mosque,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = homeMasjid.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (homeJumuahTimes?.isConfigured == true) {
                                                    "Khutbah · ${homeJumuahTimes.summaryText()}"
                                                } else {
                                                    "Tap to add Jumu'ah Khutbah times"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open masjid Jumu'ah times",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                    onMarkJumuahKahfStarted(jumuahStatus.weekKey)
                                    onOpenSurah(18)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_jumuah_kahf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Read Al-Kahf", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            Button(
                                onClick = {
                                    AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                    onMarkJumuahKahfStarted(jumuahStatus.weekKey)
                                    onListenAlKahf()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_jumuah_play_kahf_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlayingKahf) {
                                        Icons.Filled.Pause
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isPlayingKahf) "Playing Kahf" else "Listen Kahf",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            JumuahSunnahItem.entries.forEach { item ->
                                val done = checklist.completedIds.contains(item.id)
                                if (item == JumuahSunnahItem.SALAWAT) {
                                    FilterChip(
                                        selected = done || checklist.salawatCount > 0,
                                        onClick = { onIncrementJumuahSalawat(jumuahStatus.weekKey) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                if (checklist.salawatCount > 0) {
                                                    "Salawat +10 (${checklist.salawatCount})"
                                                } else {
                                                    "Salawat +10"
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("jumuah_chip_salawat")
                                    )
                                } else {
                                    FilterChip(
                                        selected = done,
                                        onClick = { onToggleJumuahSunnah(item, jumuahStatus.weekKey) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag("jumuah_chip_${item.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Focused 4-Tile Quick Dock (Calm single row; secondary tools live in Toolkit drawer)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .bringIntoViewRequester(quickDockRequester)
                    .walkthroughTarget("quick_dock")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickDockIconAction(
                        label = "Qibla",
                        icon = Icons.Filled.Explore,
                        borderColor = borderColor,
                        onClick = {
                            AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                            onOpenQibla()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_qibla_button")
                    )
                    QuickDockIconAction(
                        label = "Tasbeeh",
                        icon = Icons.Filled.SelfImprovement,
                        borderColor = borderColor,
                        onClick = {
                            AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                            onOpenAdhkar()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_adhkar_button")
                    )
                    QuickDockIconAction(
                        label = "Topics",
                        icon = Icons.Filled.AutoAwesome,
                        borderColor = borderColor,
                        onClick = {
                            AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                            onOpenTopicsSearch()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_topics_button")
                    )
                    QuickDockIconAction(
                        label = "All Tools",
                        icon = Icons.Filled.Apps,
                        borderColor = borderColor,
                        onClick = {
                            AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                            onOpenMoreTools()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_more_tools_button")
                    )
                }
            }

            // 5. Daily Reflection (Hadith of the Day Editorial Card)
            val hadith = state.hadithOfTheDay
            val isHadithBookmarked = state.hadithBookmarks.any { it.id == hadith.id }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .testTag("hadith_of_the_day_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoStories,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Daily Reflection · Hadith",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${hadith.bookTitle} · ${hadith.numberLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    AppSoundEffects.play(context, SoundEffectType.BOOKMARK_SAVE)
                                    onToggleHadithBookmark()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("bookmark_hadith_of_the_day_button")
                            ) {
                                Icon(
                                    imageVector = if (isHadithBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = if (isHadithBookmarked) "Remove Hadith bookmark" else "Bookmark Hadith of the Day",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(
                                onClick = { launchShareCard(buildHadithSharePayload(hadith)) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("share_hadith_of_the_day_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share Hadith of the Day",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (hadith.arabicText.isNotBlank()) {
                        Text(
                            text = hadith.arabicText,
                            fontFamily = reading.arabicFontFamily,
                            fontSize = (reading.arabicFontSizeSp * 0.88f).coerceAtLeast(21f).sp,
                            lineHeight = (reading.arabicFontSizeSp * 1.46f).sp,
                            textAlign = TextAlign.End,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (hadith.narrator.isNotBlank()) {
                        Text(
                            text = hadith.narrator,
                            fontFamily = reading.englishFontFamily,
                            fontSize = (reading.englishFontSizeSp - 0.5f).coerceAtLeast(13f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = hadith.englishText,
                        fontFamily = reading.englishFontFamily,
                        fontSize = reading.englishFontSizeSp.sp,
                        lineHeight = (reading.englishFontSizeSp * 1.5f).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        hadith.grade?.let { grade ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = grade,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } ?: Spacer(modifier = Modifier.width(1.dp))

                        TextButton(
                            onClick = { onNavigateTab(MainTab.HADITH) },
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("home_explore_hadith_button")
                        ) {
                            Text("Explore 21 Books ›")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun IntegratedHeroHorizonStrip(
    horizon: SolarHorizonState,
    isTodaySelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeWindow = horizon.activeWindow
    val cautionColor = Color(0xFFFFB4AB)
    val trackColor = Color.White.copy(alpha = 0.22f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.16f),
        border = BorderStroke(
            width = 1.dp,
            color = if (activeWindow != null) cautionColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .width(74.dp)
                    .height(38.dp)
                    .clipToBounds()
            ) {
                val geom = PrayerTimeCalculator.computeSolarHorizonGeometry(
                    canvasWidth = size.width,
                    canvasHeight = size.height,
                    hPad = 8.dp.toPx(),
                    topPad = 6.dp.toPx(),
                    bottomPad = 6.dp.toPx()
                )
                val topLeft = Offset(geom.left, geom.top)
                val arcSize = Size(geom.arcWidth, geom.arcHeight)
                drawLine(
                    color = trackColor,
                    start = Offset(4.dp.toPx(), geom.horizonY),
                    end = Offset(size.width - 4.dp.toPx(), geom.horizonY),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawArc(
                    color = trackColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                horizon.windows.forEach { w ->
                    val startAngle = 180f + w.startFractionOfDaylight * 180f
                    val sweep = ((w.endFractionOfDaylight - w.startFractionOfDaylight) * 180f).coerceAtLeast(6f)
                    drawArc(
                        color = cautionColor.copy(alpha = 0.85f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                if (horizon.isDaytime) {
                    val pt = geom.pointAt(horizon.sunFraction)
                    drawCircle(
                        color = if (activeWindow != null) cautionColor else accentColor,
                        radius = 4.dp.toPx(),
                        center = Offset(pt.x, pt.y)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (activeWindow != null) Icons.Filled.WarningAmber else Icons.Filled.WbSunny,
                        contentDescription = null,
                        tint = if (activeWindow != null) cautionColor else accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            activeWindow != null -> "Makruh · Wait ${horizon.minutesUntilActiveWindowEnds}m (${activeWindow.type.shortTitle})"
                            isTodaySelected -> "Nafl Prayer Safe"
                            else -> "Solar Horizon"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeWindow != null) cautionColor else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (horizon.windows.size >= 3) {
                    Text(
                        text = "Rise ${horizon.windows[0].startFormatted} · Set ${horizon.windows[2].endFormatted}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDockIconAction(
    label: String,
    icon: ImageVector,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f)),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatCompactCountdown(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) {
        String.format(Locale.getDefault(), "%dh %02dm", h, m)
    } else {
        String.format(Locale.getDefault(), "%dm %02ds", m, s)
    }
}

internal fun buildHadithSharePayload(hadith: HadithEntry): ShareCardPayload {
    val attribution = hadith.reference.ifBlank { "${hadith.bookTitle} (${hadith.numberLabel})" }
    val plain = buildString {
        if (hadith.arabicText.isNotBlank()) {
            appendLine(hadith.arabicText)
            appendLine()
        }
        if (hadith.narrator.isNotBlank()) {
            appendLine(hadith.narrator)
        }
        appendLine("\"${hadith.englishText}\"")
        appendLine()
        append("— $attribution")
    }
    return ShareCardPayload(
        categoryBadge = "Prophetic Hadith",
        title = "${hadith.bookTitle} · ${hadith.numberLabel}",
        arabicText = hadith.arabicText.takeIf { it.isNotBlank() },
        secondaryHeading = hadith.narrator.takeIf { it.isNotBlank() },
        bodyText = "\"${hadith.englishText}\"",
        footerAttribution = attribution,
        plainShareText = plain
    )
}
