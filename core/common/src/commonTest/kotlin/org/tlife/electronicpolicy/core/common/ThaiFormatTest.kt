package org.tlife.electronicpolicy.core.common

import org.tlife.electronicpolicy.core.common.format.DayPeriod
import org.tlife.electronicpolicy.core.common.format.dayPeriodOf
import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatMoneyWhole
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.common.format.formatThaiDateTime
import org.tlife.electronicpolicy.core.common.format.thailandIsoDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ThaiFormatTest {
    @Test
    fun datesUseTheBuddhistEra() {
        assertEquals("15/12/2569", formatThaiDate("2026-12-15"))
        assertEquals("30/11/2569", formatThaiDate("2026-11-30T09:00:00"))
    }

    @Test
    fun dateTimeKeepsHoursAndMinutes() {
        assertEquals("30/11/2569 09:00", formatThaiDateTime("2026-11-30T09:00:00"))
        assertEquals("15/12/2569", formatThaiDateTime("2026-12-15"))
    }

    @Test
    fun badDatesAreReturnedAsIs() {
        assertEquals("-", formatThaiDate("-"))
        assertEquals("2026-13-01", formatThaiDate("2026-13-01"))
    }

    @Test
    fun moneyHasThousandsSeparatorsAndSatang() {
        assertEquals("25,800.00", formatMoney(25_800.0))
        assertEquals("4,500.50", formatMoney(4_500.5))
        assertEquals("0.00", formatMoney(0.0))
        assertEquals("-1,234.00", formatMoney(-1_234.0))
        assertEquals("1,000,000", formatMoneyWhole(1_000_000.0))
        assertEquals("999", formatMoneyWhole(999.0))
    }

    @Test
    fun dayPeriodFollowsThailandTime() {
        // 2026-12-14T04:59:59Z = 11:59:59 in Thailand
        val base = Instant.parse("2026-12-14T04:59:59Z")
        assertEquals(DayPeriod.Morning, dayPeriodOf(base))
        assertEquals(DayPeriod.Afternoon, dayPeriodOf(Instant.parse("2026-12-14T05:00:00Z")))
        assertEquals(DayPeriod.Afternoon, dayPeriodOf(Instant.parse("2026-12-14T09:59:59Z")))
        assertEquals(DayPeriod.Evening, dayPeriodOf(Instant.parse("2026-12-14T10:00:00Z")))
        // 17:30Z is already the next morning in Thailand
        assertEquals(DayPeriod.Morning, dayPeriodOf(Instant.parse("2026-12-14T17:30:00Z")))
    }

    @Test
    fun thailandDateRollsOverAtSevenHoursAhead() {
        assertEquals("2026-12-14", thailandIsoDate(Instant.parse("2026-12-14T16:59:59Z")))
        assertEquals("2026-12-15", thailandIsoDate(Instant.parse("2026-12-14T17:00:00Z")))
    }
}
