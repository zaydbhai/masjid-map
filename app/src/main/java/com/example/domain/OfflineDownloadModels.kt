package com.example.domain

import java.util.Locale
import kotlin.math.roundToInt

enum class OfflinePackCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val baseEstimatedMb: Double
) {
    MAP_AND_MASJIDS(
        id = "map_masjids",
        title = "Area Map & Nearby Masjids",
        subtitle = "Street tiles (zoom 12–16), nearby masjids & Drive/Walk routes",
        baseEstimatedMb = 16.0
    ),
    QURAN_TEXT(
        id = "quran_text",
        title = "Complete Qur'an Text (All 9 Translations)",
        subtitle = "Uthmani Arabic + 6 English & 3 Urdu translations (114 Surahs each)",
        baseEstimatedMb = 20.0
    ),
    ALL_TAFSIRS(
        id = "tafsirs",
        title = "Offline Tafsirs (All 4 Commentaries)",
        subtitle = "Ibn Kathir, Ma'arif al-Qur'an, Al-Jalalayn & Al-Muyassar",
        baseEstimatedMb = 52.0
    ),
    QURAN_AUDIO(
        id = "quran_audio",
        title = "Qur'an Audio Recitations (114 Surahs)",
        subtitle = "Verse-by-verse offline audio for selected reciters",
        baseEstimatedMb = 2040.0
    ),
    ALL_HADITH(
        id = "hadith",
        title = "Complete Hadith Library (21 Books)",
        subtitle = "Sahih al-Bukhari, Muslim, Abu Dawud, Riyad as-Salihin & 17 more",
        baseEstimatedMb = 96.0
    ),
    ADHAN_ALERTS(
        id = "adhan",
        title = "Adhan Prayer Alerts",
        subtitle = "Makkah, Madinah & Takbeer Adhan audio recordings",
        baseEstimatedMb = 4.5
    )
}

data class OfflineLibraryStatus(
    val areaSaved: Boolean = false,
    val cachedQuranEditionsCount: Int = 0,
    val totalQuranEditionsCount: Int = QuranTranslationOption.entries.size,
    val cachedTafsirSurahsById: Map<String, Int> = emptyMap(),
    val cachedAudioSurahsByReciterId: Map<String, Int> = emptyMap(),
    val cachedHadithBookIds: Set<String> = emptySet(),
    val totalHadithBooksCount: Int = HadithCatalog.top21Books.size,
    val cachedAdhanCount: Int = 0,
    val totalAdhanCount: Int = PrayerAlertSound.entries.count { it.isAdhanAudio }
) {
    val isQuranTextComplete: Boolean
        get() = cachedQuranEditionsCount >= totalQuranEditionsCount

    fun cachedTafsirSurahs(edition: QuranTafsirOption): Int =
        (cachedTafsirSurahsById[edition.id] ?: 0).coerceIn(0, 114)

    fun isTafsirComplete(edition: QuranTafsirOption): Boolean =
        cachedTafsirSurahs(edition) >= 114

    val completeTafsirsCount: Int
        get() = QuranTafsirOption.entries.count { isTafsirComplete(it) }

    val isAllTafsirsComplete: Boolean
        get() = completeTafsirsCount >= QuranTafsirOption.entries.size

    fun cachedReciterSurahs(reciter: QuranReciterOption): Int =
        (cachedAudioSurahsByReciterId[reciter.id] ?: 0).coerceIn(0, 114)

    fun isReciterComplete(reciter: QuranReciterOption): Boolean =
        cachedReciterSurahs(reciter) >= 114

    val completeRecitersCount: Int
        get() = QuranReciterOption.entries.count { isReciterComplete(it) }

    val isAllAudioComplete: Boolean
        get() = completeRecitersCount >= QuranReciterOption.entries.size

    val isAllHadithComplete: Boolean
        get() = cachedHadithBookIds.size >= totalHadithBooksCount

    val isAllAdhanComplete: Boolean
        get() = totalAdhanCount > 0 && cachedAdhanCount >= totalAdhanCount

    val isEverythingDownloaded: Boolean
        get() = areaSaved &&
            isQuranTextComplete &&
            isAllTafsirsComplete &&
            isAllAudioComplete &&
            isAllHadithComplete &&
            isAllAdhanComplete
}

data class OfflineDownloadSelection(
    val includeAreaMap: Boolean = true,
    val includeQuranText: Boolean = true,
    val selectedTafsirIds: Set<String> = QuranTafsirOption.entries.map { it.id }.toSet(),
    val selectedReciterIds: Set<String> = emptySet(),
    val includeHadithBooks: Boolean = true,
    val includeAdhanAlerts: Boolean = true
) {
    fun hasPendingItems(status: OfflineLibraryStatus): Boolean {
        if (includeAreaMap && !status.areaSaved) return true
        if (includeQuranText && !status.isQuranTextComplete) return true
        if (selectedTafsirIds.any { id ->
                val ed = QuranTafsirOption.fromId(id)
                ed.id == id && !status.isTafsirComplete(ed)
            }
        ) return true
        if (selectedReciterIds.any { id ->
                val rec = QuranReciterOption.fromId(id)
                rec.id == id && !status.isReciterComplete(rec)
            }
        ) return true
        if (includeHadithBooks && !status.isAllHadithComplete) return true
        if (includeAdhanAlerts && !status.isAllAdhanComplete) return true
        return false
    }

    companion object {
        fun allIncludingAudio(): OfflineDownloadSelection = OfflineDownloadSelection(
            selectedReciterIds = QuranReciterOption.entries.map { it.id }.toSet()
        )
    }
}

object OfflineDownloadEstimator {

    fun estimatedFullMb(tafsir: QuranTafsirOption): Double = when (tafsir) {
        QuranTafsirOption.IBN_KATHIR -> 18.0
        QuranTafsirOption.MAARIF_UL_QURAN -> 29.0
        QuranTafsirOption.AL_JALALAYN -> 2.2
        QuranTafsirOption.AR_MUYASSAR -> 2.8
    }

    fun estimatedFullMb(reciter: QuranReciterOption): Double = when (reciter) {
        QuranReciterOption.MISHARY_ALAFASY -> 420.0
        QuranReciterOption.ABDURRAHMAN_SUDAIS -> 510.0
        QuranReciterOption.SAUD_SHURAIM -> 390.0
        QuranReciterOption.MAHER_MUAIQLY -> 430.0
        QuranReciterOption.YASSER_DOSARI -> 440.0
        QuranReciterOption.MINSHAWI_MURATTAL -> 450.0
        QuranReciterOption.MINSHAWI_MUJAWWAD -> 620.0
        QuranReciterOption.AL_HUSARY -> 450.0
        QuranReciterOption.AL_HUSARY_MUJAWWAD -> 320.0
        QuranReciterOption.ABDUL_BASIT -> 440.0
        QuranReciterOption.ABDUL_BASIT_MUJAWWAD -> 480.0
        QuranReciterOption.ABU_BAKR_SHATRI -> 430.0
        QuranReciterOption.ALI_HUDHAIFY -> 430.0
        QuranReciterOption.AHMED_AJAMY -> 440.0
        QuranReciterOption.SAAD_GHAMDI -> 190.0
        QuranReciterOption.URDU_SHAMSHAD_KHAN -> 210.0
        QuranReciterOption.ENGLISH_IBRAHIM_WALK -> 520.0
    }

    fun remainingMapMb(status: OfflineLibraryStatus): Double =
        if (status.areaSaved) 0.0 else OfflinePackCategory.MAP_AND_MASJIDS.baseEstimatedMb

    fun remainingQuranTextMb(status: OfflineLibraryStatus): Double {
        val total = status.totalQuranEditionsCount.coerceAtLeast(1)
        val remaining = (total - status.cachedQuranEditionsCount).coerceIn(0, total)
        return OfflinePackCategory.QURAN_TEXT.baseEstimatedMb * (remaining.toDouble() / total.toDouble())
    }

    fun remainingTafsirMb(status: OfflineLibraryStatus, edition: QuranTafsirOption): Double {
        val done = status.cachedTafsirSurahs(edition)
        val remRatio = ((114 - done).coerceIn(0, 114)).toDouble() / 114.0
        return estimatedFullMb(edition) * remRatio
    }

    fun remainingTafsirsMb(status: OfflineLibraryStatus, selectedIds: Set<String>): Double =
        QuranTafsirOption.entries
            .filter { selectedIds.contains(it.id) }
            .sumOf { remainingTafsirMb(status, it) }

    fun remainingReciterMb(status: OfflineLibraryStatus, reciter: QuranReciterOption): Double {
        val done = status.cachedReciterSurahs(reciter)
        val remRatio = ((114 - done).coerceIn(0, 114)).toDouble() / 114.0
        return estimatedFullMb(reciter) * remRatio
    }

    fun remainingRecitersMb(status: OfflineLibraryStatus, selectedIds: Set<String>): Double =
        QuranReciterOption.entries
            .filter { selectedIds.contains(it.id) }
            .sumOf { remainingReciterMb(status, it) }

    fun remainingHadithMb(status: OfflineLibraryStatus): Double {
        val total = status.totalHadithBooksCount.coerceAtLeast(1)
        val remaining = (total - status.cachedHadithBookIds.size).coerceIn(0, total)
        return OfflinePackCategory.ALL_HADITH.baseEstimatedMb * (remaining.toDouble() / total.toDouble())
    }

    fun remainingAdhanMb(status: OfflineLibraryStatus): Double {
        val total = status.totalAdhanCount.coerceAtLeast(1)
        val remaining = (total - status.cachedAdhanCount).coerceIn(0, total)
        return OfflinePackCategory.ADHAN_ALERTS.baseEstimatedMb * (remaining.toDouble() / total.toDouble())
    }

    fun estimateRemainingMb(
        status: OfflineLibraryStatus,
        selection: OfflineDownloadSelection
    ): Double {
        var total = 0.0
        if (selection.includeAreaMap) total += remainingMapMb(status)
        if (selection.includeQuranText) total += remainingQuranTextMb(status)
        total += remainingTafsirsMb(status, selection.selectedTafsirIds)
        total += remainingRecitersMb(status, selection.selectedReciterIds)
        if (selection.includeHadithBooks) total += remainingHadithMb(status)
        if (selection.includeAdhanAlerts) total += remainingAdhanMb(status)
        return total.coerceAtLeast(0.0)
    }

    fun estimateTotalAllRemainingMb(status: OfflineLibraryStatus): Double =
        estimateRemainingMb(status, OfflineDownloadSelection())

    fun formatSizeLabel(mb: Double): String {
        val safeMb = mb.coerceAtLeast(0.0)
        return when {
            safeMb <= 0.05 -> "0 MB"
            safeMb >= 1024.0 -> String.format(Locale.US, "%.1f GB", safeMb / 1024.0)
            safeMb >= 10.0 -> "${safeMb.roundToInt()} MB"
            else -> String.format(Locale.US, "%.1f MB", safeMb)
        }
    }
}
