package com.example

import com.example.data.QuranAudioPlayer
import com.example.domain.IslamicCalendar
import com.example.domain.QuranReciterOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComplianceAndCompatibilityTest {

    @Test
    fun tabularHijriFallback_computesAccurateDatesForApi24And25() {
        // 2024-03-11 corresponds to 1 Ramadan 1445 AH in standard tabular conversion
        val ramadan1445 = IslamicCalendar.gregorianToTabularHijri(2024, 3, 11)
        assertEquals(1445, ramadan1445.year)
        assertEquals(9, ramadan1445.month)
        assertTrue(ramadan1445.day in 1..2)

        // Ensure bounds are always valid 1..12 and 1..30 across year boundaries
        val newYear = IslamicCalendar.gregorianToTabularHijri(2025, 1, 1)
        assertTrue(newYear.year >= 1446)
        assertTrue(newYear.month in 1..12)
        assertTrue(newYear.day in 1..30)
    }

    @Test
    fun quranAudioUrls_strictlyUseHttpsAndNeverCleartextHttp() {
        QuranReciterOption.entries.forEach { reciter ->
            val urls = QuranAudioPlayer.buildCandidateAudioUrls(reciter, 1, 1)
            assertTrue(urls.isNotEmpty())
            assertTrue(
                "All audio URLs for ${reciter.id} must use HTTPS",
                urls.all { it.startsWith("https://") }
            )
        }
    }
}
