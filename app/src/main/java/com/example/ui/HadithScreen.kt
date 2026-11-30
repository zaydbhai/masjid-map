package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.AppSoundEffects
import com.example.audio.SoundEffectType
import com.example.domain.HadithBookCategory
import com.example.domain.HadithBookInfo
import com.example.domain.HadithChapter
import com.example.domain.HadithEntry
import com.example.domain.HadithSearchHit
import com.example.ui.components.IslamicAmbientBackground
import com.example.ui.components.LocalShareCardLauncher
import com.example.ui.components.ShimmerSkeletonFeed
import com.example.ui.components.walkthroughTarget
import com.example.ui.theme.LocalReadingTypography

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HadithScreen(
    onOpenSettings: () -> Unit,
    onOpenAdhkar: () -> Unit,
    hadithViewModel: HadithViewModel = viewModel(),
    activeWalkthroughStepId: String? = null,
    modifier: Modifier = Modifier
) {
    val state by hadithViewModel.uiState.collectAsStateWithLifecycle()
    val reading = LocalReadingTypography.current
    val context = LocalContext.current
    val launchShareCard = LocalShareCardLauncher.current
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (reading.highContrastLargePrint) 0.9f else 0.5f
    )
    val cardSurface = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
    val bookmarkedIds = remember(state.bookmarkedHadiths) {
        state.bookmarkedHadiths.map { it.id }.toSet()
    }

    BackHandler(enabled = state.selectedBook != null) {
        hadithViewModel.navigateBackInsideHadith()
    }

    IslamicAmbientBackground(modifier = modifier) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        val selectedBook = state.selectedBook
        val selectedChapter = state.selectedChapter

        if (selectedBook == null) {
            val hadithListState = rememberLazyListState()
            val adhkarRequester = remember { BringIntoViewRequester() }
            val savedRequester = remember { BringIntoViewRequester() }
            val categoriesRequester = remember { BringIntoViewRequester() }

            LaunchedEffect(activeWalkthroughStepId) {
                when (activeWalkthroughStepId) {
                    "hadith_book_search_input", "hadith_essential_pack_button", "hadith_first_book_card" -> {
                        if (state.books.isNotEmpty()) {
                            hadithListState.animateScrollToItem(0)
                        }
                    }
                    "hadith_open_adhkar_chip" -> adhkarRequester.bringIntoView()
                    "hadith_saved_chip" -> savedRequester.bringIntoView()
                    "hadith_categories_group" -> categoriesRequester.bringIntoView()
                }
            }

            // Level 1: Top 21 Hadith Books Library
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hadith Library",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Top 21 Canonical & Classical Books",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(
                            onClick = { hadithViewModel.downloadEssentialHadithPack() },
                            enabled = !state.isDownloadingEssentialPack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .walkthroughTarget("hadith_essential_pack_button")
                                .testTag("hadith_essential_pack_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.isDownloadingEssentialPack) "Saving…" else "Save Pack")
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hadith_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Font settings"
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.bookSearchQuery,
                    onValueChange = hadithViewModel::onBookSearchChanged,
                    placeholder = { Text("Search 21 books or cached Hadiths…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.bookSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { hadithViewModel.onBookSearchChanged("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .walkthroughTarget("hadith_book_search_input")
                        .testTag("hadith_book_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            AppSoundEffects.play(context, SoundEffectType.SHEET_OPEN)
                            onOpenAdhkar()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.SelfImprovement,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Adhkar & Tasbeeh") },
                        modifier = Modifier
                            .bringIntoViewRequester(adhkarRequester)
                            .walkthroughTarget("hadith_open_adhkar_chip")
                            .testTag("hadith_open_adhkar_chip")
                    )
                    FilterChip(
                        selected = state.showSavedBookmarks,
                        onClick = {
                            AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                            hadithViewModel.toggleSavedBookmarksView()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Saved (${state.bookmarkedHadiths.size})") },
                        modifier = Modifier
                            .bringIntoViewRequester(savedRequester)
                            .walkthroughTarget("hadith_saved_chip")
                            .testTag("hadith_saved_chip")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .bringIntoViewRequester(categoriesRequester)
                            .walkthroughTarget("hadith_categories_group")
                    ) {
                        HadithBookCategory.entries.forEach { category ->
                            FilterChip(
                                selected = !state.showSavedBookmarks && category == state.selectedCategory,
                                onClick = {
                                    AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                    hadithViewModel.selectCategory(category)
                                },
                                label = { Text(category.displayName) },
                                modifier = Modifier.testTag("hadith_cat_${category.name}")
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = hadithListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("hadith_books_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.showSavedBookmarks) {
                    if (state.bookmarkedHadiths.isEmpty()) {
                        item(key = "empty_hadith_bookmarks") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = cardSurface,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                Text(
                                    text = "No saved Hadiths yet. Tap the bookmark icon on any Hadith to keep it here offline.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(state.bookmarkedHadiths, key = { "saved_${it.id}" }) { saved ->
                            HadithNarrationCard(
                                hadith = saved,
                                isBookmarked = true,
                                borderColor = borderColor,
                                onToggleBookmark = {
                                    AppSoundEffects.play(context, SoundEffectType.BOOKMARK_SAVE)
                                    hadithViewModel.toggleBookmark(saved)
                                },
                                onShare = { launchShareCard(buildHadithSharePayload(saved)) }
                            )
                        }
                    }
                } else {
                    if (state.globalSearchHits.isNotEmpty() || state.isSearchingBooks) {
                        item(key = "hadith_search_hits_header") {
                            Text(
                                text = if (state.isSearchingBooks) {
                                    "Searching offline Hadith cache…"
                                } else {
                                    "Offline Hadith Matches (${state.globalSearchHits.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(state.globalSearchHits, key = { "hit_${it.bookId}_${it.entry.id}" }) { hit ->
                            HadithSearchHitCard(
                                hit = hit,
                                borderColor = borderColor,
                                onClick = { hadithViewModel.openSearchHit(hit) }
                            )
                        }
                    }

                    itemsIndexed(state.books, key = { _, book -> book.id }) { index, book ->
                        HadithBookCard(
                            book = book,
                            isOfflineReady = state.offlineReadyBookIds.contains(book.id),
                            isDownloading = state.downloadingBookId == book.id,
                            borderColor = borderColor,
                            arabicFontFamily = reading.arabicFontFamily,
                            onDownloadOffline = { hadithViewModel.downloadBookOffline(book) },
                            onClick = {
                                AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                hadithViewModel.openBook(book)
                            },
                            modifier = if (index == 0) Modifier.walkthroughTarget("hadith_first_book_card") else Modifier
                        )
                    }
                }
            }
        } else {
            // Top Bar for Chapters / Hadiths
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { hadithViewModel.navigateBackInsideHadith() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hadith_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedChapter?.titleEnglish ?: selectedBook.titleEnglish,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selectedChapter != null) selectedBook.titleEnglish else selectedBook.compiler,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = "Font settings")
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = borderColor)
                }
            }

            if (state.isLoadingChapters || state.isLoadingHadiths) {
                ShimmerSkeletonFeed(
                    count = 4,
                    cardHeight = 128.dp,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (state.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        FilledTonalButton(onClick = { hadithViewModel.navigateBackInsideHadith() }) {
                            Text("Go Back")
                        }
                    }
                }
            } else if (selectedChapter == null) {
                // Level 2: Chapters inside Selected Book
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("hadith_chapters_list"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.chapters, key = { it.id }) { chapter ->
                        HadithChapterCard(
                            chapter = chapter,
                            borderColor = borderColor,
                            arabicFontFamily = reading.arabicFontFamily,
                            onClick = {
                                AppSoundEffects.play(context, SoundEffectType.SOFT_TAP)
                                hadithViewModel.openChapter(chapter)
                            }
                        )
                    }
                }
            } else {
                // Level 3: Hadiths inside Selected Chapter
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = state.hadithSearchQuery,
                        onValueChange = hadithViewModel::onHadithSearchChanged,
                        placeholder = { Text("Filter narrations in this chapter…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.hadithSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { hadithViewModel.onHadithSearchChanged("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear filter")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    )

                    val query = state.hadithSearchQuery.trim()
                    val visibleHadiths = if (query.isEmpty()) {
                        state.hadiths
                    } else {
                        state.hadiths.filter {
                            it.englishText.contains(query, ignoreCase = true) ||
                                it.narrator.contains(query, ignoreCase = true) ||
                                it.arabicText.contains(query) ||
                                it.numberLabel.contains(query, ignoreCase = true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hadiths_reader_list"),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(visibleHadiths, key = { it.id }) { hadith ->
                            HadithNarrationCard(
                                hadith = hadith,
                                isBookmarked = bookmarkedIds.contains(hadith.id),
                                borderColor = borderColor,
                                onToggleBookmark = {
                                    AppSoundEffects.play(context, SoundEffectType.BOOKMARK_SAVE)
                                    hadithViewModel.toggleBookmark(hadith)
                                },
                                onShare = { launchShareCard(buildHadithSharePayload(hadith)) }
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun HadithSearchHitCard(
    hit: HadithSearchHit,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${hit.bookTitle} · ${hit.entry.numberLabel}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = hit.entry.englishText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HadithBookCard(
    book: HadithBookInfo,
    isOfflineReady: Boolean,
    isDownloading: Boolean,
    borderColor: Color,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onDownloadOffline: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("hadith_book_${book.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = book.rank.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column {
                        Text(
                            text = book.titleEnglish,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = book.compiler,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = book.titleArabic,
                    fontFamily = arabicFontFamily,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = book.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = book.category.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (isOfflineReady) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OfflinePin,
                                    contentDescription = "Available offline",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (!isOfflineReady) {
                    IconButton(
                        onClick = onDownloadOffline,
                        enabled = !isDownloading,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("download_hadith_${book.id}")
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CloudDownload,
                                contentDescription = "Save ${book.titleEnglish} for offline reading",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithChapterCard(
    chapter: HadithChapter,
    borderColor: Color,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("hadith_chapter_${chapter.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = chapter.numberLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = chapter.titleEnglish,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (chapter.titleArabic.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = chapter.titleArabic,
                    fontFamily = arabicFontFamily,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HadithNarrationCard(
    hadith: HadithEntry,
    isBookmarked: Boolean,
    borderColor: Color,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit
) {
    val reading = LocalReadingTypography.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_entry_${hadith.id}")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = hadith.numberLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    hadith.grade?.let { grade ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = grade,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Row {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("bookmark_hadith_${hadith.id}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove Hadith bookmark" else "Bookmark Hadith",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Hadith",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (hadith.arabicText.isNotBlank()) {
                Text(
                    text = hadith.arabicText,
                    fontFamily = reading.arabicFontFamily,
                    fontSize = (reading.arabicFontSizeSp * 0.9f).coerceAtLeast(20f).sp,
                    lineHeight = (reading.arabicFontSizeSp * 1.55f).sp,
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

            if (hadith.englishText.isNotBlank()) {
                Text(
                    text = hadith.englishText,
                    fontFamily = reading.englishFontFamily,
                    fontSize = reading.englishFontSizeSp.sp,
                    lineHeight = (reading.englishFontSizeSp * 1.5f).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (hadith.reference.isNotBlank()) {
                Text(
                    text = hadith.reference,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
