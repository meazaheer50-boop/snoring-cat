package com.dailydua.tracker.data

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Islamic date from the Umm al-Qura calendar that Android carries, so it needs no internet.
 * [adjust] days move it to match the local moon sighting.
 */
object IslamicDate {
    private val months = listOf(
        "Muharram", "Safar", "Rabi\u2019 al-Awwal", "Rabi\u2019 al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Sha\u2019ban", "Ramadan", "Shawwal", "Dhul Qa\u2019dah", "Dhul Hijjah",
    )

    fun text(day: LocalDate, adjust: Int): String = runCatching {
        val h = HijrahDate.from(day.plusDays(adjust.toLong()))
        "${h.get(ChronoField.DAY_OF_MONTH)} ${months[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)}"
    }.getOrDefault("") // outside the years the calendar covers
}
