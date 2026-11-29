package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalAndPrivacySheet(
    highContrastLargePrint: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val borderAlpha = if (highContrastLargePrint) 0.9f else 0.55f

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
                .padding(bottom = 28.dp)
                .testTag("legal_and_privacy_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Privacy, Legal & Attributions",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Masjid Map v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Privacy Policy & Data Safety Disclosure
            LegalCard(
                icon = Icons.Filled.PrivacyTip,
                title = "Privacy Policy & Data Safety",
                borderAlpha = borderAlpha
            ) {
                LegalBullet(
                    heading = "100% On-Device Personal Records",
                    body = "Your saved masjids, custom Iqamah/Jumu'ah schedules, prayer logs, Qada counters, Tasbeeh totals, bookmarks, and preferences stay locally on your device. This app operates no user accounts and no developer-hosted cloud database."
                )
                LegalBullet(
                    heading = "Zero Ads, Analytics, or Tracking",
                    body = "Masjid Map contains no advertising SDKs, no behavioral analytics, no crash-telemetry trackers, and does not sell or share personal data with data brokers."
                )
                LegalBullet(
                    heading = "HTTPS Requests When Online Features Are Used",
                    body = "• Nearby Masjids, Search & Routing: Sends transient search text or map coordinates over HTTPS to OpenStreetMap (Overpass, Nominatim, Mapnik Tiles), Photon (Komoot), and OSRM solely to retrieve public masjid listings, street names, and routes.\n" +
                        "• Offline Qur'an, Tafsir, Hadith & Adhan Packs: Downloads public Islamic texts and audio streams over HTTPS from AlQuran.cloud (Islamic Network), EveryAyah, fawazahmed0 datasets, and IslamCan directly into app-private storage."
                )
                LegalBullet(
                    heading = "Permissions & Optional Controls",
                    body = "• Location (Fine / Coarse): Optional; used only when granted to find nearby masjids, compute Qibla direction, calculate local prayer times, and run active foreground masjid arrival checks. You may deny location and search cities manually.\n" +
                        "• Notifications & Boot Receiver: Optional; schedules local Salah, Fajr wake-up, Suhoor, Tahajjud, and leave-for-masjid reminders and lock-screen Qur'an media controls.\n" +
                        "• Do Not Disturb Access: Optional and off by default; opens Android Settings only if you explicitly enable auto-silence during prayer."
                )

                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, "Unable to open App Settings.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_app_permissions_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Manage Android App Permissions")
                }
            }

            // 2. Open-Source & Dataset Attributions
            LegalCard(
                icon = Icons.Filled.Map,
                title = "OpenStreetMap & Open-Source Credits",
                borderAlpha = borderAlpha
            ) {
                LegalBullet(
                    heading = "Map Data & Tiles (ODbL)",
                    body = "Map tiles, geocoding, and masjid POI records © OpenStreetMap contributors, licensed under the Open Data Commons Open Database License (ODbL). Powered by osmdroid (Apache 2.0), Overpass API, Nominatim, Photon by Komoot, and OSRM (BSD-2-Clause)."
                )
                LegalBullet(
                    heading = "Qur'an, Tafsir, Hadith & Audio Sources",
                    body = "• Qur'an Arabic script, translations & recitations: Tanzil / AlQuran.cloud (Islamic Network CDN) and EveryAyah.com.\n" +
                        "• Tafsir & Hadith collections: fawazahmed0 Hadith & Tafsir open JSON editions and authenticated classical collections.\n" +
                        "• Adhan audio: IslamCan public Adhan recordings."
                )
                LegalBullet(
                    heading = "Fonts & Android Libraries",
                    body = "Arabic and reading typefaces (Amiri, Scheherazade New, Lateef, Noto Naskh Arabic, Plus Jakarta Sans, Lora, Nunito) are bundled under the SIL Open Font License (OFL 1.1). Built with Jetpack Compose, Material 3, AndroidX Glance, Retrofit, OkHttp, and Moshi (Apache 2.0)."
                )

                FilledTonalButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, "https://www.openstreetmap.org/copyright".toUri())
                            )
                        }.onFailure {
                            Toast.makeText(context, "No browser app found.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_osm_copyright_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View OpenStreetMap License (ODbL)")
                }
            }

            // 3. Disclaimers
            LegalCard(
                icon = Icons.Filled.Gavel,
                title = "Prayer Calculation & Safety Disclaimers",
                borderAlpha = borderAlpha
            ) {
                LegalBullet(
                    heading = "Salah Times, Qibla & Hijri Dates",
                    body = "Prayer schedules and Qibla bearings are computed mathematically from astronomical formulas, and Hijri dates rely on Umm al-Qura / tabular calendar calculations. Local moonsighting committees or a masjid's published Iqamah schedule may differ slightly; please verify locally for time-sensitive observances."
                )
                LegalBullet(
                    heading = "Road & Travel Safety",
                    body = "Route paths and travel ETAs are estimates based on OpenStreetMap road data. Always obey traffic laws, pedestrian crossings, and local signage, and never operate the screen while driving."
                )
            }
        }
    }
}

@Composable
private fun LegalCard(
    icon: ImageVector,
    title: String,
    borderAlpha: Float,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = borderAlpha)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            content()
        }
    }
}

@Composable
private fun LegalBullet(
    heading: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
