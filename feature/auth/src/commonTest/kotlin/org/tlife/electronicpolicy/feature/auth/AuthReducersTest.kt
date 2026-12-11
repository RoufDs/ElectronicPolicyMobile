package org.tlife.electronicpolicy.feature.auth

import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.error_attempt_exceeded
import org.tlife.electronicpolicy.core.resources.error_not_retryable
import org.tlife.electronicpolicy.core.resources.error_storage
import org.tlife.electronicpolicy.core.resources.otp_error_invalid
import org.tlife.electronicpolicy.core.resources.pin_error_mismatch
import org.tlife.electronicpolicy.core.resources.register_error_mobile_invalid
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupMsg
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupReducer
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStore
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpMsg
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpReducer
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpSessionUi
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpStore
import org.tlife.electronicpolicy.feature.auth.presentation.otp.formatCountdown
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinMsg
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupReducer
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupStore
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterMsg
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterReducer
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthReducersTest {
    private val lockError = ErrorUi(Res.string.error_attempt_exceeded, reference = "c3623b7c")
    private val finalError = ErrorUi(Res.string.error_not_retryable, reference = "9f1e22aa", retryable = false)

    private fun RegisterStore.State.on(vararg msgs: RegisterMsg) =
        msgs.fold(this) { s, m -> with(RegisterReducer) { s.reduce(m) } }

    private fun OtpStore.State.on(vararg msgs: OtpMsg) = msgs.fold(this) { s, m -> with(OtpReducer) { s.reduce(m) } }

    private fun PinSetupStore.State.on(vararg msgs: PinMsg) =
        msgs.fold(this) { s, m -> with(PinSetupReducer) { s.reduce(m) } }

    @Test
    fun registerSubmitNeedsCompleteFields() {
        val state =
            RegisterStore.State().on(
                RegisterMsg.DocumentNoChanged("1101700203450"),
                RegisterMsg.BirthDateChanged(BirthDate(1990, 5, 17), null),
                RegisterMsg.MobileChanged("0891235678"),
            )
        assertTrue(state.canSubmit)
        assertFalse(state.on(RegisterMsg.Submitting).canSubmit)
    }

    @Test
    fun registerEditingClearsFieldErrorButLockStays() {
        val withError =
            RegisterStore.State().on(
                RegisterMsg.FieldErrors(null, null, Res.string.register_error_mobile_invalid),
            )
        assertNull(withError.on(RegisterMsg.MobileChanged("08")).mobileError)

        val locked =
            RegisterStore
                .State(
                    documentNo = "1101700203450",
                    birthDate = BirthDate(1990, 5, 17),
                    mobile = "0891235678",
                ).on(RegisterMsg.Locked(lockError))
        assertTrue(locked.isLocked)
        assertFalse(locked.canSubmit)
        assertEquals(lockError, locked.on(RegisterMsg.MobileChanged("0891235679")).error)
    }

    @Test
    fun registerNonRetryableErrorBlocksUntilAFieldChanges() {
        val filled =
            RegisterStore.State(
                documentNo = "1101700203450",
                birthDate = BirthDate(1990, 5, 17),
                mobile = "0891235678",
            )
        val blocked = filled.on(RegisterMsg.Submitting, RegisterMsg.SubmitFailed(finalError))
        assertTrue(blocked.isBlockedUntilEdit)
        assertFalse(blocked.canSubmit)
        assertEquals("9f1e22aa", blocked.error?.reference)

        val edited = blocked.on(RegisterMsg.MobileChanged("0891235679"))
        assertFalse(edited.isBlockedUntilEdit)
        assertTrue(edited.canSubmit)

        // A retryable failure keeps the button usable.
        val retryable = filled.on(RegisterMsg.SubmitFailed(lockError.copy(retryable = true)))
        assertTrue(retryable.canSubmit)
    }

    @Test
    fun otpSessionLoadedFillsHeader() {
        val state = OtpStore.State().on(OtpMsg.SessionLoaded(OtpSessionUi("08x-xxx-5678", "K7Q2", 5)))
        assertFalse(state.isLoading)
        assertEquals("K7Q2", state.reference)
        assertEquals(5, state.validityMinutes)
    }

    @Test
    fun otpWrongCodeClearsInput() {
        val state =
            OtpStore.State(isLoading = false, code = "000000").on(
                OtpMsg.Verifying,
                OtpMsg.VerifyFailed(ErrorUi(Res.string.otp_error_invalid), clearCode = true),
            )
        assertEquals("", state.code)
        assertFalse(state.isVerifying)
        assertEquals(Res.string.otp_error_invalid, state.error?.message)
    }

    @Test
    fun otpResendOnlyAfterCountdown() {
        val ticking = OtpStore.State(isLoading = false).on(OtpMsg.Tick(45, formatCountdown(45)))
        assertFalse(ticking.canResend)
        assertEquals("00:45", ticking.resendCountdown)
        assertTrue(ticking.on(OtpMsg.Tick(0, formatCountdown(0))).canResend)
    }

    @Test
    fun otpNonRetryableResendFailureBlocksResendUntilNewChallenge() {
        val ready = OtpStore.State(isLoading = false).on(OtpMsg.Tick(0, formatCountdown(0)))
        val blocked = ready.on(OtpMsg.Resending, OtpMsg.ResendFailed(finalError))
        assertTrue(blocked.isResendBlocked)
        assertFalse(blocked.canResend)

        val retryable = ready.on(OtpMsg.Resending, OtpMsg.ResendFailed(lockError.copy(retryable = true)))
        assertTrue(retryable.canResend)

        val newChallenge = blocked.on(OtpMsg.SessionLoaded(OtpSessionUi("08x-xxx-5678", "P3X9", 5)))
        assertFalse(newChallenge.isResendBlocked)
    }

    @Test
    fun otpLockDisablesEverything() {
        val state = OtpStore.State(isLoading = false, code = "123").on(OtpMsg.Locked(lockError))
        assertTrue(state.isLocked)
        assertFalse(state.canResend)
        assertFalse(state.copy(code = "123456").canSubmit)
    }

    @Test
    fun pinMismatchGoesBackToFirstEntry() {
        val state =
            PinSetupStore.State().on(
                PinMsg.Entered(6),
                PinMsg.ConfirmPhase,
                PinMsg.Entered(6),
                PinMsg.Rejected(ErrorUi(Res.string.pin_error_mismatch)),
            )
        assertEquals(PinSetupStore.Phase.Enter, state.phase)
        assertEquals(0, state.enteredCount)
        assertEquals(Res.string.pin_error_mismatch, state.error?.message)
    }

    @Test
    fun pinSavingBlocksInputAndFailureStartsOver() {
        val saving = PinSetupStore.State(phase = PinSetupStore.Phase.Confirm, enteredCount = 6).on(PinMsg.Saving)
        assertFalse(saving.inputEnabled)
        val failed = saving.on(PinMsg.SaveFailed(ErrorUi(Res.string.error_storage)))
        assertTrue(failed.inputEnabled)
        assertEquals(PinSetupStore.Phase.Enter, failed.phase)
        assertEquals(0, failed.enteredCount)
        assertEquals(Res.string.error_storage, failed.error?.message)
    }

    @Test
    fun biometricSetupEnablingIsTheOnlyStateChange() {
        val idle = BiometricSetupStore.State()
        assertFalse(idle.isEnabling)
        val enabling = with(BiometricSetupReducer) { idle.reduce(BiometricSetupMsg.Enabling) }
        assertTrue(enabling.isEnabling)
    }

    @Test
    fun countdownFormatting() {
        assertEquals("00:45", formatCountdown(45))
        assertEquals("02:05", formatCountdown(125))
        assertEquals("00:00", formatCountdown(0))
    }
}
