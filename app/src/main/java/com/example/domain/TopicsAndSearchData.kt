package com.example.domain

data class TopicVerseHighlight(
    val surahNumber: Int,
    val ayahNumber: Int,
    val arabicText: String,
    val englishText: String,
    val reflectionNote: String
)

data class TopicSituation(
    val id: String,
    val title: String,
    val subtitle: String,
    val arabicTitle: String,
    val relatedDuaCategory: DuaSituationCategory,
    val verses: List<TopicVerseHighlight>,
    val hadiths: List<HadithEntry>
)

data class GlobalSearchResults(
    val query: String = "",
    val surahs: List<SurahInfo> = emptyList(),
    val quranVerses: List<QuranSearchHit> = emptyList(),
    val hadiths: List<HadithSearchHit> = emptyList(),
    val duas: List<SituationalDua> = emptyList(),
    val topics: List<TopicSituation> = emptyList(),
    val isSearchingDeep: Boolean = false
) {
    val isEmpty: Boolean
        get() = surahs.isEmpty() &&
            quranVerses.isEmpty() &&
            hadiths.isEmpty() &&
            duas.isEmpty() &&
            topics.isEmpty()
}

object TopicsCatalog {

    val topics: List<TopicSituation> = listOf(
        TopicSituation(
            id = "peace_anxiety",
            title = "Peace & Anxiety",
            subtitle = "Finding serenity when the heart feels heavy",
            arabicTitle = "السكينة والطمأنينة",
            relatedDuaCategory = DuaSituationCategory.HARDSHIP_GUIDANCE,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 13,
                    ayahNumber = 28,
                    arabicText = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
                    englishText = "Unquestionably, by the remembrance of Allah do hearts find rest.",
                    reflectionNote = "Ar-Ra'd (13:28) — Inner stillness begins with turning the heart toward dhikr."
                ),
                TopicVerseHighlight(
                    surahNumber = 94,
                    ayahNumber = 5,
                    arabicText = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
                    englishText = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
                    reflectionNote = "Ash-Sharh (94:5–6) — Ease is woven alongside difficulty, never delayed forever."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_anxiety_1",
                    numberLabel = "Muslim 2723",
                    bookTitle = "Sahih Muslim",
                    chapterTitle = "Remembrance & Supplication",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ",
                    narrator = "Anas ibn Malik (RA)",
                    englishText = "The Prophet (SAW) used to seek refuge with Allah from anxiety, sorrow, helplessness, and distress.",
                    grade = "Sahih",
                    reference = "Riyad as-Salihin / Bukhari 6369"
                )
            )
        ),
        TopicSituation(
            id = "gratitude_shukr",
            title = "Gratitude & Shukr",
            subtitle = "Noticing blessings in ordinary moments",
            arabicTitle = "الشكر والحمد",
            relatedDuaCategory = DuaSituationCategory.DAILY_HOME,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 14,
                    ayahNumber = 7,
                    arabicText = "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ",
                    englishText = "If you are grateful, I will surely increase you [in favor].",
                    reflectionNote = "Ibrahim (14:7) — Gratitude multiplies both inward contentment and outward blessing."
                ),
                TopicVerseHighlight(
                    surahNumber = 55,
                    ayahNumber = 13,
                    arabicText = "فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ",
                    englishText = "So which of the favors of your Lord would you deny?",
                    reflectionNote = "Ar-Rahman (55:13) — A gentle refrain inviting awe at every breath."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_shukr_1",
                    numberLabel = "Muslim 2999",
                    bookTitle = "Sahih Muslim",
                    chapterTitle = "Asceticism & Softening Hearts",
                    arabicText = "عَجَبًا لِأَمْرِ الْمُؤْمِنِ إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ",
                    narrator = "Suhayb al-Rumi (RA)",
                    englishText = "Wondrous is the affair of the believer, for all of it is good: if blessed with ease, he is grateful; if tested with hardship, he is patient.",
                    grade = "Sahih",
                    reference = "Sahih Muslim 2999"
                )
            )
        ),
        TopicSituation(
            id = "forgiveness_tawbah",
            title = "Forgiveness & Tawbah",
            subtitle = "Starting fresh with Allah's boundless mercy",
            arabicTitle = "التوبة والمغفرة",
            relatedDuaCategory = DuaSituationCategory.HARDSHIP_GUIDANCE,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 39,
                    ayahNumber = 53,
                    arabicText = "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا",
                    englishText = "Do not despair of the mercy of Allah. Indeed, Allah forgives all sins.",
                    reflectionNote = "Az-Zumar (39:53) — No mistake places you beyond the reach of His mercy."
                ),
                TopicVerseHighlight(
                    surahNumber = 3,
                    ayahNumber = 135,
                    arabicText = "وَمَن يَغْفِرُ الذُّنُوبَ إِلَّا اللَّهُ",
                    englishText = "And who can forgive sins except Allah?",
                    reflectionNote = "Aal 'Imran (3:135) — Turning back sincerely restores clarity immediately."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_tawbah_1",
                    numberLabel = "Bukhari 6307",
                    bookTitle = "Sahih al-Bukhari",
                    chapterTitle = "Supplications",
                    arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ",
                    narrator = "Shaddad ibn Aws (RA)",
                    englishText = "Whoever recites the Master Supplication for Forgiveness (Sayyid al-Istighfar) with certainty during the day or night and dies before the next shall enter Paradise.",
                    grade = "Sahih",
                    reference = "Sahih al-Bukhari 6306"
                )
            )
        ),
        TopicSituation(
            id = "family_parents",
            title = "Family & Parents",
            subtitle = "Mercy, honor, and tenderness at home",
            arabicTitle = "بر الوالدين والأسرة",
            relatedDuaCategory = DuaSituationCategory.DAILY_HOME,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 17,
                    ayahNumber = 24,
                    arabicText = "وَقُل رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
                    englishText = "And say: 'My Lord, have mercy upon them as they brought me up [when I was] small.'",
                    reflectionNote = "Al-Isra (17:24) — Lowering the wing of humility toward parents."
                ),
                TopicVerseHighlight(
                    surahNumber = 25,
                    ayahNumber = 74,
                    arabicText = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ",
                    englishText = "Our Lord, grant us from among our spouses and offspring comfort to our eyes.",
                    reflectionNote = "Al-Furqan (25:74) — A prophetic prayer for righteous, loving households."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_family_1",
                    numberLabel = "Tirmidhi 3895",
                    bookTitle = "Jami' at-Tirmidhi",
                    chapterTitle = "Virtues",
                    arabicText = "خَيْرُكُمْ خَيْرُكُمْ لِأَهْلِهِ وَأَنَا خَيْرُكُمْ لِأَهْلِي",
                    narrator = "Aishah (RA)",
                    englishText = "The best of you are those who are best to their families, and I am the best of you to my family.",
                    grade = "Sahih",
                    reference = "Jami' at-Tirmidhi 3895"
                )
            )
        ),
        TopicSituation(
            id = "rizq_provision",
            title = "Rizq & Provision",
            subtitle = "Lawful livelihood, barakah, and reliance",
            arabicTitle = "الرزق والتوكل",
            relatedDuaCategory = DuaSituationCategory.DAILY_HOME,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 65,
                    ayahNumber = 3,
                    arabicText = "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ",
                    englishText = "And whoever relies upon Allah — then He is sufficient for him.",
                    reflectionNote = "At-Talaq (65:2–3) — Taqwa and reliance open doors from where one never expected."
                ),
                TopicVerseHighlight(
                    surahNumber = 28,
                    ayahNumber = 24,
                    arabicText = "رَبِّ إِنِّي لِمَا أَنزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ",
                    englishText = "My Lord, indeed I am, for whatever good You would send down to me, in need.",
                    reflectionNote = "Al-Qasas (28:24) — Musa's (AS) humble dua before Allah transformed his state."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_rizq_1",
                    numberLabel = "Ibn Majah 925",
                    bookTitle = "Sunan Ibn Majah",
                    chapterTitle = "Morning Supplications",
                    arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا وَعَمَلًا مُتَقَبَّلًا",
                    narrator = "Umm Salamah (RA)",
                    englishText = "Every morning after Fajr, the Prophet (SAW) asked Allah for beneficial knowledge, pure provision, and accepted deeds.",
                    grade = "Sahih",
                    reference = "Sunan Ibn Majah 925"
                )
            )
        ),
        TopicSituation(
            id = "patience_trials",
            title = "Patience & Trials",
            subtitle = "Steadfastness during loss, delay, or testing",
            arabicTitle = "الصبر والثبات",
            relatedDuaCategory = DuaSituationCategory.HARDSHIP_GUIDANCE,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 2,
                    ayahNumber = 153,
                    arabicText = "يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ۚ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
                    englishText = "O you who believe, seek help through patience and prayer. Indeed, Allah is with the patient.",
                    reflectionNote = "Al-Baqarah (2:153) — Prayer anchors the soul when circumstances shift."
                ),
                TopicVerseHighlight(
                    surahNumber = 2,
                    ayahNumber = 286,
                    arabicText = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
                    englishText = "Allah does not charge a soul except [with that within] its capacity.",
                    reflectionNote = "Al-Baqarah (2:286) — You have been given the strength to carry today."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_patience_1",
                    numberLabel = "Bukhari 5641",
                    bookTitle = "Sahih al-Bukhari",
                    chapterTitle = "Patients",
                    arabicText = "مَا يُصِيبُ الْمُسْلِمَ مِنْ نَصَبٍ وَلَا وَصَبٍ وَلَا هَمٍّ إِلَّا كَفَّرَ اللَّهُ بِهَا مِنْ خَطَايَاهُ",
                    narrator = "Abu Hurayrah (RA)",
                    englishText = "No fatigue, illness, sorrow, or worry befalls a believer—not even the prick of a thorn—except that Allah expiates sins through it.",
                    grade = "Sahih",
                    reference = "Sahih al-Bukhari 5641"
                )
            )
        ),
        TopicSituation(
            id = "travel_protection",
            title = "Travel & Protection",
            subtitle = "Duas and verses for safe journeys & shelter",
            arabicTitle = "السفر والحفظ",
            relatedDuaCategory = DuaSituationCategory.TRAVEL_WEATHER,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 12,
                    ayahNumber = 64,
                    arabicText = "فَاللَّهُ خَيْرٌ حَافِظًا ۖ وَهُوَ أَرْحَمُ الرَّاحِمِينَ",
                    englishText = "But Allah is the best guardian, and He is the most merciful of the merciful.",
                    reflectionNote = "Yusuf (12:64) — Ya'qub's (AS) words of trust as his sons departed."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_travel_1",
                    numberLabel = "Muslim 1342",
                    bookTitle = "Sahih Muslim",
                    chapterTitle = "Pilgrimage & Travel",
                    arabicText = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ",
                    narrator = "Ibn Umar (RA)",
                    englishText = "When setting out on a journey, the Prophet (SAW) glorified Allah for subjugating the mount and asked for righteousness and safety.",
                    grade = "Sahih",
                    reference = "Sahih Muslim 1342"
                )
            )
        ),
        TopicSituation(
            id = "healing_shifa",
            title = "Healing & Shifa",
            subtitle = "Comfort for body and spirit in illness",
            arabicTitle = "الشفاء والعافية",
            relatedDuaCategory = DuaSituationCategory.HARDSHIP_GUIDANCE,
            verses = listOf(
                TopicVerseHighlight(
                    surahNumber = 26,
                    ayahNumber = 80,
                    arabicText = "وَإِذَا مَرِضْتُ فَهُوَ يَشْفِينِ",
                    englishText = "And when I am ill, it is He who cures me.",
                    reflectionNote = "Ash-Shu'ara (26:80) — Ibrahim's (AS) adab: attributing healing solely to Allah."
                ),
                TopicVerseHighlight(
                    surahNumber = 17,
                    ayahNumber = 82,
                    arabicText = "وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ",
                    englishText = "And We send down of the Qur'an that which is healing and mercy for the believers.",
                    reflectionNote = "Al-Isra (17:82) — The Qur'an itself is shifa for hearts."
                )
            ),
            hadiths = listOf(
                HadithEntry(
                    id = "topic_shifa_1",
                    numberLabel = "Bukhari 5743",
                    bookTitle = "Sahih al-Bukhari",
                    chapterTitle = "Medicine",
                    arabicText = "أَذْهِبِ الْبَاسَ رَبَّ النَّاسِ اشْفِ وَأَنْتَ الشَّافِي",
                    narrator = "Aishah (RA)",
                    englishText = "Remove the harm, O Lord of mankind, and heal—for You are the Healer; there is no healing except Your healing.",
                    grade = "Sahih",
                    reference = "Sahih al-Bukhari 5743"
                )
            )
        )
    )

    fun searchTopics(query: String): List<TopicSituation> {
        val q = query.trim()
        if (q.isEmpty()) return topics
        return topics.filter { topic ->
            topic.title.contains(q, ignoreCase = true) ||
                topic.subtitle.contains(q, ignoreCase = true) ||
                topic.arabicTitle.contains(q) ||
                topic.verses.any {
                    it.englishText.contains(q, ignoreCase = true) ||
                        it.reflectionNote.contains(q, ignoreCase = true) ||
                        it.arabicText.contains(q)
                } ||
                topic.hadiths.any {
                    it.englishText.contains(q, ignoreCase = true) ||
                        it.arabicText.contains(q)
                }
        }
    }
}
