package org.tlife.electronicpolicy.core.common

import org.tlife.electronicpolicy.core.common.mask.Masking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MaskingTest {
    @Test
    fun citizenIdKeepsLastFourDigits() {
        assertEquals("*********3450", Masking.citizenId("1-1017-00203-45-0"))
    }

    @Test
    fun phoneUsesOtpScreenFormat() {
        assertEquals("08x-xxx-5678", Masking.phone("089-123-5678"))
    }

    @Test
    fun digitRunsHidesEveryLongNumber() {
        val masked = Masking.digitRuns("State(citizenId=1101700203450, otp=482913, step=2)")
        assertFalse(masked.contains("1101700203450"))
        assertFalse(masked.contains("482913"))
        assertEquals("State(citizenId=#############, otp=######, step=2)", masked)
    }
}
