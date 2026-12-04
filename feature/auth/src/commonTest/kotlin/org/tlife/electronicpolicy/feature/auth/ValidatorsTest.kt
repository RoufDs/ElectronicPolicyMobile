package org.tlife.electronicpolicy.feature.auth

import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdError
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.MobileNumberValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidatorsTest {
    @Test
    fun designExampleCitizenIdIsValid() {
        // 1-1017-00203-45-0 from the Register mock-up.
        assertNull(CitizenIdValidator.validate("1101700203450"))
    }

    @Test
    fun wrongCheckDigitIsRejected() {
        assertEquals(CitizenIdError.Checksum, CitizenIdValidator.validate("1101700203451"))
    }

    @Test
    fun shortOrNonDigitCitizenIdIsLengthError() {
        assertEquals(CitizenIdError.Length, CitizenIdValidator.validate("110170020345"))
        assertEquals(CitizenIdError.Length, CitizenIdValidator.validate("11017002034a0"))
    }

    @Test
    fun mobileMustStartWith06Or08Or09() {
        assertTrue(MobileNumberValidator.isValid("0891235678"))
        assertTrue(MobileNumberValidator.isValid("0612345678"))
        assertFalse(MobileNumberValidator.isValid("0212345678"))
        assertFalse(MobileNumberValidator.isValid("089123567"))
    }

    @Test
    fun pinRejectsRepeatsAndRuns() {
        assertFalse(PinPolicy.isAcceptable("111111"))
        assertFalse(PinPolicy.isAcceptable("123456"))
        assertFalse(PinPolicy.isAcceptable("654321"))
        assertFalse(PinPolicy.isAcceptable("12345"))
        assertTrue(PinPolicy.isAcceptable("135790"))
        assertTrue(PinPolicy.isAcceptable("112233"))
    }
}
