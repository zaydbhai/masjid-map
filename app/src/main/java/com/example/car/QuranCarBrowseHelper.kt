package com.example.car

import com.example.domain.JuzCatalog
import com.example.domain.QuranBookmark
import com.example.domain.QuranReciterOption
import com.example.domain.SurahCatalog
import java.util.Locale

sealed interface CarPlayCommand {
    data class PlayAyah(
        val surahNumber: Int,
        val ayahNumber: Int,
        val reciter: QuranReciterOption? = null
    ) : CarPlayCommand

    data class SelectReciter(val reciter: QuranReciterOption) : CarPlayCommand
}

data class CarMediaNode(
    val mediaId: String,
    val title: String,
    val subtitle: String,
    val isBrowsable: Boolean,
    val isPlayable: Boolean,
    val iconResName: String? = null
)

object QuranCarBrowseHelper {
    const val ROOT_ID = "quran_root"
    const val TAB_QUICK_PLAY = "tab_quick_play"
    const val TAB_SURAHS = "tab_surahs"
    const val TAB_JUZ = "tab_juz"
    const val TAB_RECITERS = "tab_reciters"

    private const val PREFIX_SURAH_RANGE = "surah_range:"
    private const val PREFIX_PLAY_SURAH_AYAH = "play_ayah:"
    private const val PREFIX_SELECT_RECITER = "select_reciter:"

    private val surahRanges = listOf(
        1..30 to "Al-Fatihah to Ar-Rum",
        31..60 to "Luqman to Al-Mumtahanah",
        61..90 to "As-Saf to Al-Balad",
        91..114 to "Ash-Shams to An-Nas"
    )

    fun rootTabs(): List<CarMediaNode> = listOf(
        CarMediaNode(
            mediaId = TAB_QUICK_PLAY,
            title = "Quick Play",
            subtitle = "Continue listening, Jumu'ah & daily Surahs",
            isBrowsable = true,
            isPlayable = false,
            iconResName = "ic_car_quick_play"
        ),
        CarMediaNode(
            mediaId = TAB_SURAHS,
            title = "Surahs",
            subtitle = "All 114 Surahs of the Noble Qur'an",
            isBrowsable = true,
            isPlayable = false,
            iconResName = "ic_car_book"
        ),
        CarMediaNode(
            mediaId = TAB_JUZ,
            title = "Juz (30)",
            subtitle = "Listen by Juz 1 to 30",
            isBrowsable = true,
            isPlayable = false,
            iconResName = "ic_car_book"
        ),
        CarMediaNode(
            mediaId = TAB_RECITERS,
            title = "Reciters",
            subtitle = "${QuranReciterOption.entries.size} Qurra available",
            isBrowsable = true,
            isPlayable = false,
            iconResName = "ic_car_reciter"
        )
    )

    fun childrenFor(
        parentId: String,
        lastReadSurah: Int,
        lastReadAyah: Int,
        activeReciter: QuranReciterOption,
        bookmarks: List<QuranBookmark>,
        isJumuahWindow: Boolean
    ): List<CarMediaNode> {
        if (parentId == ROOT_ID) return rootTabs()

        if (parentId == TAB_QUICK_PLAY) {
            val items = ArrayList<CarMediaNode>()
            val resumeSurah = SurahCatalog.byNumber(lastReadSurah)
            items += CarMediaNode(
                mediaId = "${PREFIX_PLAY_SURAH_AYAH}${resumeSurah.number}:$lastReadAyah",
                title = "Continue: ${resumeSurah.nameEnglish}",
                subtitle = "Ayah $lastReadSurah:$lastReadAyah · ${activeReciter.displayName}",
                isBrowsable = false,
                isPlayable = true,
                iconResName = "ic_car_quick_play"
            )

            if (isJumuahWindow) {
                val kahf = SurahCatalog.byNumber(18)
                items += CarMediaNode(
                    mediaId = "${PREFIX_PLAY_SURAH_AYAH}18:1",
                    title = "Jumu'ah Sunnah: ${kahf.nameEnglish}",
                    subtitle = "Surah 18 · ${kahf.ayahCount} Ayahs · Recommended Today",
                    isBrowsable = false,
                    isPlayable = true,
                    iconResName = "ic_car_quick_play"
                )
            }

            // Ayatul Kursi & frequently listened Surahs
            items += CarMediaNode(
                mediaId = "${PREFIX_PLAY_SURAH_AYAH}2:255",
                title = "Ayat al-Kursi",
                subtitle = "Al-Baqarah 2:255 · Verse of the Throne",
                isBrowsable = false,
                isPlayable = true
            )

            val featuredNumbers = buildList {
                if (!isJumuahWindow) add(18) // Al-Kahf
                add(36) // Ya-Sin
                add(55) // Ar-Rahman
                add(67) // Al-Mulk
                add(1)  // Al-Fatihah
            }
            featuredNumbers.forEach { num ->
                val s = SurahCatalog.byNumber(num)
                items += CarMediaNode(
                    mediaId = "${PREFIX_PLAY_SURAH_AYAH}${s.number}:1",
                    title = "${s.number}. ${s.nameEnglish}",
                    subtitle = "${s.nameMeaning} · ${s.ayahCount} Ayahs",
                    isBrowsable = false,
                    isPlayable = true
                )
            }

            bookmarks.take(5).forEach { bm ->
                items += CarMediaNode(
                    mediaId = "${PREFIX_PLAY_SURAH_AYAH}${bm.chapter}:${bm.verse}",
                    title = "Bookmark: ${bm.surahName} (${bm.chapter}:${bm.verse})",
                    subtitle = bm.englishSnippet.ifBlank { "Saved Ayah ${bm.chapter}:${bm.verse}" },
                    isBrowsable = false,
                    isPlayable = true
                )
            }
            return items
        }

        if (parentId == TAB_SURAHS) {
            return surahRanges.map { (range, summary) ->
                CarMediaNode(
                    mediaId = "$PREFIX_SURAH_RANGE${range.first}-${range.last}",
                    title = "Surahs ${range.first}–${range.last}",
                    subtitle = summary,
                    isBrowsable = true,
                    isPlayable = false,
                    iconResName = "ic_car_book"
                )
            }
        }

        if (parentId.startsWith(PREFIX_SURAH_RANGE)) {
            val bounds = parentId.removePrefix(PREFIX_SURAH_RANGE).split("-")
            val start = bounds.getOrNull(0)?.toIntOrNull() ?: 1
            val end = bounds.getOrNull(1)?.toIntOrNull() ?: 114
            return SurahCatalog.surahs
                .filter { it.number in start..end }
                .map { s ->
                    CarMediaNode(
                        mediaId = "${PREFIX_PLAY_SURAH_AYAH}${s.number}:1",
                        title = "${s.number}. ${s.nameEnglish}",
                        subtitle = "${s.nameMeaning} · ${s.ayahCount} Ayahs · ${s.revelationType}",
                        isBrowsable = false,
                        isPlayable = true
                    )
                }
        }

        if (parentId == TAB_JUZ) {
            return JuzCatalog.allJuz.map { juz ->
                val startSurah = SurahCatalog.byNumber(juz.startSurah)
                CarMediaNode(
                    mediaId = "${PREFIX_PLAY_SURAH_AYAH}${juz.startSurah}:${juz.startAyah}",
                    title = "Juz ${juz.number} · ${juz.nameEnglish}",
                    subtitle = "Starts at ${startSurah.nameEnglish} ${juz.startSurah}:${juz.startAyah}",
                    isBrowsable = false,
                    isPlayable = true
                )
            }
        }

        if (parentId == TAB_RECITERS) {
            return QuranReciterOption.entries.map { reciter ->
                val selectedBadge = if (reciter == activeReciter) "Active · " else ""
                CarMediaNode(
                    mediaId = "$PREFIX_SELECT_RECITER${reciter.id}",
                    title = reciter.displayName,
                    subtitle = "${selectedBadge}${reciter.subtitle}",
                    isBrowsable = false,
                    isPlayable = true,
                    iconResName = "ic_car_reciter"
                )
            }
        }

        return emptyList()
    }

    fun resolvePlayCommand(mediaId: String?): CarPlayCommand? {
        if (mediaId.isNullOrBlank()) return null
        if (mediaId.startsWith(PREFIX_PLAY_SURAH_AYAH)) {
            val parts = mediaId.removePrefix(PREFIX_PLAY_SURAH_AYAH).split(":")
            val surah = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(1, 114) ?: return null
            val maxAyah = SurahCatalog.byNumber(surah).ayahCount
            val ayah = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, maxAyah)
            return CarPlayCommand.PlayAyah(surah, ayah)
        }
        if (mediaId.startsWith(PREFIX_SELECT_RECITER)) {
            val reciterId = mediaId.removePrefix(PREFIX_SELECT_RECITER)
            val reciter = QuranReciterOption.fromId(reciterId)
            return CarPlayCommand.SelectReciter(reciter)
        }
        return null
    }

    fun resolveVoiceSearch(
        query: String?,
        currentSurah: Int? = null
    ): CarPlayCommand {
        val raw = query?.trim().orEmpty()
        if (raw.isEmpty()) {
            return CarPlayCommand.PlayAyah(currentSurah ?: 1, 1)
        }
        val lower = raw.lowercase(Locale.US)
        val normalized = lower.replace(Regex("[^a-z0-9\\s]"), " ").trim()

        if (lower.contains("kursi") || lower.contains("throne")) {
            return CarPlayCommand.PlayAyah(2, 255)
        }

        val juzMatch = Regex("(?:juz|para|part)\\s*(\\d{1,2})").find(normalized)
        if (juzMatch != null) {
            val juzNum = juzMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 30)
            if (juzNum != null) {
                val juz = JuzCatalog.allJuz[juzNum - 1]
                return CarPlayCommand.PlayAyah(juz.startSurah, juz.startAyah)
            }
        }

        // Check reciter voice match e.g. "play mishary alafasy" or "sudais"
        val reciterMatch = QuranReciterOption.entries.firstOrNull { reciter ->
            val recNorm = reciter.displayName.lowercase(Locale.US).replace(Regex("[^a-z0-9\\s]"), " ")
            recNorm.split(Regex("\\s+")).any { token ->
                token.length >= 4 && normalized.contains(token)
            }
        }

        // Check surah number e.g. "surah 18" or "18"
        val numberMatch = Regex("\\b(\\d{1,3})\\b").find(normalized)?.groupValues?.get(1)?.toIntOrNull()
        if (numberMatch != null && numberMatch in 1..114) {
            return CarPlayCommand.PlayAyah(numberMatch, 1, reciter = reciterMatch)
        }

        // Check surah English / meaning / Arabic name match
        val compactQuery = normalized.replace(Regex("\\bsurah\\b|\\bsura\\b|\\bchapter\\b"), "").trim()
            .replace(Regex("\\s+"), "")
        if (compactQuery.isNotEmpty()) {
            val surahMatch = SurahCatalog.surahs.firstOrNull { surah ->
                val eng = surah.nameEnglish.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
                val meaning = surah.nameMeaning.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
                eng.contains(compactQuery) ||
                    compactQuery.contains(eng) ||
                    meaning.contains(compactQuery) ||
                    surah.nameArabic.contains(raw)
            }
            if (surahMatch != null) {
                return CarPlayCommand.PlayAyah(surahMatch.number, 1, reciter = reciterMatch)
            }
        }

        if (reciterMatch != null) {
            return CarPlayCommand.SelectReciter(reciterMatch)
        }

        return CarPlayCommand.PlayAyah(currentSurah ?: 1, 1)
    }
}
