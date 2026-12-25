package com.dailydua.tracker.data

import com.dailydua.tracker.platform.todayEpochDay

/** A calendar day, counted from 1 January 1970, so the shared code needs no Android or iOS date classes. */
data class Day(val epoch: Long) {
    fun plusDays(n: Long) = Day(epoch + n)
    fun minusDays(n: Long) = Day(epoch - n)

    /** Year, month (1-12) and day of the month. */
    private fun parts(): Triple<Int, Int, Int> {
        val z = epoch + 719468
        val era = z.floorDiv(146097L)
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
        return Triple((yoe + era * 400 + if (month <= 2) 1 else 0).toInt(), month, (doy - (153 * mp + 2) / 5 + 1).toInt())
    }

    /** ISO form such as 2026-12-26. Saved progress is keyed by this text, so it must not change. */
    override fun toString(): String {
        val (y, m, d) = parts()
        return "${y.toString().padStart(4, '0')}-${two(m)}-${two(d)}"
    }

    /** Short English form such as "Sat 26 Dec". */
    fun short(): String {
        val (_, m, d) = parts()
        return "${WEEK[(epoch + 3).mod(7L).toInt()]} $d ${MONTHS[m - 1]}"
    }

    companion object {
        private val WEEK = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        fun today() = Day(todayEpochDay())

        fun of(year: Int, month: Int, day: Int): Day {
            val y = (if (month <= 2) year - 1 else year).toLong()
            val era = y.floorDiv(400L)
            val yoe = y - era * 400
            val doy = (153 * (if (month > 2) month - 3 else month + 9) + 2) / 5 + day - 1
            return Day(era * 146097 + yoe * 365 + yoe / 4 - yoe / 100 + doy - 719468)
        }

        /** Reads the ISO form; null when the text is not a day. */
        fun parse(s: String): Day? {
            val p = s.split('-').map { it.toIntOrNull() ?: return null }
            return if (p.size == 3) of(p[0], p[1], p[2]) else null
        }
    }
}

/** Two digits, such as 07. */
fun two(n: Int): String = n.toString().padStart(2, '0')
