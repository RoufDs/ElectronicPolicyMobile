@file:Suppress("MagicNumber") // date / currency constants

package org.tlife.electronicpolicy.core.common.format

import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.Instant

/** Offset between the Christian era and the Buddhist era shown to customers. */
const val BUDDHIST_ERA_OFFSET = 543

private const val SECONDS_PER_HOUR = 3_600L
private const val SECONDS_PER_DAY = 86_400L
private const val SECONDS_PER_MINUTE = 60L
private const val THAILAND_UTC_OFFSET_HOURS = 7L
private const val MORNING_END_HOUR = 12
private const val AFTERNOON_END_HOUR = 17

/** Time of day used for the Home greeting. */
enum class DayPeriod { Morning, Afternoon, Evening }

/** The part of the day in Thailand (UTC+7): before 12:00 morning, before 17:00 afternoon, else evening. */
fun dayPeriodOf(now: Instant): DayPeriod {
    val hour =
        (
            ((now.epochSeconds + THAILAND_UTC_OFFSET_HOURS * SECONDS_PER_HOUR).mod(SECONDS_PER_DAY)) /
                SECONDS_PER_HOUR
        ).toInt()
    return when {
        hour < MORNING_END_HOUR -> DayPeriod.Morning
        hour < AFTERNOON_END_HOUR -> DayPeriod.Afternoon
        else -> DayPeriod.Evening
    }
}

/**
 * dd/MM/yyyy in the Buddhist era from an ISO date or date-time (`2026-12-15`, `2026-11-30T09:00:00`).
 * Text that is not an ISO date is returned unchanged, so a bad value from the API never crashes a screen.
 */
fun formatThaiDate(iso: String): String {
    val d = parseIsoDate(iso) ?: return iso
    return "${d.day.pad2()}/${d.month.pad2()}/${d.year + BUDDHIST_ERA_OFFSET}"
}

/** dd/MM/yyyy HH:mm in the Buddhist era; a plain date has no time part. */
fun formatThaiDateTime(iso: String): String {
    val d = parseIsoDate(iso) ?: return iso
    val date = "${d.day.pad2()}/${d.month.pad2()}/${d.year + BUDDHIST_ERA_OFFSET}"
    val time = parseIsoTime(iso) ?: return date
    return "$date ${time.first.pad2()}:${time.second.pad2()}"
}

/** `25,800.00` */
fun formatMoney(amount: Double): String {
    val satang = (abs(amount) * 100).roundToLong()
    val sign = if (amount < 0 && satang != 0L) "-" else ""
    return "$sign${groupThousands(satang / 100)}.${(satang % 100).toInt().pad2()}"
}

/** `1,000,000` (no satang, for sums assured). */
fun formatMoneyWhole(amount: Double): String {
    val baht = abs(amount).roundToLong()
    val sign = if (amount < 0 && baht != 0L) "-" else ""
    return sign + groupThousands(baht)
}

/** ISO date of an instant in Thailand, `yyyy-MM-dd`, used to compare against due dates. */
fun thailandIsoDate(now: Instant): String {
    val days = (now.epochSeconds + THAILAND_UTC_OFFSET_HOURS * SECONDS_PER_HOUR).floorDiv(SECONDS_PER_DAY)
    val z = days + 719_468
    val era = z.floorDiv(146_097L)
    val doe = z - era * 146_097
    val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
    val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
    val year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
    return "${year.toString().padStart(4, '0')}-${month.pad2()}-${day.pad2()}"
}

/** `yyyy-MM-ddTHH:mm:00` of an instant in Thailand time, for [formatThaiDateTime]. */
fun thailandIsoDateTime(now: Instant): String {
    val secondOfDay = (now.epochSeconds + THAILAND_UTC_OFFSET_HOURS * SECONDS_PER_HOUR).mod(SECONDS_PER_DAY)
    val hour = (secondOfDay / SECONDS_PER_HOUR).toInt()
    val minute = ((secondOfDay % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE).toInt()
    return "${thailandIsoDate(now)}T${hour.pad2()}:${minute.pad2()}:00"
}

private data class IsoDate(val year: Int, val month: Int, val day: Int)

private fun parseIsoDate(text: String): IsoDate? {
    if (text.length < 10 || text[4] != '-' || text[7] != '-') return null
    val year = text.substring(0, 4).toIntOrNull() ?: return null
    val month = text.substring(5, 7).toIntOrNull() ?: return null
    val day = text.substring(8, 10).toIntOrNull() ?: return null
    if (month !in 1..12 || day !in 1..31) return null
    return IsoDate(year, month, day)
}

private fun parseIsoTime(text: String): Pair<Int, Int>? {
    if (text.length < 16 || text[13] != ':' || text[10] !in "T ") return null
    val hour = text.substring(11, 13).toIntOrNull() ?: return null
    val minute = text.substring(14, 16).toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour to minute
}

private fun groupThousands(value: Long): String =
    value
        .toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()

private fun Int.pad2(): String = toString().padStart(2, '0')
