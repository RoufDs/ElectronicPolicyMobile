package org.tlife.electronicpolicy.feature.auth

import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDateError
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDateValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.PassportValidator
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupMsg
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupReducer
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStore
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginMsg
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginReducer
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class BirthDateAndLoginTest {
    @Test
    fun epochDayRoundTripsAcrossLeapYears() {
        listOf(BirthDate(1970, 1, 1), BirthDate(2000, 2, 29), BirthDate(1899, 12, 31), BirthDate(2024, 12, 31))
            .forEach { assertEquals(it, BirthDate.fromEpochDay(it.toEpochDay()), it.toString()) }
        assertEquals(0L, BirthDate(1970, 1, 1).toEpochDay())
        assertEquals(19_782L, BirthDate(2024, 2, 29).toEpochDay())
    }

    @Test
    fun realDateChecksMonthLengthAndLeapDays() {
        assertTrue(BirthDate(2000, 2, 29).isRealDate)
        assertFalse(BirthDate(1900, 2, 29).isRealDate)
        assertFalse(BirthDate(2023, 4, 31).isRealDate)
        assertFalse(BirthDate(2023, 13, 1).isRealDate)
    }

    @Test
    fun isoFormatIsZeroPadded() {
        assertEquals("1990-05-07", BirthDate(1990, 5, 7).toIso())
    }

    @Test
    fun utcMillisFromThePickerMapToThatCalendarDate() {
        // The Material date picker reports UTC midnight of the picked day.
        assertEquals(BirthDate(1990, 5, 17), BirthDate.fromUtcMillis(642_902_400_000L))
    }

    @Test
    fun todayUsesThailandTime() {
        // 2027-01-15 18:00 UTC is already 2027-01-16 in Thailand (UTC+7).
        val instant = Instant.fromEpochSeconds(BirthDate(2027, 1, 15).toEpochDay() * 86_400 + 18 * 3_600)
        assertEquals(BirthDate(2027, 1, 16), BirthDate.today(instant))
    }

    @Test
    fun birthDateValidatorRejectsFutureAndImpossibleDates() {
        val today = BirthDate(2027, 1, 15)
        assertNull(BirthDateValidator.validate(BirthDate(1990, 5, 17), today))
        assertNull(BirthDateValidator.validate(today, today))
        assertEquals(BirthDateError.InFuture, BirthDateValidator.validate(BirthDate(2027, 1, 16), today))
        assertEquals(BirthDateError.NotARealDate, BirthDateValidator.validate(BirthDate(2023, 2, 30), today))
    }

    @Test
    fun passportAcceptsSixToTwelveLettersAndDigits() {
        assertTrue(PassportValidator.isValid("AB123456"))
        assertTrue(PassportValidator.isValid("123456"))
        assertFalse(PassportValidator.isValid("AB123"))
        assertFalse(PassportValidator.isValid("AB1234567890X"))
        assertFalse(PassportValidator.isValid("AB-123456"))
    }

    @Test
    fun loginWrongPinResetsDotsAndBumpsShakeCounter() {
        val state = LoginStore.State(enteredCount = 6, isVerifying = true)
        val next = with(LoginReducer) { state.reduce(LoginMsg.WrongPin(attemptsLeft = 3)) }
        assertEquals(0, next.enteredCount)
        assertEquals(3, next.attemptsLeft)
        assertEquals(1, next.wrongCount)
        assertFalse(next.isVerifying)
    }

    @Test
    fun loginTypingClearsTheBiometricFailureNotice() {
        val state = LoginStore.State(biometricFailed = true)
        val next = with(LoginReducer) { state.reduce(LoginMsg.Entered(1)) }
        assertFalse(next.biometricFailed)
        assertEquals(1, next.enteredCount)
    }

    @Test
    fun biometricSettingsDialogFlow() {
        var state = BiometricSetupStore.State()

        fun on(msg: BiometricSetupMsg) {
            state = with(BiometricSetupReducer) { state.reduce(msg) }
        }
        on(BiometricSetupMsg.Enabling)
        on(BiometricSetupMsg.EnablingStopped)
        on(BiometricSetupMsg.ShowSettingsDialog)
        assertTrue(state.showSettingsDialog)
        assertFalse(state.isEnabling)
        on(BiometricSetupMsg.OpenedSettings)
        assertFalse(state.showSettingsDialog)
        assertTrue(state.isAwaitingSettings)
        on(BiometricSetupMsg.ReturnedFromSettings)
        assertFalse(state.isAwaitingSettings)
    }
}
