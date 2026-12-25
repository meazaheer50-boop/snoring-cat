package com.dailydua.tracker.data

enum class TimeOfDay { MORNING, EVENING, ANYTIME }

/** One recited line, shown from [startMs] in the audio. */
data class DuaLine(
    val startMs: Long,
    val arabic: String,
    val translation: String = "",
    /** Step name shown above the line, for guides such as the Janazah prayer. */
    val heading: String? = null,
)

data class Dua(
    val id: String,
    val title: String,
    val tag: String,
    val time: TimeOfDay,
    val arabic: String = "",
    val transliteration: String = "",
    val translation: String = "",
    /** Long duas shown line by line, in sync with the audio. */
    val lines: List<DuaLine> = emptyList(),
    /** File name under assets/audio, if a recording is bundled. */
    val audioAsset: String? = null,
    val source: String? = null,
    /** Heading used to group longer or topical duas on the Today screen. */
    val category: String? = null,
    /** How many times it is recited; above 1 the sheet shows a tap counter. */
    val repeat: Int = 1,
)

/** Sample content only. Review and replace with verified duas before release. */
object SampleDuas {
    val all = listOf(
        Dua(
            id = "waking", title = "Upon waking up", tag = "Alhamdu lillahil-ladhi ahyana", time = TimeOfDay.MORNING,
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            transliteration = "Alhamdu lillahil-ladhi ahyana ba’da ma amatana wa ilayhin-nushur",
            translation = "All praise is for Allah who gave us life after causing us to die, and to Him is the return.",
            source = "Bukhari 6312.",
        ),
        Dua(
            id = "leaving", title = "Leaving the house", tag = "Bismillah, tawakkaltu ʿala-llah", time = TimeOfDay.MORNING,
            arabic = "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            transliteration = "Bismillah, tawakkaltu ’alallah, la hawla wa la quwwata illa billah",
            translation = "In the name of Allah, I place my trust in Allah. There is no might and no power except with Allah.",
            source = "Abu Dawud 5095, Tirmidhi 3426.",
        ),
        Dua(
            id = "before-eating", title = "Before eating", tag = "Bismillah", time = TimeOfDay.MORNING,
            arabic = "بِسْمِ اللَّهِ",
            transliteration = "Bismillah",
            translation = "In the name of Allah.",
            source = "“Say the name of Allah, eat with your right hand and eat from what is near you.” Bukhari 5376.",
        ),
        Dua(
            id = "after-eating", title = "After eating", tag = "Alhamdulillah", time = TimeOfDay.EVENING,
            arabic = "الْحَمْدُ لِلَّهِ",
            transliteration = "Alhamdulillah",
            translation = "All praise is for Allah.",
            source = "Allah is pleased with a servant who eats or drinks and praises Him for it. Muslim 2734.",
        ),
        Dua(
            id = "sleep", title = "Before sleeping", tag = "Bismika-llahumma amutu wa ahya", time = TimeOfDay.EVENING,
            arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            transliteration = "Bismika Allahumma amutu wa ahya",
            translation = "In Your name, O Allah, I die and I live.",
            source = "Bukhari 6324.",
        ),
        Dua(
            id = "qunoot", title = "Dua al-Qunoot", tag = "Mishary Al-Afasy · 11 min", time = TimeOfDay.ANYTIME,
            lines = QunootData.lines,
            audioAsset = "qunoot.mp3",
            source = "The text follows this recitation and was typed by ear, so small spelling differences are possible.",
            category = "Listen and follow along",
        ),
        Dua(
            id = "khatm", title = "Dua on completing the Quran", tag = "Mishary Al-Afasy · 17 min", time = TimeOfDay.ANYTIME,
            lines = KhatmData.lines,
            audioAsset = "khatm.mp3",
            category = "Listen and follow along",
            source = "The Arabic follows this recitation and is shown without vowel marks. The English is a working translation, not a scholarly one.",
        ),
        Dua(
            id = "waqiah", title = "Surah Al-Waqi\u2019ah", tag = "Mishary Al-Afasy · 14 min · 96 verses", time = TimeOfDay.ANYTIME,
            lines = WaqiahData.lines,
            audioAsset = "waqiah.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "mulk", title = "Surah Al-Mulk", tag = "Recitation · 9 min · 30 verses", time = TimeOfDay.ANYTIME,
            lines = MulkData.lines,
            audioAsset = "mulk.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "kahf", title = "Surah Al-Kahf", tag = "Recitation · 33 min · 110 verses", time = TimeOfDay.ANYTIME,
            lines = KahfData.lines,
            audioAsset = "kahf.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "yasin", title = "Surah Ya-Sin", tag = "Recitation · 18 min · 83 verses", time = TimeOfDay.ANYTIME,
            lines = YasinData.lines,
            audioAsset = "yasin.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "rahman", title = "Surah Ar-Rahman", tag = "Recitation · 11 min · 78 verses", time = TimeOfDay.ANYTIME,
            lines = RahmanData.lines,
            audioAsset = "rahman.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "dhuha", title = "Surah Ad-Dhuha", tag = "Recitation · 1 min · 11 verses", time = TimeOfDay.ANYTIME,
            lines = DhuhaData.lines,
            audioAsset = "dhuha.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "ikhlas", title = "Surah Al-Ikhlas", tag = "Recitation · under 1 min · 4 verses", time = TimeOfDay.ANYTIME,
            lines = IkhlasData.lines,
            audioAsset = "ikhlas.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "nas", title = "Surah An-Nas", tag = "Recitation · 1 min · 6 verses", time = TimeOfDay.ANYTIME,
            lines = NasData.lines,
            audioAsset = "nas.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "fatihah", title = "Surah Al-Fatihah", tag = "Recitation \u00b7 1 min \u00b7 7 verses", time = TimeOfDay.ANYTIME,
            lines = FatihahData.lines,
            audioAsset = "fatihah.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "baqarah-end", title = "Last two verses of Al-Baqarah", tag = "Recitation \u00b7 2 min \u00b7 2 verses", time = TimeOfDay.ANYTIME,
            lines = BaqarahEndData.lines,
            audioAsset = "baqarah-end.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "kafirun", title = "Surah Al-Kafirun", tag = "Recitation \u00b7 1 min \u00b7 6 verses", time = TimeOfDay.ANYTIME,
            lines = KafirunData.lines,
            audioAsset = "kafirun.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "falaq", title = "Surah Al-Falaq", tag = "Recitation \u00b7 1 min \u00b7 5 verses", time = TimeOfDay.ANYTIME,
            lines = FalaqData.lines,
            audioAsset = "falaq.mp3",
            category = "Listen and follow along",
            source = "Arabic: Tanzil (Uthmani). English: Saheeh International. Recitation: Mishary Al-Afasy. Verse start times were matched to the recording.",
        ),
        Dua(
            id = "names99", title = "The 99 Names of Allah", tag = "Arabic and English · 99 names", time = TimeOfDay.ANYTIME,
            lines = NamesData.lines,
            audioAsset = "names99.m4a",
            category = "Listen and follow along",
            source = "The names follow the list in Tirmidhi 3507, plus Al-Ahad as recited. Scholars differ on whether that list is part of the hadith. Each name lights up as it is recited.",
        ),
        Dua(
            id = "janazah", title = "Janazah prayer guide", tag = "4 takbirs · what to recite", time = TimeOfDay.ANYTIME,
            lines = JanazahData.lines,
            category = "Janazah prayer",
            source = "Al-Fatiha is from the Uthmani text. The salawat and the duas after the third takbir follow well-known narrations (Bukhari 3370, Ibn Majah 1498, Muslim 963). Scholars differ on some details, so follow your local imam.",
        ),
    ) + Adhkar.tasbih + Adhkar.all + LifeDuas.all + MoreDuas.all
}
