package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AppSoundEffects
import com.example.audio.SoundEffectType
import com.example.data.HadithRepository
import com.example.data.QuranRepository
import com.example.domain.DuaSituationCategory
import com.example.domain.GlobalSearchResults
import com.example.domain.HadithEntry
import com.example.domain.IslamicGuidesCatalog
import com.example.domain.QuranTranslationOption
import com.example.domain.SurahCatalog
import com.example.domain.TopicSituation
import com.example.domain.TopicsCatalog
import com.example.sharing.ShareCardPayload
import com.example.ui.buildHadithSharePayload
import com.example.ui.theme.LocalReadingTypography
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicsAndSearchSheet(
    initialQuery: String = "",
    selectedTranslation: QuranTranslationOption,
    onOpenSurahAyah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenDuasCategory: (DuaSituationCategory?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val launchShareCard = LocalShareCardLauncher.current
    val reading = LocalReadingTypography.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val quranRepo = remember(context) { QuranRepository(context.applicationContext) }
    val hadithRepo = remember(context) { HadithRepository(context.applicationContext) }

    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedTopic by remember { mutableStateOf<TopicSituation?>(null) }
    var searchResults by remember { mutableStateOf(GlobalSearchResults()) }

    LaunchedEffect(query, selectedTranslation) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            searchResults = GlobalSearchResults()
            return@LaunchedEffect
        }
        val matchingSurahs = SurahCatalog.surahs.filter { s ->
            s.nameEnglish.contains(trimmed, ignoreCase = true) ||
                s.nameMeaning.contains(trimmed, ignoreCase = true) ||
                s.nameArabic.contains(trimmed) ||
                s.number.toString() == trimmed
        }.take(6)
        val matchingDuas = IslamicGuidesCatalog.situationalDuas.filter { dua ->
            dua.title.contains(trimmed, ignoreCase = true) ||
                dua.translation.contains(trimmed, ignoreCase = true) ||
                dua.transliteration.contains(trimmed, ignoreCase = true) ||
                dua.arabic.contains(trimmed)
        }.take(6)
        val matchingTopics = TopicsCatalog.searchTopics(trimmed)

        searchResults = GlobalSearchResults(
            query = trimmed,
            surahs = matchingSurahs,
            duas = matchingDuas,
            topics = matchingTopics,
            isSearchingDeep = trimmed.length >= 2
        )

        if (trimmed.length >= 2) {
            delay(180L)
            val verseHits = runCatching {
                quranRepo.searchOfflineVerses(trimmed, selectedTranslation).take(8)
            }.getOrDefault(emptyList())
            val hadithHits = runCatching {
                hadithRepo.searchOfflineCachedBooks(trimmed, limit = 8)
            }.getOrDefault(emptyList())
            searchResults = searchResults.copy(
                quranVerses = verseHits,
                hadiths = hadithHits,
                isSearchingDeep = false
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                    if (selectedTopic != null) {
                        IconButton(
                            onClick = {
                                AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                selectedTopic = null
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to topics"
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = selectedTopic?.title ?: "Search & Life Topics",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedTopic?.subtitle
                                ?: "Unified search across Surahs, Verses, Hadiths, Duas & Themes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (selectedTopic == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Surahs, verses, Hadiths, Duas, patience…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_unified_search_input")
                )
            }

            val activeTopic = selectedTopic
            if (activeTopic != null) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeTopic.arabicTitle,
                                        fontFamily = reading.arabicFontFamily,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = activeTopic.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                                        onOpenDuasCategory(activeTopic.relatedDuaCategory)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Open Duas")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "QUR'AN GUIDANCE",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    items(activeTopic.verses, key = { "${it.surahNumber}_${it.ayahNumber}" }) { v ->
                        val surah = SurahCatalog.byNumber(v.surahNumber)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                    onOpenSurahAyah(v.surahNumber, v.ayahNumber)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${surah.nameEnglish} (${v.surahNumber}:${v.ayahNumber})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = {
                                            launchShareCard(
                                                ShareCardPayload(
                                                    categoryBadge = activeTopic.title,
                                                    title = "${surah.nameEnglish} (${v.surahNumber}:${v.ayahNumber})",
                                                    arabicText = v.arabicText,
                                                    bodyText = v.englishText,
                                                    footerAttribution = "The Noble Qur'an · ${v.surahNumber}:${v.ayahNumber}",
                                                    plainShareText = "${v.arabicText}\n\n${v.englishText}\n— Surah ${surah.nameEnglish} (${v.surahNumber}:${v.ayahNumber})"
                                                )
                                            )
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "Share verse",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = v.arabicText,
                                    fontFamily = reading.arabicFontFamily,
                                    fontSize = 22.sp,
                                    lineHeight = 36.sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = v.englishText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = v.reflectionNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "PROPHETIC NARRATIONS",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    items(activeTopic.hadiths, key = { it.id }) { hadith ->
                        TopicHadithCard(
                            hadith = hadith,
                            onShare = { launchShareCard(buildHadithSharePayload(hadith)) }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            } else if (query.isBlank()) {
                // Browse 8 Life Situations Grid
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    item {
                        Text(
                            text = "BROWSE BY LIFE SITUATION",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val pairs = TopicsCatalog.topics.chunked(2)
                    items(pairs) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { topic ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                            selectedTopic = topic
                                        }
                                        .testTag("topic_card_${topic.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = topic.arabicTitle,
                                            fontFamily = reading.arabicFontFamily,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = topic.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = topic.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            } else {
                // Global Search Results
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (searchResults.topics.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                searchResults.topics.forEach { topic ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                            selectedTopic = topic
                                        },
                                        label = { Text(topic.title) }
                                    )
                                }
                            }
                        }
                    }

                    if (searchResults.surahs.isNotEmpty()) {
                        item {
                            Text(
                                text = "SURAHS",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(searchResults.surahs, key = { "surah_${it.number}" }) { surah ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                        onOpenSurahAyah(surah.number, 1)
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
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "${surah.number}. ${surah.nameEnglish}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${surah.nameMeaning} · ${surah.ayahCount} ayahs",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = surah.nameArabic,
                                        fontFamily = reading.arabicFontFamily,
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (searchResults.quranVerses.isNotEmpty()) {
                        item {
                            Text(
                                text = "QUR'AN VERSES",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(searchResults.quranVerses, key = { "qv_${it.chapter}_${it.verse}" }) { hit ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                        onOpenSurahAyah(hit.chapter, hit.verse)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${hit.surahName} (${hit.chapter}:${hit.verse})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = hit.englishText,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (searchResults.duas.isNotEmpty()) {
                        item {
                            Text(
                                text = "SUNNAH DUAS",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(searchResults.duas, key = { "dua_${it.id}" }) { dua ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                                        onOpenDuasCategory(dua.category)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VolunteerActivism,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dua.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = dua.translation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (searchResults.hadiths.isNotEmpty()) {
                        item {
                            Text(
                                text = "OFFLINE HADITHS",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(searchResults.hadiths, key = { "hh_${it.entry.id}" }) { hit ->
                            TopicHadithCard(
                                hadith = hit.entry,
                                onShare = { launchShareCard(buildHadithSharePayload(hit.entry)) }
                            )
                        }
                    }

                    if (searchResults.isEmpty && !searchResults.isSearchingDeep) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No matches for \"$query\"",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Tip: Download offline Qur'an & Hadith packs to search full verse and narration text offline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TopicHadithCard(
    hadith: HadithEntry,
    onShare: () -> Unit
) {
    val reading = LocalReadingTypography.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${hadith.bookTitle} · ${hadith.numberLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share Hadith",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (hadith.arabicText.isNotBlank()) {
                Text(
                    text = hadith.arabicText,
                    fontFamily = reading.arabicFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 34.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (hadith.narrator.isNotBlank()) {
                Text(
                    text = hadith.narrator,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = hadith.englishText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            Text(
                text = hadith.reference.ifBlank { hadith.bookTitle },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
