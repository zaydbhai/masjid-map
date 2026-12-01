package com.example

import com.example.domain.AsrMadhab
import com.example.domain.CalculationMethod
import com.example.domain.GeoFormatters
import com.example.domain.HadithCatalog
import com.example.domain.LatLngPoint
import com.example.domain.PrayerName
import com.example.domain.PrayerTimeCalculator
import com.example.domain.QuranTranslationOption
import com.example.domain.SurahCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerTimeCalculatorTest {

    @Test
    fun calculatesOrderedPrayerTimesForSanFrancisco() {
        val tz = TimeZone.getTimeZone("America/Los_Angeles")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = PrayerTimeCalculator.calculateSchedule(
            latitude = 37.7749,
            longitude = -122.4194,
            nowMillis = cal.timeInMillis,
            method = CalculationMethod.ISNA,
            madhab = AsrMadhab.STANDARD,
            timeZone = tz
        )

        assertEquals(6, schedule.entries.size)
        for (i in 0 until schedule.entries.lastIndex) {
            assertTrue(
                "Expected ${schedule.entries[i].name} before ${schedule.entries[i + 1].name}",
                schedule.entries[i].timeMillis < schedule.entries[i + 1].timeMillis
            )
        }
        assertEquals(PrayerName.DHUHR, schedule.nextPrayer?.name)
        assertEquals("Post-Sunrise (Duha)", schedule.currentPrayerLabel)
        assertTrue(schedule.millisUntilNext > 0L)
    }

    @Test
    fun hanafiAsrIsLaterThanStandardAsr() {
        val tz = TimeZone.getTimeZone("UTC")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JUNE, 21, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val standard = PrayerTimeCalculator.calculateSchedule(
            latitude = 51.5074,
            longitude = -0.1278,
            nowMillis = cal.timeInMillis,
            madhab = AsrMadhab.STANDARD,
            timeZone = tz
        )
        val hanafi = PrayerTimeCalculator.calculateSchedule(
            latitude = 51.5074,
            longitude = -0.1278,
            nowMillis = cal.timeInMillis,
            madhab = AsrMadhab.HANAFI,
            timeZone = tz
        )

        val stdAsr = standard.entries.first { it.name == PrayerName.ASR }.timeMillis
        val hanAsr = hanafi.entries.first { it.name == PrayerName.ASR }.timeMillis
        assertTrue("Hanafi Asr should be later than Standard Asr", hanAsr > stdAsr)
    }

    @Test
    fun qiblaBearingFromNewYorkPointsNortheast() {
        val nyc = LatLngPoint(40.7128, -74.0060)
        val bearing = PrayerTimeCalculator.qiblaBearingDegrees(nyc)
        assertTrue("Expected NYC Qibla bearing around 58 deg, got $bearing", bearing in 55.0..62.0)
        assertEquals("NE", PrayerTimeCalculator.compassCardinal(bearing))
    }

    @Test
    fun decodesStandardPolyline() {
        val encoded = "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        val points = GeoFormatters.decodePolyline(encoded)
        assertEquals(3, points.size)
        assertEquals(38.5, points[0].latitude, 0.001)
        assertEquals(-120.2, points[0].longitude, 0.001)
        assertEquals(40.7, points[1].latitude, 0.001)
        assertEquals(-120.95, points[1].longitude, 0.001)
    }

    @Test
    fun quranCatalogMatchesCanonical114SurahsAnd6236AyahsWithSahihDefault() {
        assertEquals(114, SurahCatalog.surahs.size)
        assertEquals(6236, SurahCatalog.surahs.sumOf { it.ayahCount })
        assertEquals(7, SurahCatalog.byNumber(1).ayahCount)
        assertEquals(286, SurahCatalog.byNumber(2).ayahCount)
        assertEquals(6, SurahCatalog.byNumber(114).ayahCount)
        assertEquals(QuranTranslationOption.SAHIH_INTERNATIONAL, QuranTranslationOption.entries.first())
    }

    @Test
    fun hadithCatalogContainsExact21UniqueRankedBooks() {
        val books = HadithCatalog.top21Books
        assertEquals(21, books.size)
        assertEquals((1..21).toList(), books.map { it.rank })
        assertEquals(21, books.map { it.id }.distinct().size)
        assertTrue(HadithCatalog.authenticDailySeeds.isNotEmpty())
    }

    @Test
    fun widgetCustomizationModelsAndProgressCalculationWork() {
        val serialized = com.example.domain.WidgetQuickTile.serializeList(
            listOf(
                com.example.domain.WidgetQuickTile.QIBLA,
                com.example.domain.WidgetQuickTile.TASBEEH,
                com.example.domain.WidgetQuickTile.QURAN,
                com.example.domain.WidgetQuickTile.MASJIDS
            )
        )
        val parsed = com.example.domain.WidgetQuickTile.parseList(serialized)
        assertEquals(4, parsed.size)
        assertEquals(com.example.domain.WidgetQuickTile.QIBLA, parsed.first())
        assertEquals(com.example.domain.WidgetThemePreset.AMOLED, com.example.domain.WidgetThemePreset.fromId("amoled"))
        assertEquals(com.example.domain.WidgetTileShape.PILL, com.example.domain.WidgetTileShape.fromId("pill"))

        val schedule = PrayerTimeCalculator.calculateSchedule(21.4225, 39.8262)
        val percent = com.example.widget.computePrayerProgressPercent(schedule, System.currentTimeMillis())
        assertTrue(percent in 5..98)
    }

    @Test
    fun moshiRuntimeAdapterDeserializesOsmAndOsrmResponsesWithoutKsp() {
        val moshi = com.example.data.NetworkClients.moshi
        val overpass = moshi.adapter(com.example.data.OverpassResponse::class.java)
            .fromJson("""{"elements":[{"type":"node","id":42,"lat":24.86,"lon":67.01,"tags":{"name":"Masjid Al-Noor"}}]}""")
        assertEquals(1, overpass?.elements?.size)
        assertEquals("Masjid Al-Noor", overpass?.elements?.first()?.tags?.get("name"))

        val nominatim = moshi.adapter(com.example.data.NominatimResult::class.java)
            .fromJson("""{"lat":"24.8607","lon":"67.0011","display_name":"Karachi, Pakistan"}""")
        assertEquals("24.8607", nominatim?.lat)
        assertEquals("Karachi, Pakistan", nominatim?.displayName)

        val osrm = moshi.adapter(com.example.data.OsrmResponse::class.java)
            .fromJson("""{"code":"Ok","routes":[{"distance":500.0,"duration":120.0,"geometry":"abc"}]}""")
        assertEquals("Ok", osrm?.code)
        assertEquals(500.0, osrm?.routes?.first()?.distance ?: 0.0, 0.01)

        val table = moshi.adapter(com.example.data.OsrmTableResponse::class.java)
            .fromJson("""{"code":"Ok","distances":[[0.0,420.5,1480.0]],"durations":[[0.0,55.0,190.0]]}""")
        assertEquals("Ok", table?.code)
        assertEquals(420.5, table?.distances?.firstOrNull()?.get(1) ?: 0.0, 0.01)
    }

    @Test
    fun overpassDiscoveryIncludesBuildingMosqueAndDeduplicatesWayAndNodePairs() {
        val home = LatLngPoint(24.9200, 67.1200)
        val query = com.example.data.MasjidRepository.buildOverpassQuery(home, radiusMeters = 10_000)
        assertTrue(query.contains("[\"building\"=\"mosque\"]"))
        assertTrue(query.contains("out center 250;"))

        // Mosque behind the house tagged as building=mosque + overlapping unnamed node within 15m, plus a distant 4km masjid
        val elements = listOf(
            com.example.data.OverpassElement(
                type = "way",
                id = 101L,
                center = com.example.data.OverpassCenter(24.9207, 67.1200),
                tags = mapOf("building" to "mosque")
            ),
            com.example.data.OverpassElement(
                type = "node",
                id = 102L,
                lat = 24.92075,
                lon = 67.12005,
                tags = mapOf("amenity" to "place_of_worship", "religion" to "muslim", "name" to "Masjid Bilal")
            ),
            com.example.data.OverpassElement(
                type = "node",
                id = 200L,
                lat = 24.9560,
                lon = 67.1200,
                tags = mapOf("amenity" to "place_of_worship", "religion" to "muslim", "name" to "Distant Jamia")
            )
        )

        val parsed = com.example.data.MasjidRepository.parseAndDeduplicateOverpassElements(
            elements = elements,
            referenceForDistance = home,
            nowMillis = System.currentTimeMillis(),
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )
        assertEquals(2, parsed.size)
        assertEquals("Masjid Bilal", parsed.first().name)
        assertTrue("Expected closest masjid within 150m, got ${parsed.first().distanceMeters}", parsed.first().distanceMeters < 150.0)
    }

    @Test
    fun quranRecitationLanguagesAndGlobalAyahUrlsAreAccurate() {
        assertEquals(1, SurahCatalog.globalAyahNumber(1, 1))
        assertEquals(8, SurahCatalog.globalAyahNumber(2, 1))
        assertEquals(262, SurahCatalog.globalAyahNumber(2, 255))
        assertEquals(6236, SurahCatalog.globalAyahNumber(114, 6))
        assertEquals("002255", SurahCatalog.everyAyahCode(2, 255))

        val arabicUrls = com.example.data.QuranAudioPlayer.buildCandidateAudioUrls(
            com.example.domain.QuranReciterOption.MISHARY_ALAFASY,
            surahNumber = 2,
            ayahNumber = 255
        )
        val urduUrls = com.example.data.QuranAudioPlayer.buildCandidateAudioUrls(
            com.example.domain.QuranReciterOption.URDU_SHAMSHAD_KHAN,
            surahNumber = 1,
            ayahNumber = 1
        )
        val englishUrls = com.example.data.QuranAudioPlayer.buildCandidateAudioUrls(
            com.example.domain.QuranReciterOption.ENGLISH_IBRAHIM_WALK,
            surahNumber = 1,
            ayahNumber = 1
        )

        assertTrue(arabicUrls.any { it.contains("ar.alafasy/262.mp3") })
        assertTrue(arabicUrls.any { it.contains("Alafasy_128kbps/002255.mp3") })
        assertTrue(urduUrls.any { it.contains("ur.khan/1.mp3") })
        assertTrue(urduUrls.any { it.contains("urdu_shamshad_ali_khan_46kbps/001001.mp3") })
        assertTrue(englishUrls.any { it.contains("en.walk/1.mp3") })
        assertTrue(englishUrls.any { it.contains("Ibrahim_Walk_192kbps/001001.mp3") })
    }

    @Test
    fun nightWorshipWindowsCalculateSuhoorIftarMidnightAndLastThird() {
        val tz = TimeZone.getTimeZone("Asia/Karachi")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MARCH, 15, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val windows = PrayerTimeCalculator.calculateNightWorshipWindows(
            latitude = 24.8607,
            longitude = 67.0011,
            nowMillis = cal.timeInMillis,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            timeZone = tz
        )

        assertTrue(windows.suhoorEndsFormatted.isNotBlank())
        assertTrue(windows.duhaStartFormatted.isNotBlank())
        assertTrue(windows.iftarFormatted.isNotBlank())
        assertTrue(windows.midnightFormatted.isNotBlank())
        assertTrue(windows.lastThirdStartFormatted.isNotBlank())
        assertEquals("Iftar (Maghrib)", windows.nextFastEventLabel)
        assertTrue(windows.millisUntilFastEvent > 0L)
        assertTrue(windows.suhoorEndsMillis > windows.iftarMillis)
    }

    @Test
    fun zakatCalculatorComputesSilverAndGoldNisabPlusFitrAndFidyah() {
        val silverNisab = com.example.domain.NisabStandard.SILVER
        val above = com.example.domain.ZakatCalculator.compute(
            cashAndBank = 5000.0,
            goldAndSilverValue = 1000.0,
            investmentsAndStocks = 2000.0,
            businessInventory = 0.0,
            receivables = 500.0,
            shortTermDebts = 1500.0,
            nisabStandard = silverNisab,
            metalPricePerGram = 1.0
        )
        assertEquals(8500.0, above.totalAssets, 0.01)
        assertEquals(7000.0, above.netZakatableWealth, 0.01)
        assertEquals(612.36, above.nisabThreshold, 0.01)
        assertTrue(above.meetsNisab)
        assertEquals(175.0, above.zakatDue, 0.01)

        val belowGold = com.example.domain.ZakatCalculator.compute(
            cashAndBank = 4000.0,
            goldAndSilverValue = 0.0,
            investmentsAndStocks = 0.0,
            businessInventory = 0.0,
            receivables = 0.0,
            shortTermDebts = 0.0,
            nisabStandard = com.example.domain.NisabStandard.GOLD,
            metalPricePerGram = 85.0
        )
        assertTrue(!belowGold.meetsNisab)
        assertEquals(0.0, belowGold.zakatDue, 0.01)

        val (fitr, fidyah) = com.example.domain.ZakatCalculator.computeFitrAndFidyah(
            householdMembers = 4,
            fitrRatePerPerson = 15.0,
            missedFastingDays = 10,
            fidyahRatePerDay = 12.0
        )
        assertEquals(60.0, fitr, 0.01)
        assertEquals(120.0, fidyah, 0.01)
    }

    @Test
    fun prayerLogStatusCyclesCleanlyAndCatalogIsPopulated() {
        var s = com.example.domain.PrayerLogStatus.UNLOGGED
        s = s.nextCycle()
        assertEquals(com.example.domain.PrayerLogStatus.IN_MASJID, s)
        s = s.nextCycle()
        assertEquals(com.example.domain.PrayerLogStatus.ON_TIME, s)
        s = s.nextCycle()
        assertEquals(com.example.domain.PrayerLogStatus.LATE, s)
        s = s.nextCycle()
        assertEquals(com.example.domain.PrayerLogStatus.QADA, s)
        s = s.nextCycle()
        assertEquals(com.example.domain.PrayerLogStatus.UNLOGGED, s)

        assertTrue(com.example.domain.IslamicGuidesCatalog.situationalDuas.size >= 9)
        assertEquals(3, com.example.domain.IslamicGuidesCatalog.practicalGuides.size)
    }

    @Test
    fun sleepTimerAndHighContrastTypographyWorkCorrectly() {
        assertEquals(com.example.domain.SleepTimerOption.OFF, com.example.domain.SleepTimerOption.fromId("unknown"))
        assertEquals(15, com.example.domain.SleepTimerOption.fromId("15m").durationMinutes)
        assertEquals(30, com.example.domain.SleepTimerOption.fromId("30m").durationMinutes)
        assertEquals(60, com.example.domain.SleepTimerOption.fromId("60m").durationMinutes)
        assertEquals(
            com.example.domain.SleepTimerOption.END_OF_SURAH,
            com.example.domain.SleepTimerOption.fromId("end_of_surah")
        )

        val baseType = com.example.ui.theme.buildAppTypography(highContrast = false)
        val highContrastType = com.example.ui.theme.buildAppTypography(highContrast = true)
        assertTrue(highContrastType.bodyLarge.fontSize.value > baseType.bodyLarge.fontSize.value)
        assertTrue(highContrastType.headlineMedium.fontSize.value > baseType.headlineMedium.fontSize.value)
    }

    @Test
    fun nominatimAndPhotonFallbacksParseAndDeduplicateNearbyMasjids() {
        val home = LatLngPoint(24.8607, 67.0011)
        val nomResults = listOf(
            com.example.data.NominatimResult(
                osmType = "way",
                osmId = 501L,
                lat = "24.8620",
                lon = "67.0020",
                name = "Masjid Al-Falah",
                displayName = "Masjid Al-Falah, Saddar, Karachi",
                category = "amenity",
                type = "place_of_worship",
                extratags = mapOf("religion" to "muslim", "wheelchair" to "yes")
            ),
            com.example.data.NominatimResult(
                osmType = "node",
                osmId = 502L,
                lat = "24.8700",
                lon = "67.0100",
                name = "Random Coffee Shop",
                displayName = "Random Coffee Shop, Karachi",
                category = "amenity",
                type = "cafe"
            )
        )
        val parsedNom = com.example.data.MasjidRepository.parseNominatimPoiResults(
            results = nomResults,
            center = home,
            referenceForDistance = home,
            maxRadiusMeters = 10_000.0,
            nowMillis = System.currentTimeMillis(),
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )
        assertEquals(1, parsedNom.size)
        assertEquals("Masjid Al-Falah", parsedNom.first().name)
        assertEquals(true, parsedNom.first().wheelchairAccessible)

        val photonFeatures = listOf(
            com.example.data.PhotonFeature(
                geometry = com.example.data.PhotonGeometry(coordinates = listOf(67.00205, 24.86205)),
                properties = com.example.data.PhotonProperties(
                    osmId = 901L,
                    osmType = "N",
                    osmKey = "amenity",
                    osmValue = "place_of_worship",
                    name = "Masjid Al Falah",
                    city = "Karachi"
                )
            ),
            com.example.data.PhotonFeature(
                geometry = com.example.data.PhotonGeometry(coordinates = listOf(67.0150, 24.8680)),
                properties = com.example.data.PhotonProperties(
                    osmId = 902L,
                    osmType = "N",
                    osmKey = "amenity",
                    osmValue = "place_of_worship",
                    name = "Jamia Masjid Noor",
                    city = "Karachi"
                )
            )
        )
        val parsedPhoton = com.example.data.MasjidRepository.parsePhotonFeatures(
            features = photonFeatures,
            center = home,
            referenceForDistance = home,
            maxRadiusMeters = 10_000.0,
            nowMillis = System.currentTimeMillis(),
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )
        assertEquals(2, parsedPhoton.size)

        val merged = com.example.data.MasjidRepository.mergeAndDeduplicateMasjids(parsedNom + parsedPhoton)
        assertEquals(2, merged.size)
        assertEquals("Masjid Al-Falah", merged.first().name)
        assertEquals("Jamia Masjid Noor", merged.last().name)
    }

    @Test
    fun offlineMapTileCacheAndEssentialAudioSetCoverZoomLevelsAndDailySurahs() {
        val center = LatLngPoint(37.7749, -122.4194)
        val tiles = com.example.data.OfflineMapTileCache.buildCenterPrioritizedTiles(
            center = center,
            radiusKm = 3.0,
            minZoom = 12,
            maxZoom = 16,
            maxTiles = 420
        )
        assertTrue(tiles.isNotEmpty())
        assertTrue(tiles.size <= 420)
        val zooms = tiles.map { org.osmdroid.util.MapTileIndex.getZoom(it) }.toSet()
        assertTrue(zooms.contains(12))
        assertTrue(zooms.contains(15))

        val essential = com.example.data.QuranAudioPlayer.ESSENTIAL_AUDIO_SURAH_NUMBERS
        assertEquals(43, essential.size)
        assertTrue(essential.contains(1))
        assertTrue(essential.contains(18))
        assertTrue(essential.contains(36))
        assertTrue(essential.contains(67))
        assertTrue((78..114).all { essential.contains(it) })
    }

    @Test
    fun widgetHadithStripsIsnadChainsAndShowsCurrentLargeAndNextSmall() {
        val nawawi1 =
            """It is narrated on the authority of Amirul Mu'minin, Abu Hafs 'Umar bin al-Khattab (ra) who said: I heard the Messenger of Allah (ﷺ) say: "Actions are (judged) by motives (niyyah), so each man will have what he intended.""""
        assertEquals(
            "Actions are (judged) by motives (niyyah), so each man will have what he intended.",
            HadithCatalog.stripIsnadForWidget(nawawi1)
        )

        val bukhari =
            """Narrated Abu Huraira: Allah's Messenger (ﷺ) said, "Whoever believes in Allah and the Last Day should speak what is good or keep silent.""""
        assertEquals(
            "Whoever believes in Allah and the Last Day should speak what is good or keep silent.",
            HadithCatalog.stripIsnadForWidget(bukhari)
        )

        val muslim =
            """Abu Huraira reported Allah's Messenger (ﷺ) as saying: Verily Allah does not look to your faces and your wealth but He looks to your heart and to your deeds."""
        assertEquals(
            "Verily Allah does not look to your faces and your wealth but He looks to your heart and to your deeds.",
            HadithCatalog.stripIsnadForWidget(muslim)
        )

        val noIsnadWithColon =
            "Two words are light on the tongue, heavy on the Scale, and beloved to the Most Merciful: 'SubhanAllahi wa bihamdihi.'"
        assertEquals(noIsnadWithColon, HadithCatalog.stripIsnadForWidget(noIsnadWithColon))

        val tz = TimeZone.getTimeZone("America/Los_Angeles")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 15, 18, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = PrayerTimeCalculator.calculateSchedule(
            latitude = 37.7749,
            longitude = -122.4194,
            nowMillis = cal.timeInMillis,
            method = CalculationMethod.ISNA,
            madhab = AsrMadhab.STANDARD,
            timeZone = tz
        )
        val currentHeadline = com.example.widget.formatCurrentWidgetHeadline(schedule, use24Hour = true)
        val nextSummary = com.example.widget.formatNextWidgetSummary(schedule, use24Hour = true)
        assertTrue("Expected current prayer Asr in big headline, got $currentHeadline", currentHeadline.startsWith("Asr "))
        assertTrue("Expected Next: Maghrib in small subtitle, got $nextSummary", nextSummary.startsWith("Next: Maghrib "))

        val nextWithIqamah = com.example.widget.formatNextWidgetSummary(
            schedule = schedule,
            use24Hour = true,
            homeNextIqamah = "8:20 PM"
        )
        assertTrue("Expected Iqamah in widget summary, got $nextWithIqamah", nextWithIqamah.contains("Iq 8:20 PM"))
    }

    @Test
    fun juzLookupAndLastThirdTimestampWorkCorrectly() {
        assertEquals(1, com.example.domain.JuzCatalog.juzForAyah(1, 1).number)
        assertEquals(1, com.example.domain.JuzCatalog.juzForAyah(2, 141).number)
        assertEquals(2, com.example.domain.JuzCatalog.juzForAyah(2, 142).number)
        assertEquals(16, com.example.domain.JuzCatalog.juzForAyah(18, 75).number)
        assertEquals(30, com.example.domain.JuzCatalog.juzForAyah(114, 6).number)

        val tz = TimeZone.getTimeZone("Asia/Karachi")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MARCH, 15, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val windows = PrayerTimeCalculator.calculateNightWorshipWindows(
            latitude = 24.8607,
            longitude = 67.0011,
            nowMillis = cal.timeInMillis,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            timeZone = tz
        )
        assertTrue(windows.lastThirdStartMillis > windows.iftarMillis)
        assertTrue(windows.lastThirdStartMillis < windows.suhoorEndsMillis)
    }

    @Test
    fun iqamahParsingAndLeaveForMasjidCountdownWorkCorrectly() {
        val tz = TimeZone.getTimeZone("America/Los_Angeles")
        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 15, 12, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = PrayerTimeCalculator.calculateSchedule(
            latitude = 37.7749,
            longitude = -122.4194,
            nowMillis = cal.timeInMillis,
            method = CalculationMethod.ISNA,
            madhab = AsrMadhab.STANDARD,
            timeZone = tz
        )
        val dhuhrEntry = schedule.entries.first { it.name == PrayerName.DHUHR }

        // "1:45" without AM/PM resolves to 1:45 PM relative to Dhuhr Adhan
        val parsed = PrayerTimeCalculator.parseIqamahTimeMillis("1:45", dhuhrEntry.timeMillis, tz)
        val parsedCal = Calendar.getInstance(tz).apply { timeInMillis = parsed!! }
        assertEquals(13, parsedCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(45, parsedCal.get(Calendar.MINUTE))

        val leaveInfo = PrayerTimeCalculator.computeLeaveForMasjidCountdown(
            masjidName = "Masjid Al-Noor",
            schedule = schedule,
            iqamahTimes = mapOf(PrayerName.DHUHR to "1:45 PM"),
            travelMinutes = 10,
            prepMinutes = 5,
            nowMillis = cal.timeInMillis,
            timeZone = tz
        )
        assertEquals(PrayerName.DHUHR, leaveInfo?.prayerName)
        assertEquals("1:45 PM", leaveInfo?.iqamahFormatted)
        assertEquals(60L, leaveInfo?.leaveInMinutes)
        assertEquals(false, leaveInfo?.shouldLeaveNow)

        val urgentCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 15, 13, 35, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val urgentInfo = PrayerTimeCalculator.computeLeaveForMasjidCountdown(
            masjidName = "Masjid Al-Noor",
            schedule = schedule,
            iqamahTimes = mapOf(PrayerName.DHUHR to "1:45 PM"),
            travelMinutes = 10,
            prepMinutes = 5,
            nowMillis = urgentCal.timeInMillis,
            timeZone = tz
        )
        assertEquals(true, urgentInfo?.shouldLeaveNow)
    }

    @Test
    fun offlineRouteProgressTracksStepsAndArrival() {
        val start = LatLngPoint(37.7749, -122.4194)
        val mid = LatLngPoint(37.7760, -122.4194)
        val end = LatLngPoint(37.7780, -122.4194)
        val route = com.example.domain.RouteInfo(
            masjidId = "m1",
            travelMode = com.example.domain.TravelMode.WALK,
            distanceMeters = 350,
            durationSeconds = 300,
            polylinePoints = listOf(start, mid, end),
            steps = listOf(
                com.example.domain.RouteStep("Head north on Market St", "200 m"),
                com.example.domain.RouteStep("Arrive at Masjid Al-Noor", "150 m")
            ),
            source = com.example.domain.RouteSource.OSRM_FALLBACK
        )

        val enRoute = GeoFormatters.computeRouteProgress(route, start, end)
        assertEquals(false, enRoute.arrived)
        assertEquals(0, enRoute.currentStepIndex)
        assertEquals("Head north on Market St", enRoute.currentInstruction)
        assertTrue(enRoute.remainingSeconds > 0)

        val arrived = GeoFormatters.computeRouteProgress(route, LatLngPoint(37.77795, -122.4194), end)
        assertEquals(true, arrived.arrived)
        assertEquals(0, arrived.remainingSeconds)
    }

    @Test
    fun solarHorizonIdentifiesAllThreeProhibitedPrayerWindows() {
        val tz = TimeZone.getTimeZone("America/Los_Angeles")
        val dayCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = PrayerTimeCalculator.calculateSchedule(
            latitude = 37.7749,
            longitude = -122.4194,
            nowMillis = dayCal.timeInMillis,
            method = CalculationMethod.ISNA,
            madhab = AsrMadhab.STANDARD,
            timeZone = tz
        )
        val sunriseMs = schedule.entries.first { it.name == PrayerName.SUNRISE }.timeMillis
        val dhuhrMs = schedule.entries.first { it.name == PrayerName.DHUHR }.timeMillis
        val maghribMs = schedule.entries.first { it.name == PrayerName.MAGHRIB }.timeMillis

        // Inside Tulu' (Sunrise + 5 min)
        val atSunrise = PrayerTimeCalculator.calculateSolarHorizonState(
            latitude = 37.7749,
            longitude = -122.4194,
            dayMillis = dayCal.timeInMillis,
            nowMillis = sunriseMs + 5 * 60_000L,
            isSelectedDayToday = true,
            timeZone = tz
        )
        assertEquals(3, atSunrise.windows.size)
        assertEquals(com.example.domain.ProhibitedWindowType.SUNRISE, atSunrise.activeWindow?.type)
        assertTrue(atSunrise.sunFraction in 0f..0.1f)

        // Inside Zawal (Dhuhr - 4 min)
        val atZawal = PrayerTimeCalculator.calculateSolarHorizonState(
            latitude = 37.7749,
            longitude = -122.4194,
            dayMillis = dayCal.timeInMillis,
            nowMillis = dhuhrMs - 4 * 60_000L,
            isSelectedDayToday = true,
            timeZone = tz
        )
        assertEquals(com.example.domain.ProhibitedWindowType.ZAWAL, atZawal.activeWindow?.type)
        assertTrue(atZawal.sunFraction in 0.45f..0.55f)

        // Safe Nafl time (2 hours before Maghrib)
        val safeNafl = PrayerTimeCalculator.calculateSolarHorizonState(
            latitude = 37.7749,
            longitude = -122.4194,
            dayMillis = dayCal.timeInMillis,
            nowMillis = maghribMs - 120 * 60_000L,
            isSelectedDayToday = true,
            timeZone = tz
        )
        assertEquals(null, safeNafl.activeWindow)

        // Inside Sunset / Ghuroob (Maghrib - 5 min)
        val atSunset = PrayerTimeCalculator.calculateSolarHorizonState(
            latitude = 37.7749,
            longitude = -122.4194,
            dayMillis = dayCal.timeInMillis,
            nowMillis = maghribMs - 5 * 60_000L,
            isSelectedDayToday = true,
            timeZone = tz
        )
        assertEquals(com.example.domain.ProhibitedWindowType.SUNSET, atSunset.activeWindow?.type)
    }

    @Test
    fun tajwidColorizerPreservesTextAndRootAnalyzerExtractsRoots() {
        val sampleBismillah = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        val palette = com.example.domain.TajwidPalette.forTheme(isDark = false)
        val annotated = com.example.domain.QuranTajwidEngine.buildTajwidAnnotatedString(sampleBismillah, palette)
        assertEquals(sampleBismillah, annotated.text)
        assertTrue("Expected Tajwid spans for Bismillah", annotated.spanStyles.isNotEmpty())

        val tokens = com.example.domain.QuranTajwidEngine.tokenizeArabicWords(sampleBismillah)
        assertEquals(4, tokens.size)

        val rahim = com.example.domain.QuranTajwidEngine.analyzeArabicWordOffline(tokens[3].surfaceWord, 3)
        assertEquals("ر-ح-م", rahim.rootLetters)

        val alameen = com.example.domain.QuranTajwidEngine.analyzeArabicWordOffline("الْعَالَمِينَ", 1)
        assertEquals("ع-ل-م", alameen.rootLetters)

        val nabud = com.example.domain.QuranTajwidEngine.analyzeArabicWordOffline("نَعْبُدُ", 1)
        assertEquals("ع-ب-د", nabud.rootLetters)
    }

    @Test
    fun tafsirFormatterCleansHtmlParsesAllSchemasAndResolvesGroupedVerses() {
        assertEquals("en-tafisr-ibn-kathir", com.example.domain.QuranTafsirOption.IBN_KATHIR.id)
        assertEquals("en-tafsir-maarif-ul-quran", com.example.domain.QuranTafsirOption.MAARIF_UL_QURAN.id)
        assertEquals("en-al-jalalayn", com.example.domain.QuranTafsirOption.AL_JALALAYN.id)
        assertEquals("ar-tafsir-muyassar", com.example.domain.QuranTafsirOption.AR_MUYASSAR.id)

        // 1. HTML cleaning & entity decoding
        val rawHtml = """<h2>Virtue of Al-Fatihah</h2><p>Bismillah &amp; Alhamdulillah.<br/>Line two &ldquo;quote&rdquo;.</p>"""
        val cleaned = com.example.domain.QuranTafsirFormatter.cleanTafsirHtml(rawHtml)
        assertTrue(cleaned.contains("Virtue of Al-Fatihah"))
        assertTrue(cleaned.contains("Bismillah & Alhamdulillah.\nLine two \u201Cquote\u201D."))
        assertTrue(!cleaned.contains("<p>") && !cleaned.contains("<h2>"))

        // 2. Root array format (spa5k/tafsir_api/{surah}.json) + grouped-verse fallback
        val spa5kJson = """[
            {"surah": 1, "ayah": 1, "text": "<p>Commentary covering verses 1 to 3.</p>"},
            {"surah": 1, "ayah": 4, "text": "<p>Master of the Day of Judgment.</p>"}
        ]"""
        val parsedSpa5k = com.example.domain.QuranTafsirFormatter.parseTafsirChapterJson(spa5kJson)
        assertEquals(2, parsedSpa5k.size)

        val directHit = com.example.domain.QuranTafsirFormatter.resolveVerseEntry(
            surahNumber = 1,
            verseNumber = 4,
            chapterMap = parsedSpa5k,
            edition = com.example.domain.QuranTafsirOption.IBN_KATHIR
        )
        assertEquals(null, directHit?.groupedSourceVerse)
        assertEquals("Master of the Day of Judgment.", directHit?.commentary)

        val groupedHit = com.example.domain.QuranTafsirFormatter.resolveVerseEntry(
            surahNumber = 1,
            verseNumber = 2,
            chapterMap = parsedSpa5k,
            edition = com.example.domain.QuranTafsirOption.IBN_KATHIR
        )
        assertEquals(1, groupedHit?.groupedSourceVerse)
        assertEquals("Commentary covering verses 1 to 3.", groupedHit?.commentary)

        // 3. Quran.com v4 tafsirs fallback format + normalized roundtrip
        val quranComJson = """{"tafsirs":[{"verse_number":1,"verse_key":"1:1","text":"<p>Opening explanation.</p>"}]}"""
        val parsedQc = com.example.domain.QuranTafsirFormatter.parseTafsirChapterJson(quranComJson)
        assertEquals("Opening explanation.", parsedQc[1])

        val serialized = com.example.domain.QuranTafsirFormatter.serializeNormalizedChapterJson(parsedQc)
        val roundTrip = com.example.domain.QuranTafsirFormatter.parseTafsirChapterJson(serialized)
        assertEquals(parsedQc, roundTrip)
    }

    @Test
    fun offlineDownloadEstimatorDefaultsAllAndHidesOnceComplete() {
        val emptyStatus = com.example.domain.OfflineLibraryStatus()
        assertEquals(false, emptyStatus.isEverythingDownloaded)

        val defaultSelection = com.example.domain.OfflineDownloadSelection()
        assertTrue(defaultSelection.includeAreaMap)
        assertTrue(defaultSelection.includeQuranText)
        assertTrue(defaultSelection.includeHadithBooks)
        assertTrue(defaultSelection.includeAdhanAlerts)
        assertEquals(
            com.example.domain.QuranTafsirOption.entries.size,
            defaultSelection.selectedTafsirIds.size
        )
        assertTrue(defaultSelection.selectedReciterIds.isEmpty())

        val totalCoreMb = com.example.domain.OfflineDownloadEstimator.estimateTotalAllRemainingMb(emptyStatus)
        assertTrue("Expected default Download All estimate ~188.5 MB (< 300 MB), got $totalCoreMb", totalCoreMb in 150.0..300.0)

        val allWithAudioSelection = com.example.domain.OfflineDownloadSelection.allIncludingAudio()
        assertEquals(
            com.example.domain.QuranReciterOption.entries.size,
            allWithAudioSelection.selectedReciterIds.size
        )
        val totalAllMb = com.example.domain.OfflineDownloadEstimator.estimateRemainingMb(emptyStatus, allWithAudioSelection)
        assertTrue("Expected full offline estimate with audio > 2000 MB, got $totalAllMb", totalAllMb > 2000.0)
        assertEquals("2.2 GB", com.example.domain.OfflineDownloadEstimator.formatSizeLabel(2222.0))
        assertEquals("52 MB", com.example.domain.OfflineDownloadEstimator.formatSizeLabel(52.0))
        assertEquals("4.5 MB", com.example.domain.OfflineDownloadEstimator.formatSizeLabel(4.5))

        val tafsirsOnly = com.example.domain.OfflineDownloadSelection(
            includeAreaMap = false,
            includeQuranText = false,
            selectedReciterIds = emptySet(),
            includeHadithBooks = false,
            includeAdhanAlerts = false
        )
        assertEquals(52.0, com.example.domain.OfflineDownloadEstimator.estimateRemainingMb(emptyStatus, tafsirsOnly), 0.1)

        val completeStatus = com.example.domain.OfflineLibraryStatus(
            areaSaved = true,
            cachedQuranEditionsCount = com.example.domain.QuranTranslationOption.entries.size,
            cachedTafsirSurahsById = com.example.domain.QuranTafsirOption.entries.associate { it.id to 114 },
            cachedAudioSurahsByReciterId = com.example.domain.QuranReciterOption.entries.associate { it.id to 114 },
            cachedHadithBookIds = com.example.domain.HadithCatalog.top21Books.map { it.id }.toSet(),
            cachedAdhanCount = com.example.domain.PrayerAlertSound.entries.count { it.isAdhanAudio }
        )
        assertTrue(completeStatus.isEverythingDownloaded)
        assertEquals(0.0, com.example.domain.OfflineDownloadEstimator.estimateTotalAllRemainingMb(completeStatus), 0.01)
        assertEquals(false, defaultSelection.hasPendingItems(completeStatus))
    }

    @Test
    fun locationLabelsDetectPlaceholdersAndFormatReadablePlaces() {
        assertTrue(com.example.data.LocationProvider.isPlaceholderLocationLabel("Your Current Location"))
        assertTrue(com.example.data.LocationProvider.isPlaceholderLocationLabel("Saved Location"))
        assertTrue(com.example.data.LocationProvider.isPlaceholderLocationLabel("Default (Enable GPS for local times)"))
        assertEquals(false, com.example.data.LocationProvider.isPlaceholderLocationLabel("Mission District, San Francisco"))

        assertEquals(
            "Clifton, Karachi",
            com.example.data.LocationProvider.formatResolvedPlaceLabel(
                neighborhood = "Clifton",
                city = "Karachi",
                region = "Sindh",
                country = "Pakistan",
                fallbackDisplayName = null
            )
        )
        assertEquals(
            "San Francisco, California",
            com.example.data.LocationProvider.formatResolvedPlaceLabel(
                neighborhood = null,
                city = "San Francisco",
                region = "California",
                country = "United States",
                fallbackDisplayName = null
            )
        )
        assertEquals(
            "37.77° N, 122.42° W",
            com.example.data.LocationProvider.formatCoordinatesLabel(LatLngPoint(37.7749, -122.4194))
        )
    }

    @Test
    fun solarHorizonGeometryFitsCleanlyInsideCanvasAcrossAspectRatios() {
        val sizes = listOf(
            320f to 160f,
            720f to 220f,
            1080f to 240f
        )
        for ((w, h) in sizes) {
            val hPad = 48f
            val topPad = 32f
            val bottomPad = 28f
            val geom = PrayerTimeCalculator.computeSolarHorizonGeometry(
                canvasWidth = w,
                canvasHeight = h,
                hPad = hPad,
                topPad = topPad,
                bottomPad = bottomPad
            )
            assertTrue("Arc top clipped at width=$w height=$h: top=${geom.top}", geom.top >= topPad - 0.5f)
            assertTrue("Horizon exceeds bottom at width=$w height=$h", geom.horizonY <= h - bottomPad + 0.5f)

            for (step in 0..20) {
                val frac = step / 20f
                val pt = geom.pointAt(frac)
                assertTrue("Sun x out of bounds: ${pt.x}", pt.x in hPad - 1f..(w - hPad + 1f))
                assertTrue("Sun y clipped above canvas: ${pt.y}", pt.y in (topPad - 1f)..(geom.horizonY + 1f))
            }
        }
    }

    @Test
    fun walkthroughCatalogAndArabicFontOptionsAreComplete() {
        com.example.ui.MainTab.entries.forEach { tab ->
            val slides = com.example.ui.components.WalkthroughCatalog.slidesFor(tab)
            assertEquals("Expected 3 slides for $tab", 3, slides.size)
            assertTrue(
                slides.all {
                    it.kicker.isNotBlank() &&
                        it.title.isNotBlank() &&
                        it.description.isNotBlank() &&
                        it.highlights.isNotEmpty()
                }
            )

            val allSteps = com.example.ui.components.WalkthroughCatalog.stepsFor(
                tab = tab,
                isEverythingDownloaded = false
            )
            assertTrue("Expected at least 6 walkthrough steps for $tab", allSteps.size >= 6)
            assertEquals(allSteps.size, allSteps.map { it.id }.distinct().size)
            assertTrue(allSteps.all { it.title.isNotBlank() && it.description.isNotBlank() && it.badge.isNotBlank() })
        }

        val homeCompleteSteps = com.example.ui.components.WalkthroughCatalog.stepsFor(
            tab = com.example.ui.MainTab.HOME,
            isEverythingDownloaded = true
        )
        assertTrue(homeCompleteSteps.none { it.id == "download_all" })

        val masjidsCompleteSteps = com.example.ui.components.WalkthroughCatalog.stepsFor(
            tab = com.example.ui.MainTab.MASJIDS,
            isEverythingDownloaded = true
        )
        assertTrue(masjidsCompleteSteps.none { it.id == "masjids_save_offline_chip" })

        val quranIds = com.example.ui.components.WalkthroughCatalog.quranSteps.map { it.id }.toSet()
        assertTrue(quranIds.contains("quran_tajwid_toggle"))
        assertTrue(quranIds.contains("tafsir_ayah_1"))
        assertTrue(quranIds.contains("quran_reader_top_actions"))
        assertTrue(quranIds.contains("quran_reader_audio_bar"))
        assertTrue(quranIds.contains("quran_verse_arabic_1"))

        val fonts = com.example.domain.ArabicFontOption.entries
        assertEquals(3, fonts.size)
        fonts.forEach { font ->
            val family = com.example.ui.theme.arabicFontFamilyFor(font)
            assertTrue(family != androidx.compose.ui.text.font.FontFamily.Default)
        }
        assertEquals(3, com.example.ui.OnboardingStage.entries.size)
    }
}
