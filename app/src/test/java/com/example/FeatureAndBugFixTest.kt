package com.example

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
        QuranReciterOption.entries.forEach { reciter ->
            val urls = QuranAudioPlayer.buildCandidateAudioUrls(reciter, surahNumber = 1, ayahNumber = 1)
            assertTrue("Expected >= 4 audio mirror URLs for ${reciter.id}", urls.size >= 4)
            assertTrue(urls.any { it.contains("cdn.islamic.network") })
            assertTrue(urls.any { it.contains("everyayah.com") && it.endsWith("001001.mp3") })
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
}
