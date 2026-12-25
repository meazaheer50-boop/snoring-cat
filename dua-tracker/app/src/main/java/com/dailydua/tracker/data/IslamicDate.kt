package com.dailydua.tracker.data

import com.dailydua.tracker.platform.hijri

/**
 * Islamic date from the Umm al-Qura calendar that the phone carries, so it needs no internet.
 * [adjust] days move it to match the local moon sighting.
 */
object IslamicDate {
    private val months = listOf(
        "Muharram", "Safar", "Rabi\u2019 al-Awwal", "Rabi\u2019 al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Sha\u2019ban", "Ramadan", "Shawwal", "Dhul Qa\u2019dah", "Dhul Hijjah",
    )

    fun text(day: Day, adjust: Int): String {
        val (y, m, d) = hijri(day.epoch + adjust) ?: return "" // outside the years the calendar covers
        return "$d ${months[m - 1]} $y"
    }
}
