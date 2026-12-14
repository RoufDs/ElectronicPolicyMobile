package org.tlife.electronicpolicy.core.common.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IsoDatesTest {
    @Test
    fun epochDayRoundTrips() {
        listOf("1970-01-01", "2024-02-29", "2026-12-14", "1999-12-31").forEach {
            assertEquals(it, epochDayToIso(checkNotNull(isoToEpochDay(it))))
        }
    }

    @Test
    fun knownEpochDays() {
        assertEquals(0L, isoToEpochDay("1970-01-01"))
        assertEquals(1L, isoToEpochDay("1970-01-02"))
        assertEquals(19_723L, isoToEpochDay("2024-01-01"))
    }

    @Test
    fun invalidDatesAreNull() {
        assertNull(isoToEpochDay(""))
        assertNull(isoToEpochDay("2026-13-01"))
        assertNull(isoToEpochDay("2026-02-30"))
        assertNull(isoToEpochDay("not a date"))
    }
}
