package com.example.ui.components

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.ui.MainTab

data class OnboardingSlideData(
    val kicker: String,
    val title: String,
    val description: String,
    val highlights: List<String>
)

data class WalkthroughStep(
    val id: String,
    val badge: String,
    val title: String,
    val description: String,
    val scrollKey: String? = null
)

@Stable
class WalkthroughRegistry {
    val targetBounds = mutableStateMapOf<String, Rect>()

    fun register(id: String, rect: Rect) {
        if (rect.width > 0f && rect.height > 0f) {
            targetBounds[id] = rect
        }
    }

    fun unregister(id: String) {
        targetBounds.remove(id)
    }
}

val LocalWalkthroughRegistry = compositionLocalOf<WalkthroughRegistry?> { null }

fun Modifier.walkthroughTarget(id: String): Modifier = composed {
    val registry = LocalWalkthroughRegistry.current
    if (registry == null) {
        this
    } else {
        DisposableEffect(registry, id) {
            onDispose { registry.unregister(id) }
        }
        this.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.register(id, coords.boundsInRoot())
            }
        }
    }
}

object WalkthroughCatalog {

    val homeSlides: List<OnboardingSlideData> = listOf(
        OnboardingSlideData(
            kicker = "WELCOME TO MASJID MAP",
            title = "Prayer Times & Nearby Masjids",
            description = "Accurate astronomical prayer schedules, sunrise-to-sunset Nafl windows, a live Qibla compass, and nearby masjids with Iqamah & guided routes.",
            highlights = listOf("Salah & Nafl Arc", "Qibla & Adhan", "Masjid Directions")
        ),
        OnboardingSlideData(
            kicker = "READ, LISTEN & REFLECT",
            title = "Qur'an, Tafsirs & 21 Hadith Books",
            description = "Read Uthmani script with optional Tajwid highlights, tap any Arabic word for its root, explore 4 offline Tafsirs, and listen hands-free.",
            highlights = listOf("6 Translations", "4 Offline Tafsirs", "Full Recitations")
        ),
        OnboardingSlideData(
            kicker = "BUILT FOR ANYWHERE",
            title = "100% Offline & Daily Worship",
            description = "Download area map tiles, audio recitations, Tafsirs, and Hadith libraries in one tap—plus log daily Salah, Suhoor, Khatam goals, and Zakat privately.",
            highlights = listOf("Offline Packs", "Salah & Khatam", "Zakat & Duas")
        )
    )

    val masjidsSlides: List<OnboardingSlideData> = listOf(
        OnboardingSlideData(
            kicker = "MASJID DISCOVERY",
            title = "Interactive Map & Global Search",
            description = "Find nearby masjids around your live GPS or search any city worldwide—with walking and driving distances, wheelchair tags, and a clean list view.",
            highlights = listOf("OpenStreetMap", "Global Search", "Map & List")
        ),
        OnboardingSlideData(
            kicker = "LOCAL MASJID COMPANION",
            title = "Iqamah, Jumu'ah & Home Masjid",
            description = "Save custom Iqamah and Jumu'ah times, pin your Home Masjid for Leave-Now alerts, and enable automatic Do Not Disturb quiet mode on arrival.",
            highlights = listOf("Iqamah & Jumu'ah", "Leave-Now Alerts", "Geofence DND")
        ),
        OnboardingSlideData(
            kicker = "GUIDED NAVIGATION",
            title = "Qibla Compass & Offline Maps",
            description = "Cache local street tiles and masjid data before travel, switch seamlessly to offline routing, and check the real-time Qibla compass anytime.",
            highlights = listOf("Turn-by-Turn", "Qibla Compass", "Offline Area Map")
        )
    )

    val quranSlides: List<OnboardingSlideData> = listOf(
        OnboardingSlideData(
            kicker = "READ & NAVIGATE",
            title = "Uthmani Script & 6 Translations",
            description = "Browse all 114 Surahs or 30 Juz, search offline verses instantly, toggle Arabic-only Mushaf view, and switch among 6 classic English translations.",
            highlights = listOf("114 Surahs & 30 Juz", "6 Translations", "Mushaf Mode")
        ),
        OnboardingSlideData(
            kicker = "DEEP QUR'ANIC STUDY",
            title = "Tajwid, Word Roots & 4 Tafsirs",
            description = "Enable optional Tajwid color rules, tap any Arabic word to inspect its 3-letter root and grammar, and read 4 scholarly Tafsirs completely offline.",
            highlights = listOf("Tajwid Colors", "Word-by-Word Root", "4 Offline Tafsirs")
        ),
        OnboardingSlideData(
            kicker = "HANDS-FREE AUDIO",
            title = "3-Language Recitation Player",
            description = "Listen in Arabic, Urdu, or English with top Qaris inside a dedicated full-screen player featuring variable speed, auto-advance, and a sleep timer.",
            highlights = listOf("Arabic · Urdu · English", "Listening Page", "Sleep Timer")
        )
    )

    val hadithSlides: List<OnboardingSlideData> = listOf(
        OnboardingSlideData(
            kicker = "AUTHENTIC COLLECTIONS",
            title = "21 Classical Hadith Books",
            description = "Explore Sahih al-Bukhari, Sahih Muslim, Abu Dawud, Tirmidhi, Riyad as-Salihin, 40 Hadith Nawawi, and 15 more curated works.",
            highlights = listOf("Kutub al-Sittah", "Bilingual Text", "Isnad & Grading")
        ),
        OnboardingSlideData(
            kicker = "STUDY WITHOUT LIMITS",
            title = "Offline Search & Saved Bookmarks",
            description = "Search across cached Arabic and English narrations instantly, browse books by scholarly category, and star Hadiths to revisit anytime.",
            highlights = listOf("Offline Search", "Category Filters", "Saved Hadiths")
        ),
        OnboardingSlideData(
            kicker = "DAILY REMEMBRANCE",
            title = "One-Tap Packs & Adhkar",
            description = "Download the Essential Hadith Pack or individual books for travel, and open Morning & Evening Adhkar and the Tasbeeh counter right from the library.",
            highlights = listOf("Save Pack Offline", "Per-Book Cache", "Adhkar & Tasbeeh")
        )
    )

    val homeSteps: List<WalkthroughStep> = listOf(
        WalkthroughStep(
            id = "prayer_hero",
            badge = "Salah & Schedule",
            title = "Live Prayer Times & Date Scrubber",
            description = "Track your active prayer countdown and all six daily times. Use the ‹, +7d, and › buttons to preview upcoming schedules.",
            scrollKey = "top"
        ),
        WalkthroughStep(
            id = "download_all",
            badge = "Offline Ready",
            title = "Download Everything for Offline Use",
            description = "Tap this icon to save street maps, all 6 Qur'an translations, all 4 Tafsirs, full recitations, 21 Hadith books, and Adhan alerts—or pick just what you want. It hides once everything is downloaded.",
            scrollKey = "top"
        ),
        WalkthroughStep(
            id = "salah_record",
            badge = "Daily Worship",
            title = "Today's Salah & Worship Tracker",
            description = "Tap any prayer chip to cycle In Masjid, On Time, Late, or Qada—or open the card for Suhoor, Tahajjud windows, and Qur'an Khatam tracking.",
            scrollKey = "salah_record"
        ),
        WalkthroughStep(
            id = "quick_dock",
            badge = "Essential Tools",
            title = "Qibla, Adhkar, Zakat & Guides",
            description = "Open the live offline Qibla compass, daily Adhkar & haptic Tasbeeh counter, Zakat calculator, or step-by-step Wudu, Salah & Umrah guides.",
            scrollKey = "quick_dock"
        ),
        WalkthroughStep(
            id = "solar_horizon",
            badge = "Nafl Safety",
            title = "Sun Horizon & Nafl Windows",
            description = "Follow the sun's arc from Sunrise to Sunset and check Tulu', Zawal, and Ghuroob windows so you always know when Nafl prayer is safe.",
            scrollKey = "solar_horizon"
        ),
        WalkthroughStep(
            id = "nav_masjids",
            badge = "Masjid Map",
            title = "Nearby Masjids & Guided Routes",
            description = "Browse nearby masjids on the map or list, pin your Home Masjid for Iqamah & leave-now reminders, and launch turn-by-turn walking or driving directions."
        ),
        WalkthroughStep(
            id = "nav_quran",
            badge = "Qur'an & Tafsir",
            title = "Qur'an Reader, Tafsirs & Listening Mode",
            description = "Read 114 Surahs with optional Tajwid colors, tap any Arabic word for root & grammar breakdown, open offline Tafsirs, or enjoy the dedicated audio player."
        ),
        WalkthroughStep(
            id = "nav_hadith",
            badge = "Hadith Library",
            title = "21 Authentic Hadith Books",
            description = "Browse and search Sahih al-Bukhari, Muslim, Riyad as-Salihin, and 18 more collections—completely offline once downloaded."
        ),
        WalkthroughStep(
            id = "settings_button",
            badge = "Personalize",
            title = "Arabic Fonts, Alerts & Widget",
            description = "Switch Arabic & English fonts, adjust reading sizes, enable Tajwid highlights, configure Adhan wake-up alerts, or replay any tab's guide anytime.",
            scrollKey = "top"
        )
    )

    val masjidsSteps: List<WalkthroughStep> = listOf(
        WalkthroughStep(
            id = "masjid_search_bar",
            badge = "Global Search",
            title = "Search Masjids & Cities",
            description = "Type any masjid name or city anywhere in the world, or pan the map and tap 'Search this area' to discover new mosques."
        ),
        WalkthroughStep(
            id = "masjid_view_mode_toggle",
            badge = "Map & List",
            title = "Switch Between Map & List",
            description = "Toggle between the interactive OpenStreetMap view and a sorted list showing distances, road travel times, and next prayer badges."
        ),
        WalkthroughStep(
            id = "masjid_qibla_chip",
            badge = "Qibla Direction",
            title = "Live Sensor Qibla Compass",
            description = "Open the calibrated offline Qibla compass anytime to check exact Kaaba bearing and distance from your current location.",
            scrollKey = "masjid_qibla"
        ),
        WalkthroughStep(
            id = "masjid_favorites_chip",
            badge = "Starred Masjids",
            title = "Filter to Your Favorite Masjids",
            description = "Star any masjid in its prayer sheet to pin it to your Favorites and quickly filter the map to places you pray often.",
            scrollKey = "masjid_favorites"
        ),
        WalkthroughStep(
            id = "masjid_wheelchair_chip",
            badge = "Accessibility",
            title = "Wheelchair-Accessible Filter",
            description = "Tap Accessible to show only masjids marked with step-free wheelchair access in OpenStreetMap data.",
            scrollKey = "masjid_wheelchair"
        ),
        WalkthroughStep(
            id = "masjids_save_offline_chip",
            badge = "Offline Maps",
            title = "Save Area Map & Libraries Offline",
            description = "Cache surrounding street tiles and masjid locations so browsing and routing work even without mobile signal.",
            scrollKey = "masjid_save_offline"
        ),
        WalkthroughStep(
            id = "masjid_radius_chip",
            badge = "Search Radius & Pins",
            title = "Adjust Radius, Iqamah & Routes",
            description = "Tap to cycle 5–25 km search radius, and tap any masjid pin on the map for Iqamah & Jumu'ah times, Home Masjid alerts, and turn-by-turn routes.",
            scrollKey = "masjid_radius"
        ),
        WalkthroughStep(
            id = "masjid_recenter_fab",
            badge = "Live GPS",
            title = "Re-Center on Your Location",
            description = "Snap back to your live GPS coordinates anytime—or tap to enable location permission and load mosques right around you."
        )
    )

    val quranSteps: List<WalkthroughStep> = listOf(
        WalkthroughStep(
            id = "quran_search_input",
            badge = "Quick Search",
            title = "Search Surahs & Offline Verses",
            description = "Filter all 114 Surahs by English, meaning, Arabic name, or number—or search words across any Surahs you have cached offline.",
            scrollKey = "quran_index"
        ),
        WalkthroughStep(
            id = "quran_browse_modes",
            badge = "Navigation",
            title = "Browse Surahs, 30 Juz & Bookmarks",
            description = "Switch cleanly between the 114 Surahs list, 30 Juz starting points, and your saved offline Ayah bookmarks.",
            scrollKey = "quran_index"
        ),
        WalkthroughStep(
            id = "quran_status_strip",
            badge = "Offline & Audio",
            title = "Offline Progress, Reciter & Save All",
            description = "See how many Surahs & audio files are cached, filter to offline-ready chapters, switch reciters, or tap Save All to download the entire Qur'an text.",
            scrollKey = "quran_index"
        ),
        WalkthroughStep(
            id = "quran_reader_top_actions",
            badge = "Translations & Mushaf",
            title = "6 Translations & Arabic-Only Mushaf",
            description = "Tap the book icon for distraction-free Arabic-only Mushaf reading, or tap the translation button to switch among Sahih International, Pickthall, Yusuf Ali, Clear Qur'an & more.",
            scrollKey = "quran_reader"
        ),
        WalkthroughStep(
            id = "quran_reader_audio_bar",
            badge = "Recitation & Player",
            title = "3-Language Recitations & Listening Page",
            description = "Pick Arabic, Urdu, or English audio and choose your Qari. Tap Listen (or any verse's play icon) to open the full-screen Listening Page with speed control & sleep timer, or tap Save Audio.",
            scrollKey = "quran_reader"
        ),
        WalkthroughStep(
            id = "quran_tajwid_toggle",
            badge = "Optional Tajwid",
            title = "Toggle Color-Coded Tajwid Rules",
            description = "Off by default—tap Tajwid whenever you want subtle rule highlights for Ghunnah, Qalqalah, Madd, Idgham, and Ikhfa directly in the Arabic text.",
            scrollKey = "quran_reader_tajwid"
        ),
        WalkthroughStep(
            id = "quran_verse_arabic_1",
            badge = "Word Analysis",
            title = "Tap Any Arabic Word for Its Root",
            description = "Tap any word inside a verse to open an interactive breakdown showing its 3-letter Arabic root, transliteration, English gloss, and grammar cues.",
            scrollKey = "quran_reader_ayah1"
        ),
        WalkthroughStep(
            id = "tafsir_ayah_1",
            badge = "Offline Tafsir",
            title = "4 Scholarly Tafsirs for Every Ayah",
            description = "Tap Tafsir under any verse to read Ibn Kathir, Ma'arif-ul-Qur'an, Al-Jalalayn, or Arabic Al-Muyassar—with one-tap full offline download inside the sheet.",
            scrollKey = "quran_reader_tafsir1"
        )
    )

    val hadithSteps: List<WalkthroughStep> = listOf(
        WalkthroughStep(
            id = "hadith_book_search_input",
            badge = "Library Search",
            title = "Search 21 Books & Cached Hadiths",
            description = "Search collections by title or compiler, or type any topic to search across all Hadith narrations downloaded on your device.",
            scrollKey = "hadith_top"
        ),
        WalkthroughStep(
            id = "hadith_essential_pack_button",
            badge = "One-Tap Offline",
            title = "Save the Essential Hadith Pack",
            description = "Download core Hadith collections in one tap so chapters, Arabic text, chains, and grading open instantaneously offline.",
            scrollKey = "hadith_top"
        ),
        WalkthroughStep(
            id = "hadith_open_adhkar_chip",
            badge = "Daily Sunnah",
            title = "Morning & Evening Adhkar & Tasbeeh",
            description = "Jump straight to authentic Morning, Evening, and After-Salah Adhkar alongside the haptic Tasbeeh counter.",
            scrollKey = "hadith_adhkar"
        ),
        WalkthroughStep(
            id = "hadith_saved_chip",
            badge = "Personal Collection",
            title = "Starred Hadith Bookmarks",
            description = "Tap Bookmark on any narration inside a book to save and review it here offline whenever you need.",
            scrollKey = "hadith_saved"
        ),
        WalkthroughStep(
            id = "hadith_categories_group",
            badge = "Scholarly Groups",
            title = "Filter by Kutub al-Sittah & More",
            description = "Narrow down the 21 collections by The Six Canonical Books, Muwatta & Musnad, or Adab & Forty Hadith works.",
            scrollKey = "hadith_categories"
        ),
        WalkthroughStep(
            id = "hadith_first_book_card",
            badge = "Chapters & Caching",
            title = "Explore Chapters or Cache Single Books",
            description = "Tap any collection to browse its chapters and bilingual narrations, or tap its cloud icon to save just that book offline.",
            scrollKey = "hadith_books"
        )
    )

    val steps: List<WalkthroughStep> = homeSteps

    fun slidesFor(tab: MainTab): List<OnboardingSlideData> = when (tab) {
        MainTab.HOME -> homeSlides
        MainTab.MASJIDS -> masjidsSlides
        MainTab.QURAN -> quranSlides
        MainTab.HADITH -> hadithSlides
    }

    fun stepsFor(tab: MainTab, isEverythingDownloaded: Boolean): List<WalkthroughStep> = when (tab) {
        MainTab.HOME -> homeSteps.filter { !(it.id == "download_all" && isEverythingDownloaded) }
        MainTab.MASJIDS -> masjidsSteps.filter { !(it.id == "masjids_save_offline_chip" && isEverythingDownloaded) }
        MainTab.QURAN -> quranSteps
        MainTab.HADITH -> hadithSteps
    }
}
