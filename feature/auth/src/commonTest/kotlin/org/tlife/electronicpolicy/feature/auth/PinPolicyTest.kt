package org.tlife.electronicpolicy.feature.auth

import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PinPolicyTest {
    @Test
    fun rejectsRepeatedAndSequentialPins() {
        listOf("111111", "123456", "654321", "345678").forEach { assertFalse(PinPolicy.isAcceptable(it), it) }
    }

    @Test
    fun rejectsRunsThatWrapPastNine() {
        listOf("789012", "567890", "678901", "987654", "432109", "321098", "210987").forEach {
            assertFalse(PinPolicy.isAcceptable(it), it)
        }
    }

    @Test
    fun acceptsOrdinaryPins() {
        listOf("135790", "246802", "482915").forEach { assertTrue(PinPolicy.isAcceptable(it), it) }
    }

    @Test
    fun rejectsBirthDateInBothCalendars() {
        val dob = BirthDate(1990, 5, 17)
        assertFalse(PinPolicy.isAcceptable("170590", dob)) // DDMMYY, CE
        assertFalse(PinPolicy.isAcceptable("170533", dob)) // DDMMYY, Buddhist Era 2533
        assertTrue(PinPolicy.isAcceptable("170590"))
    }

    @Test
    fun rejectsWrongLengthOrNonDigits() {
        assertFalse(PinPolicy.isAcceptable("12345"))
        assertFalse(PinPolicy.isAcceptable("12a456"))
    }
}
