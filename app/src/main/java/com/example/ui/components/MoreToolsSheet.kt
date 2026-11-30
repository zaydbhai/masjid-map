package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AppSoundEffects
import com.example.audio.SoundEffectType
import com.example.domain.GeoFormatters
import com.example.domain.Masjid
import com.example.domain.PrayerName
import com.example.domain.SolarHorizonState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreToolsSheet(
    favoriteMasjids: List<Masjid>,
    iqamahByMasjid: Map<String, Map<PrayerName, String>>,
    solarHorizon: SolarHorizonState,
    isEverythingDownloaded: Boolean,
    onOpenQibla: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenWorship: () -> Unit,
    onOpenDuas: () -> Unit,
    onOpenTopicsSearch: () -> Unit,
    onOpenZakat: () -> Unit,
    onOpenHijri: () -> Unit,
    onOpenWidgetCustomizer: () -> Unit,
    onOpenOffline: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectFavoriteMasjid: (Masjid) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Islamic Toolkit",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "All daily worship tools, calculators & saved masjids",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close toolkit")
                }
            }

            // 3-column calm toolkit grid
            val tools = buildList {
                add(ToolEntry("Topics & Search", Icons.Filled.AutoAwesome, "more_tool_topics") { onDismiss(); onOpenTopicsSearch() })
                add(ToolEntry("Qibla Compass", Icons.Filled.Explore, "more_tool_qibla") { onDismiss(); onOpenQibla() })
                add(ToolEntry("Adhkar & Tasbeeh", Icons.Filled.SelfImprovement, "more_tool_adhkar") { onDismiss(); onOpenAdhkar() })
                add(ToolEntry("Worship & Khatam", Icons.Filled.WbSunny, "more_tool_worship") { onDismiss(); onOpenWorship() })
                add(ToolEntry("Duas & Guides", Icons.AutoMirrored.Filled.MenuBook, "more_tool_duas") { onDismiss(); onOpenDuas() })
                add(ToolEntry("Zakat Calculator", Icons.Filled.Calculate, "more_tool_zakat") { onDismiss(); onOpenZakat() })
                add(ToolEntry("Hijri Calendar", Icons.Filled.CalendarMonth, "more_tool_hijri") { onDismiss(); onOpenHijri() })
                add(ToolEntry("Home Widget", Icons.Filled.Widgets, "more_tool_widget") { onDismiss(); onOpenWidgetCustomizer() })
                if (!isEverythingDownloaded) {
                    add(ToolEntry("Offline Library", Icons.Filled.CloudDownload, "more_tool_offline") { onDismiss(); onOpenOffline() })
                } else {
                    add(ToolEntry("Preferences", Icons.Filled.Tune, "more_tool_settings") { onDismiss(); onOpenSettings() })
                }
            }

            tools.chunked(3).forEach { rowTools ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTools.forEach { tool ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                                    tool.onClick()
                                }
                                .testTag(tool.tag)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = tool.icon,
                                            contentDescription = tool.label,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - rowTools.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Nafl Windows quick summary inside Toolkit
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Makruh / Prohibited Nafl Windows Today",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    solarHorizon.windows.forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = w.type.shortTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${w.startFormatted} – ${w.endFormatted}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (favoriteMasjids.isNotEmpty()) {
                HorizontalDivider(color = borderColor)
                Text(
                    text = "PINNED MASJIDS (${favoriteMasjids.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                favoriteMasjids.forEach { fav ->
                    val next = fav.prayerSchedule.nextPrayer
                    val iqamah = next?.let { iqamahByMasjid[fav.id]?.get(it.name) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                onDismiss()
                                onSelectFavoriteMasjid(fav)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = fav.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = GeoFormatters.formatDistance(fav.distanceMeters),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (next != null) {
                                Text(
                                    text = "${next.name.displayName} ${iqamah ?: next.formattedTime}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private data class ToolEntry(
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val onClick: () -> Unit
)
