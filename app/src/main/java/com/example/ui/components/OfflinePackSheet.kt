package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.OfflineDownloadEstimator
import com.example.domain.OfflineDownloadSelection
import com.example.domain.OfflineLibraryStatus
import com.example.domain.OfflinePackCategory
import com.example.domain.QuranReciterOption
import com.example.domain.QuranTafsirOption
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OfflinePackSheet(
    isOnline: Boolean,
    savedMasjidsCount: Int,
    offlineStorageBytes: Long,
    libraryStatus: OfflineLibraryStatus,
    isDownloadingBatch: Boolean,
    batchProgressFraction: Float,
    batchProgressText: String?,
    onStartSelectedDownload: (OfflineDownloadSelection) -> Unit,
    onCancelBatch: () -> Unit,
    onClearCaches: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Core offline packs selected by default (~189 MB); heavy audio recitations (~7 GB) are opt-in below
    var selection by remember { mutableStateOf(OfflineDownloadSelection()) }

    val usedMbText = String.format(Locale.US, "%.1f MB used", offlineStorageBytes / (1024.0 * 1024.0))
    val selectedRemainingMb = OfflineDownloadEstimator.estimateRemainingMb(libraryStatus, selection)
    val selectedSizeLabel = OfflineDownloadEstimator.formatSizeLabel(selectedRemainingMb)
    val allTafsirIds = remember { QuranTafsirOption.entries.map { it.id }.toSet() }
    val allReciterIds = remember { QuranReciterOption.entries.map { it.id }.toSet() }

    val isEverythingSelected = selection.includeAreaMap &&
        selection.includeQuranText &&
        selection.selectedTafsirIds.containsAll(allTafsirIds) &&
        selection.selectedReciterIds.containsAll(allReciterIds) &&
        selection.includeHadithBooks &&
        selection.includeAdhanAlerts

    val isCoreAllSelected = selection.includeAreaMap &&
        selection.includeQuranText &&
        selection.selectedTafsirIds.containsAll(allTafsirIds) &&
        selection.selectedReciterIds.isEmpty() &&
        selection.includeHadithBooks &&
        selection.includeAdhanAlerts

    val hasPendingInSelection = selection.hasPendingItems(libraryStatus)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline Library & Maps",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            libraryStatus.isEverythingDownloaded ->
                                "100% downloaded · Everything works offline"
                            isOnline ->
                                "Core packs selected · Recitations optional below"
                            else ->
                                "Offline · Connect briefly to download packs"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOnline || libraryStatus.isEverythingDownloaded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = usedMbText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (!isOnline) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "You are offline. Prayer times, Qibla, Zakat, saved masjids, cached map tiles, and downloaded Qur'an, Tafsir, Audio & Hadith already work offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (libraryStatus.isEverythingDownloaded) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "All maps, Qur'an translations, Tafsirs, audio recitations, 21 Hadith books, and Adhan alerts are saved on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (isDownloadingBatch) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = batchProgressText ?: "Downloading selected offline packs…",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${(batchProgressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { batchProgressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = onCancelBatch,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("offline_cancel_batch_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pause / Cancel Download")
                        }
                    }
                }
            }

            if (!libraryStatus.isEverythingDownloaded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Choose Packs to Download",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            selection = if (isEverythingSelected) {
                                OfflineDownloadSelection(
                                    includeAreaMap = false,
                                    includeQuranText = false,
                                    selectedTafsirIds = emptySet(),
                                    selectedReciterIds = emptySet(),
                                    includeHadithBooks = false,
                                    includeAdhanAlerts = false
                                )
                            } else {
                                OfflineDownloadSelection.allIncludingAudio()
                            }
                        },
                        enabled = !isDownloadingBatch,
                        modifier = Modifier.testTag("offline_toggle_all_button")
                    ) {
                        Text(if (isEverythingSelected) "Deselect All" else "Select All")
                    }
                }
            }

            // 1. Area Map & Nearby Masjids
            SelectablePackCard(
                icon = Icons.Filled.Map,
                title = OfflinePackCategory.MAP_AND_MASJIDS.title,
                subtitle = if (libraryStatus.areaSaved) {
                    "$savedMasjidsCount masjids, routes & street tiles saved"
                } else {
                    "$savedMasjidsCount masjids cached · Saves street tiles (zoom 12–16)"
                },
                sizeBadge = if (libraryStatus.areaSaved) {
                    "Saved"
                } else {
                    OfflineDownloadEstimator.formatSizeLabel(OfflineDownloadEstimator.remainingMapMb(libraryStatus))
                },
                isComplete = libraryStatus.areaSaved,
                checked = selection.includeAreaMap,
                enabled = !isDownloadingBatch && !libraryStatus.areaSaved,
                onCheckedChange = { checked ->
                    selection = selection.copy(includeAreaMap = checked)
                },
                testTag = "offline_check_map"
            )

            // 2. Complete Qur'an Text (all 6 translations)
            val quranTextComplete = libraryStatus.isQuranTextComplete
            SelectablePackCard(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                title = OfflinePackCategory.QURAN_TEXT.title,
                subtitle = "${libraryStatus.cachedQuranEditionsCount} / ${libraryStatus.totalQuranEditionsCount} translations complete (114 Surahs each)",
                sizeBadge = if (quranTextComplete) {
                    "Saved"
                } else {
                    OfflineDownloadEstimator.formatSizeLabel(OfflineDownloadEstimator.remainingQuranTextMb(libraryStatus))
                },
                isComplete = quranTextComplete,
                checked = selection.includeQuranText,
                enabled = !isDownloadingBatch && !quranTextComplete,
                onCheckedChange = { checked ->
                    selection = selection.copy(includeQuranText = checked)
                },
                testTag = "offline_check_quran_text"
            )

            // 3. Offline Tafsirs (all 4 commentaries, individually selectable)
            val allTafsirsComplete = libraryStatus.isAllTafsirsComplete
            val anyTafsirSelected = selection.selectedTafsirIds.isNotEmpty()
            SelectablePackCard(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                title = OfflinePackCategory.ALL_TAFSIRS.title,
                subtitle = "${libraryStatus.completeTafsirsCount} / ${QuranTafsirOption.entries.size} complete Tafsirs (114 Surahs each)",
                sizeBadge = if (allTafsirsComplete) {
                    "Saved"
                } else {
                    OfflineDownloadEstimator.formatSizeLabel(
                        OfflineDownloadEstimator.remainingTafsirsMb(
                            libraryStatus,
                            if (anyTafsirSelected) selection.selectedTafsirIds else allTafsirIds
                        )
                    )
                },
                isComplete = allTafsirsComplete,
                checked = anyTafsirSelected,
                enabled = !isDownloadingBatch && !allTafsirsComplete,
                onCheckedChange = { checked ->
                    selection = selection.copy(
                        selectedTafsirIds = if (checked) allTafsirIds else emptySet()
                    )
                },
                testTag = "offline_check_tafsirs"
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuranTafsirOption.entries.forEach { edition ->
                        val doneSurahs = libraryStatus.cachedTafsirSurahs(edition)
                        val complete = libraryStatus.isTafsirComplete(edition)
                        val selected = selection.selectedTafsirIds.contains(edition.id)
                        val remLabel = OfflineDownloadEstimator.formatSizeLabel(
                            OfflineDownloadEstimator.remainingTafsirMb(libraryStatus, edition)
                        )
                        FilterChip(
                            selected = complete || selected,
                            enabled = !isDownloadingBatch && !complete,
                            onClick = {
                                val next = selection.selectedTafsirIds.toMutableSet()
                                if (selected) next.remove(edition.id) else next.add(edition.id)
                                selection = selection.copy(selectedTafsirIds = next)
                            },
                            leadingIcon = if (complete) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    if (complete) {
                                        "${edition.shortLabel} ✓"
                                    } else if (doneSurahs > 0) {
                                        "${edition.shortLabel} ($doneSurahs/114 · $remLabel)"
                                    } else {
                                        "${edition.shortLabel} · $remLabel"
                                    }
                                )
                            },
                            modifier = Modifier.testTag("offline_chip_tafsir_${edition.id}")
                        )
                    }
                }
            }

            // 4. Qur'an Audio Recitations (all 17 reciters × 114 Surahs, individually selectable)
            val allAudioComplete = libraryStatus.isAllAudioComplete
            val anyReciterSelected = selection.selectedReciterIds.isNotEmpty()
            SelectablePackCard(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = OfflinePackCategory.QURAN_AUDIO.title,
                subtitle = if (anyReciterSelected || allAudioComplete) {
                    "${libraryStatus.completeRecitersCount} / ${QuranReciterOption.entries.size} full reciters (114 Surahs each)"
                } else {
                    "${libraryStatus.completeRecitersCount} / ${QuranReciterOption.entries.size} saved · Off by default (tap to add)"
                },
                sizeBadge = if (allAudioComplete) {
                    "Saved"
                } else {
                    OfflineDownloadEstimator.formatSizeLabel(
                        OfflineDownloadEstimator.remainingRecitersMb(
                            libraryStatus,
                            if (anyReciterSelected) selection.selectedReciterIds else allReciterIds
                        )
                    )
                },
                isComplete = allAudioComplete,
                checked = anyReciterSelected,
                enabled = !isDownloadingBatch && !allAudioComplete,
                onCheckedChange = { checked ->
                    selection = selection.copy(
                        selectedReciterIds = if (checked) allReciterIds else emptySet()
                    )
                },
                testTag = "offline_check_audio"
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QuranReciterOption.entries.forEach { reciter ->
                            val doneSurahs = libraryStatus.cachedReciterSurahs(reciter)
                            val complete = libraryStatus.isReciterComplete(reciter)
                            val selected = selection.selectedReciterIds.contains(reciter.id)
                            val remLabel = OfflineDownloadEstimator.formatSizeLabel(
                                OfflineDownloadEstimator.remainingReciterMb(libraryStatus, reciter)
                            )
                            FilterChip(
                                selected = complete || selected,
                                enabled = !isDownloadingBatch && !complete,
                                onClick = {
                                    val next = selection.selectedReciterIds.toMutableSet()
                                    if (selected) next.remove(reciter.id) else next.add(reciter.id)
                                    selection = selection.copy(selectedReciterIds = next)
                                },
                                leadingIcon = if (complete) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        if (complete) {
                                            "${reciter.shortLabel} ✓"
                                        } else if (doneSurahs > 0) {
                                            "${reciter.shortLabel} ($doneSurahs/114 · $remLabel)"
                                        } else {
                                            "${reciter.shortLabel} · $remLabel"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("offline_chip_reciter_${reciter.id}")
                            )
                        }
                    }
                }
            }

            // 5. Complete Hadith Library (all 21 books)
            val allHadithComplete = libraryStatus.isAllHadithComplete
            SelectablePackCard(
                icon = Icons.Filled.AutoStories,
                title = OfflinePackCategory.ALL_HADITH.title,
                subtitle = "${libraryStatus.cachedHadithBookIds.size} / ${libraryStatus.totalHadithBooksCount} books downloaded",
                sizeBadge = if (allHadithComplete) {
                    "Saved"
                } else {
                    OfflineDownloadEstimator.formatSizeLabel(OfflineDownloadEstimator.remainingHadithMb(libraryStatus))
                },
                isComplete = allHadithComplete,
                checked = selection.includeHadithBooks,
                enabled = !isDownloadingBatch && !allHadithComplete,
                onCheckedChange = { checked ->
                    selection = selection.copy(includeHadithBooks = checked)
                },
                testTag = "offline_check_hadith"
            )

            // 6. Adhan Prayer Alerts
            val allAdhanComplete = libraryStatus.isAllAdhanComplete
            SelectablePackCard(
                icon = Icons.Filled.NotificationsActive,
                title = OfflinePackCategory.ADHAN_ALERTS.title,
                subtitle = "${libraryStatus.cachedAdhanCount} / ${libraryStatus.totalAdhanCount} Adhan recordings saved",
                sizeBadge = if (allAdhanComplete) {
                    "Saved"
                } else {
                    OfflineDownloadEstimator.formatSizeLabel(OfflineDownloadEstimator.remainingAdhanMb(libraryStatus))
                },
                isComplete = allAdhanComplete,
                checked = selection.includeAdhanAlerts,
                enabled = !isDownloadingBatch && !allAdhanComplete,
                onCheckedChange = { checked ->
                    selection = selection.copy(includeAdhanAlerts = checked)
                },
                testTag = "offline_check_adhan"
            )

            if (!libraryStatus.isEverythingDownloaded) {
                Button(
                    onClick = { onStartSelectedDownload(selection) },
                    enabled = isOnline && !isDownloadingBatch && hasPendingInSelection,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("offline_download_selected_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isDownloadingBatch -> "Downloading…"
                            !hasPendingInSelection -> "Select at least one pack"
                            isEverythingSelected || isCoreAllSelected -> "Download All · $selectedSizeLabel"
                            else -> "Download Selected · $selectedSizeLabel"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = onClearCaches,
                enabled = !isDownloadingBatch && offlineStorageBytes > 0L,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("offline_clear_cache_button")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                val clearMb = String.format(Locale.US, "%.1f MB", offlineStorageBytes / (1024.0 * 1024.0))
                Text("Clear Offline Storage ($clearMb)")
            }
        }
    }
}

@Composable
private fun SelectablePackCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    sizeBadge: String,
    isComplete: Boolean,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    extraContent: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isComplete) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) { onCheckedChange(!checked) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isComplete) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = sizeBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isComplete) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (isComplete) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "$title downloaded",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(24.dp)
                            .testTag(testTag)
                    )
                } else {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = if (enabled) onCheckedChange else null,
                        modifier = Modifier.testTag(testTag)
                    )
                }
            }
            if (extraContent != null) {
                extraContent()
            }
        }
    }
}
