@file:Suppress("MagicNumber") // calendar arithmetic constants

package org.tlife.electronicpolicy.feature.auth.domain.model

import kotlin.time.Instant

/**
 * A calendar date in the Gregorian (CE) calendar, used for the date of birth. Plain numbers on purpose:
 * the app has no date library and only needs validation, ordering and the ISO text sent to the API.
 */
data class BirthDate(val year: Int, val month: Int, val day: Int) : Comparable<BirthDate> {
    val isRealDate: Boolean
        get() = year > 0 && month in 1..12 && day in 1..daysInMonth(year, month)

    /** yyyy-MM-dd, CE (the format sent to the API). */
    fun toIso(): String =
        "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-" +
            day.toString().padStart(2, '0')

    override fun compareTo(other: BirthDate): Int =
        compareValuesBy(this, other, BirthDate::year, BirthDate::month, BirthDate::day)

    /** Days since 1970-01-01 (proleptic Gregorian, Howard Hinnant's days_from_civil). */
    fun toEpochDay(): Long {
        val y = if (month <= 2) year - 1L else year.toLong()
        val era = y.floorDiv(400L)
        val yoe = y - era * 400
        val mp = if (month > 2) month - 3 else month + 9
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }

    companion object {
        /** Howard Hinnant's civil_from_days. */
        fun fromEpochDay(epochDay: Long): BirthDate {
            val z = epochDay + 719_468
            val era = z.floorDiv(146_097L)
            val doe = z - era * 146_097
            val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
            val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
            val year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
            return BirthDate(year, month, day)
        }

        /** From a UTC epoch in milliseconds, as a Material date picker returns it. */
        fun fromUtcMillis(millis: Long): BirthDate = fromEpochDay(millis.floorDiv(86_400_000L))

        /** Today in Thailand (UTC+7), where the customers live. */
        fun today(now: Instant): BirthDate = fromEpochDay((now.epochSeconds + 7 * 3_600L).floorDiv(86_400L))

        fun daysInMonth(year: Int, month: Int): Int =
            when (month) {
                2 -> if (isLeap(year)) 29 else 28
                4, 6, 9, 11 -> 30
                else -> 31
            }

        private fun isLeap(year: Int) = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
    }
}
