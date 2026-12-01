package com.example

import com.example.audio.AppSoundEffects
import com.example.audio.SoundEffectType
import com.example.data.MasjidRepository
import com.example.data.OverpassElement
import com.example.data.PhotonFeature
import com.example.data.PhotonGeometry
import com.example.data.PhotonProperties
import com.example.data.QuranAudioPlayer
import com.example.domain.AsrMadhab
import com.example.domain.CalculationMethod
import com.example.domain.LatLngPoint
import com.example.domain.OfflineDownloadEstimator
import com.example.domain.OfflineDownloadSelection
import com.example.domain.OfflineLibraryStatus
import com.example.domain.QuranReciterOption
import com.example.domain.QuranTajwidEngine
import com.example.domain.QuranTranslationOption
import com.example.offline.OfflineDownloadController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureAndBugFixTest {

    @Test
    fun overpassAndPhotonParsersStrictlyEnforceRadiusAndDeduplicateNearby() {
        val center = LatLngPoint(37.7749, -122.4194)
        // ~600m north (inside 5 km)
        val localLat = 37.7803
        val localLon = -122.4194
        // ~18 km away (outside 5 km)
        val farLat = 37.9370
        val farLon = -122.4194

        val elements = listOf(
            OverpassElement(
                type = "node",
                id = 101L,
                lat = localLat,
                lon = localLon,
                tags = mapOf("name" to "Masjid Al-Noor", "amenity" to "place_of_worship", "religion" to "muslim")
            ),
            OverpassElement(
                type = "way",
                id = 102L,
                lat = localLat + 0.00005, // ~5.5m away duplicate
                lon = localLon,
                tags = mapOf("name" to "Masjid Al-Noor")
            ),
            OverpassElement(
                type = "node",
                id = 999L,
                lat = farLat,
                lon = farLon,
                tags = mapOf("name" to "Far Away Mosque")
            )
        )

        val parsed = MasjidRepository.parseAndDeduplicateOverpassElements(
            elements = elements,
            referenceForDistance = center,
            nowMillis = 1_700_000_000_000L,
            method = CalculationMethod.ISNA,
            madhab = AsrMadhab.STANDARD,
            centerForFilter = center,
            maxRadiusMeters = 5_000.0
        )

        assertEquals(1, parsed.size)
        assertEquals("Masjid Al-Noor", parsed.first().name)
        assertTrue(parsed.first().distanceMeters < 1_000.0)

        val photonFeatures = listOf(
            PhotonFeature(
                geometry = PhotonGeometry(coordinates = listOf(localLon, localLat)),
                properties = PhotonProperties(
                    osmType = "N",
                    osmId = 55L,
                    name = "Masjid Darussalam",
                    osmValue = "place_of_worship"
                )
            ),
            PhotonFeature(
                geometry = PhotonGeometry(coordinates = listOf(farLon, farLat)),
                properties = PhotonProperties(
                    osmType = "N",
                    osmId = 77L,
                    name = "Far Away Islamic Center",
                    osmValue = "place_of_worship"
                )
            )
        )

        val photonMasjids = MasjidRepository.parsePhotonFeatures(
            features = photonFeatures,
            center = center,
            referenceForDistance = center,
            maxRadiusMeters = 5_000.0,
            nowMillis = 1_700_000_000_000L,
            method = CalculationMethod.ISNA,
            madhab = AsrMadhab.STANDARD
        )

        assertEquals(1, photonMasjids.size)
        assertEquals("Masjid Darussalam", photonMasjids.first().name)
    }

    @Test
    fun offlineWeightedProgressComputesSmoothBoundedFractions() {
        val total = 100.0
        val f0 = OfflineDownloadController.computeWeightedFraction(0.0, 20.0, 0f, total)
        val fMid = OfflineDownloadController.computeWeightedFraction(0.0, 20.0, 0.5f, total)
        val fStep2 = OfflineDownloadController.computeWeightedFraction(20.0, 80.0, 0.5f, total)
        val fEnd = OfflineDownloadController.computeWeightedFraction(20.0, 80.0, 1.5f, total)

        assertEquals(0f, f0, 0.0001f)
        assertEquals(0.10f, fMid, 0.0001f)
        assertEquals(0.60f, fStep2, 0.0001f)
        assertEquals(1.0f, fEnd, 0.0001f)
        assertEquals(0f, OfflineDownloadController.computeWeightedFraction(0.0, 0.0, 0.5f, 0.0), 0.0001f)
    }

    @Test
    fun audioCandidateUrlsProvideMultiBitrateAndEveryAyahMirrorsForAllReciters() {
        assertEquals(17, QuranReciterOption.entries.size)
        assertTrue(OfflineDownloadSelection().selectedReciterIds.isEmpty())
        assertEquals(17, OfflineDownloadSelection.allIncludingAudio().selectedReciterIds.size)

        QuranReciterOption.entries.forEach { reciter ->
            val urls = QuranAudioPlayer.buildCandidateAudioUrls(reciter, surahNumber = 1, ayahNumber = 1)
            assertTrue(
                "Expected EveryAyah mirror for ${reciter.id}",
                urls.any { it.contains("everyayah.com") && it.endsWith("001001.mp3") }
            )
            if (reciter.islamicNetworkEdition != null) {
                assertTrue("Expected >= 4 audio mirror URLs for ${reciter.id}", urls.size >= 4)
                assertTrue(urls.any { it.contains("cdn.islamic.network") })
            } else {
                assertTrue("Expected >= 1 mirror URL for ${reciter.id}", urls.isNotEmpty())
            }
        }

        val alafasyUrls = QuranAudioPlayer.buildCandidateAudioUrls(
            QuranReciterOption.MISHARY_ALAFASY,
            surahNumber = 2,
            ayahNumber = 255
        )
        assertTrue(alafasyUrls.any { it.contains("Alafasy_64kbps/002255.mp3") })
        assertTrue(alafasyUrls.any { it.contains("/128/ar.alafasy/") })
    }

    @Test
    fun soundEffectSynthesizerProducesNonEmptyPcmForAllEffectTypes() {
        SoundEffectType.entries.forEach { type ->
            val samples = AppSoundEffects.synthesizePcm(type)
            assertTrue("Expected non-empty PCM buffer for $type", samples.isNotEmpty())
            assertTrue("Expected non-silent waveform for $type", samples.any { it != 0.toShort() })
        }
    }

    @Test
    fun urduTranslationsRegisteredWithRtlAndFallbacksAndIncludedInOfflineTotals() {
        val urduOptions = QuranTranslationOption.entries.filter { it.languageBadge == "UR" }
        assertEquals(3, urduOptions.size)
        urduOptions.forEach { option ->
            assertTrue("${option.name} must be RTL", option.isRtl)
            assertFalse("${option.name} must have alQuranCloudEdition fallback", option.alQuranCloudEdition.isNullOrBlank())
            assertEquals(option, QuranTranslationOption.fromId(option.editionId))
        }

        val englishOptions = QuranTranslationOption.entries.filter { it.languageBadge == "EN" }
        assertEquals(6, englishOptions.size)
        englishOptions.forEach { assertFalse(it.isRtl) }

        val defaultStatus = OfflineLibraryStatus()
        assertEquals(9, defaultStatus.totalQuranEditionsCount)
        assertTrue(OfflineDownloadEstimator.remainingQuranTextMb(defaultStatus) > 15.0)
    }

    @Test
    fun continuousMushafTokenizationPreservesWordOffsetsAcrossVerses() {
        val verse1 = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        val verse2 = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"
        val t1 = QuranTajwidEngine.tokenizeArabicWords(verse1)
        val t2 = QuranTajwidEngine.tokenizeArabicWords(verse2)
        assertEquals(4, t1.size)
        assertEquals(4, t2.size)
        t1.forEach { token ->
            assertEquals(token.surfaceWord, verse1.substring(token.startOffset, token.endOffset))
        }
        val firstAnalysis = QuranTajwidEngine.analyzeArabicWordOffline(t1.first().surfaceWord, t1.first().wordIndex)
        assertNotNull(firstAnalysis.rootLetters)
    }

    @Test
    fun hifzRepeatAndRangeLoopStepResolutionBehavesDeterministically() {
        // Per-ayah repeat 3x: stays on ayah 2 for counts 0 -> 1 -> 2, then advances on completed == 3
        val step1 = com.example.audio.QuranPlaybackController.resolveNextAyahStep(
            currentAyah = 2,
            surahAyahCount = 7,
            ayahRepeatTarget = 3,
            currentAyahRepeatDone = 0,
            loopRangeStartAyah = null,
            loopRangeEndAyah = null,
            autoAdvanceAyah = true
        )
        assertEquals(2, step1.nextAyah)
        assertTrue(step1.isRepeatingSameAyah)
        assertEquals(1, step1.nextRepeatDone)

        val step2 = com.example.audio.QuranPlaybackController.resolveNextAyahStep(
            currentAyah = 2,
            surahAyahCount = 7,
            ayahRepeatTarget = 3,
            currentAyahRepeatDone = 1,
            loopRangeStartAyah = null,
            loopRangeEndAyah = null,
            autoAdvanceAyah = true
        )
        assertEquals(2, step2.nextAyah)
        assertTrue(step2.isRepeatingSameAyah)
        assertEquals(2, step2.nextRepeatDone)

        val step3 = com.example.audio.QuranPlaybackController.resolveNextAyahStep(
            currentAyah = 2,
            surahAyahCount = 7,
            ayahRepeatTarget = 3,
            currentAyahRepeatDone = 2,
            loopRangeStartAyah = null,
            loopRangeEndAyah = null,
            autoAdvanceAyah = true
        )
        assertEquals(3, step3.nextAyah)
        assertFalse(step3.isRepeatingSameAyah)
        assertEquals(0, step3.nextRepeatDone)

        // Infinite repeat (0) always stays on currentAyah
        val infStep = com.example.audio.QuranPlaybackController.resolveNextAyahStep(
            currentAyah = 4,
            surahAyahCount = 7,
            ayahRepeatTarget = 0,
            currentAyahRepeatDone = 12,
            loopRangeStartAyah = 2,
            loopRangeEndAyah = 5,
            autoAdvanceAyah = true
        )
        assertEquals(4, infStep.nextAyah)
        assertTrue(infStep.isRepeatingSameAyah)

        // A-B range loop [2..5] advances 2->3->4->5->2 and jumps into 2 from outside
        val rangeMid = com.example.audio.QuranPlaybackController.resolveNextAyahStep(
            currentAyah = 3,
            surahAyahCount = 7,
            ayahRepeatTarget = 1,
            currentAyahRepeatDone = 0,
            loopRangeStartAyah = 2,
            loopRangeEndAyah = 5,
            autoAdvanceAyah = false
        )
        assertEquals(4, rangeMid.nextAyah)

        val rangeWrap = com.example.audio.QuranPlaybackController.resolveNextAyahStep(
            currentAyah = 5,
            surahAyahCount = 7,
            ayahRepeatTarget = 1,
            currentAyahRepeatDone = 0,
            loopRangeStartAyah = 2,
            loopRangeEndAyah = 5,
            autoAdvanceAyah = true
        )
        assertEquals(2, rangeWrap.nextAyah)

        val rangeEnter = com.example.audio.QuranPlaybackController.resolveNextAyahStep(
            currentAyah = 1,
            surahAyahCount = 7,
            ayahRepeatTarget = 1,
            currentAyahRepeatDone = 0,
            loopRangeStartAyah = 2,
            loopRangeEndAyah = 5,
            autoAdvanceAyah = true
        )
        assertEquals(2, rangeEnter.nextAyah)
    }

    @Test
    fun topicsCatalogHasEightLifeSituationsAndSupportsSearch() {
        val topics = com.example.domain.TopicsCatalog.topics
        assertEquals(8, topics.size)
        assertTrue(topics.all { it.verses.isNotEmpty() && it.hadiths.isNotEmpty() })

        val anxietyMatches = com.example.domain.TopicsCatalog.searchTopics("anxiety")
        assertTrue(anxietyMatches.any { it.id == "peace_anxiety" })

        val rizqMatches = com.example.domain.TopicsCatalog.searchTopics("rizq")
        assertTrue(rizqMatches.any { it.id == "rizq_provision" })
    }

    @Test
    fun resolvePrayerHeroMoodProducesDistinctPhaseMoods() {
        val fajrMood = com.example.ui.components.resolvePrayerHeroMood("Fajr", isToday = true)
        val maghribMood = com.example.ui.components.resolvePrayerHeroMood("Maghrib", isToday = true)
        val previewMood = com.example.ui.components.resolvePrayerHeroMood("Fajr", isToday = false)

        assertTrue(fajrMood.gradientColors.size >= 2)
        assertTrue(maghribMood.gradientColors.size >= 2)
        assertFalse(fajrMood.phaseLabel == maghribMood.phaseLabel)
        assertFalse(fajrMood.gradientColors == maghribMood.gradientColors)
        assertEquals("SCHEDULE PREVIEW", previewMood.phaseLabel)
    }

    @Test
    fun overpassPrimaryQueryUsesFastIndexedTagsWithoutRegex() {
        val center = LatLngPoint(24.7136, 46.6753)
        val primaryQuery = MasjidRepository.buildOverpassQuery(center, radiusMeters = 5_000)

        assertTrue(primaryQuery.contains("[timeout:6]"))
        assertTrue(primaryQuery.contains("\"amenity\"=\"place_of_worship\""))
        assertTrue(primaryQuery.contains("\"religion\"=\"muslim\""))
        assertTrue(primaryQuery.contains("\"building\"=\"mosque\""))
        assertFalse(
            "Primary Overpass query must avoid slow unindexed regex filters",
            primaryQuery.contains("\"name\"~")
        )

        val fallbackQuery = MasjidRepository.buildOverpassNameFallbackQuery(center, radiusMeters = 5_000)
        assertTrue(fallbackQuery.contains("\"name\"~"))
    }

    @Test
    fun hadithCatalogContainsAll21BooksWithVerifiedRepositoryPaths() {
        val books = com.example.domain.HadithCatalog.top21Books
        assertEquals(21, books.size)
        assertEquals(21, books.map { it.id }.distinct().size)
        assertEquals((1..21).toList(), books.map { it.rank })

        val byId = books.associateBy { it.id }
        assertEquals("the_9_books/ahmed", byId["ahmad"]?.ahmedBasetPath)
        assertEquals("other_books/riyad_assalihin", byId["riyadussalihin"]?.ahmedBasetPath)
        assertEquals("other_books/mishkat_almasabih", byId["mishkat"]?.ahmedBasetPath)
        assertEquals("other_books/bulugh_almaram", byId["bulughulmaram"]?.ahmedBasetPath)
        assertEquals("other_books/aladab_almufrad", byId["adabulmufrad"]?.ahmedBasetPath)
        assertEquals("other_books/shamail_muhammadiyah", byId["shamail"]?.ahmedBasetPath)
    }

    @Test
    fun automaticJumuahWindowTransitionsFromThursdayMaghribThroughFriday() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 3, 15, 0, 0) // Thursday 15:00
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val thursAfternoon = cal.timeInMillis
        val thursMaghrib = thursAfternoon + 2 * 3_600_000L // Thursday 17:00

        val beforeMaghrib = com.example.domain.IslamicCalendar.resolveJumuahWindowStatus(
            nowMillis = thursAfternoon,
            todayMaghribMillis = thursMaghrib
        )
        assertFalse(beforeMaghrib.isActive)
        assertEquals(com.example.domain.JumuahWindowPhase.NOT_JUMUAH, beforeMaghrib.phase)

        val afterMaghrib = com.example.domain.IslamicCalendar.resolveJumuahWindowStatus(
            nowMillis = thursMaghrib + 60_000L,
            todayMaghribMillis = thursMaghrib
        )
        assertTrue(afterMaghrib.isActive)
        assertEquals(com.example.domain.JumuahWindowPhase.THURSDAY_NIGHT_KAHF, afterMaghrib.phase)
        assertEquals("2026-12-04", afterMaghrib.weekKey)

        cal.set(2026, java.util.Calendar.DECEMBER, 4, 11, 0, 0) // Friday 11:00
        val friMorning = cal.timeInMillis
        val friAsr = friMorning + 4 * 3_600_000L // Friday 15:00
        val friMaghrib = friMorning + 6 * 3_600_000L // Friday 17:00

        val morningStatus = com.example.domain.IslamicCalendar.resolveJumuahWindowStatus(
            nowMillis = friMorning,
            todayMaghribMillis = friMaghrib,
            todayAsrMillis = friAsr
        )
        assertTrue(morningStatus.isActive)
        assertEquals(com.example.domain.JumuahWindowPhase.FRIDAY_PRE_KHUTBAH, morningStatus.phase)
        assertEquals("2026-12-04", morningStatus.weekKey)

        val acceptanceHour = com.example.domain.IslamicCalendar.resolveJumuahWindowStatus(
            nowMillis = friAsr + 1_800_000L, // Friday 15:30
            todayMaghribMillis = friMaghrib,
            todayAsrMillis = friAsr
        )
        assertTrue(acceptanceHour.isActive)
        assertEquals(com.example.domain.JumuahWindowPhase.FRIDAY_ASR_TO_MAGHRIB, acceptanceHour.phase)

        cal.set(2026, java.util.Calendar.DECEMBER, 5, 10, 0, 0) // Saturday 10:00
        val saturday = com.example.domain.IslamicCalendar.resolveJumuahWindowStatus(
            nowMillis = cal.timeInMillis
        )
        assertFalse(saturday.isActive)
    }

    @Test
    fun androidAutoMediaBrowseAndVoiceSearchWorkCorrectly() {
        val rootTabs = com.example.car.QuranCarBrowseHelper.rootTabs()
        assertEquals(4, rootTabs.size)
        assertTrue(rootTabs.all { it.isBrowsable && !it.isPlayable })

        val jumuahQuick = com.example.car.QuranCarBrowseHelper.childrenFor(
            parentId = com.example.car.QuranCarBrowseHelper.TAB_QUICK_PLAY,
            lastReadSurah = 1,
            lastReadAyah = 1,
            activeReciter = QuranReciterOption.MISHARY_ALAFASY,
            bookmarks = emptyList(),
            isJumuahWindow = true
        )
        assertTrue(jumuahQuick.any { it.mediaId == "play_ayah:18:1" && it.title.contains("Jumu'ah") })

        val surahCmd = com.example.car.QuranCarBrowseHelper.resolveVoiceSearch("Play Surah Al-Kahf")
        assertEquals(com.example.car.CarPlayCommand.PlayAyah(18, 1), surahCmd)

        val juzCmd = com.example.car.QuranCarBrowseHelper.resolveVoiceSearch("Juz 30")
        assertEquals(com.example.car.CarPlayCommand.PlayAyah(78, 1), juzCmd)

        val kursiCmd = com.example.car.QuranCarBrowseHelper.resolveVoiceSearch("Ayat al-Kursi")
        assertEquals(com.example.car.CarPlayCommand.PlayAyah(2, 255), kursiCmd)

        val reciterCmd = com.example.car.QuranCarBrowseHelper.resolveVoiceSearch("Sudais")
        assertEquals(com.example.car.CarPlayCommand.SelectReciter(QuranReciterOption.ABDURRAHMAN_SUDAIS), reciterCmd)
    }
}


