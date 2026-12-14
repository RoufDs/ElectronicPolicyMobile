package org.tlife.electronicpolicy.feature.settings

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.error_no_internet
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.settings.domain.usecase.ConfirmCancelUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.RequestCancelOtpUseCase
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountMsg
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountReducer
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountStore
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountStoreFactory
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelOtpUi
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.formatCountdown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CancelAccountStoreTest {
    private val repo = FakeSettingsRepository()
    private val session = TestSession()
    private val io = TestDispatcherProvider().io
    private val error = ErrorUi(Res.string.error_no_internet)

    private fun apiError(code: String) =
        AppResult.Failure(AppError.Api(code, null, retryable = false, retryCount = 0, correlationId = "corr-1"))

    private fun store(main: kotlin.coroutines.CoroutineContext, clock: Clock = Clock.System) =
        CancelAccountStoreFactory(
            DefaultStoreFactory(),
            session.manager,
            main,
            clock,
            RequestCancelOtpUseCase(repo, io),
            ConfirmCancelUseCase(repo, io),
        ).create()

    private fun CancelAccountStore.toOtpStep() {
        accept(CancelAccountStore.Intent.Understand(true))
        accept(CancelAccountStore.Intent.RequestOtp)
    }

    // ---- reducers

    @Test
    fun reducerGatesRequestOnTheCheckbox() {
        var state = CancelAccountStore.State()
        assertFalse(state.canRequest)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.Understood(true)) }
        assertTrue(state.canRequest)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.Requesting) }
        assertFalse(state.canRequest)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.RequestFailed(error)) }
        assertEquals(error, state.error)
        assertTrue(state.canRequest)
    }

    @Test
    fun reducerOtpStepAndBack() {
        var state = CancelAccountStore.State(understood = true)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.OtpSent(CancelOtpUi("R5M8"))) }
        assertEquals(CancelAccountStore.Phase.Otp, state.phase)
        assertEquals("R5M8", state.reference)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.CodeChanged("123456")) }
        assertTrue(state.canSubmit)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.Tick(30, "00:30")) }
        assertFalse(state.canResend)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.Tick(0, "00:00")) }
        assertTrue(state.canResend)
        state = with(CancelAccountReducer) { state.reduce(CancelAccountMsg.BackedToConfirm) }
        assertEquals(CancelAccountStore.Phase.Confirm, state.phase)
        assertTrue(state.understood)
        assertEquals("", state.code)
    }

    @Test
    fun reducerVerifyFailureKeepsOrClearsTheCodeAndLocksOnAttemptExceeded() {
        val base = CancelAccountStore.State(phase = CancelAccountStore.Phase.Otp, code = "123456", isVerifying = true)
        val cleared = with(CancelAccountReducer) { base.reduce(CancelAccountMsg.VerifyFailed(error, clearCode = true)) }
        assertEquals("", cleared.code)
        assertFalse(cleared.isVerifying)
        val kept = with(CancelAccountReducer) { base.reduce(CancelAccountMsg.VerifyFailed(error, clearCode = false)) }
        assertEquals("123456", kept.code)
        val locked = with(CancelAccountReducer) { base.reduce(CancelAccountMsg.Locked(error)) }
        assertTrue(locked.isLocked)
        assertFalse(locked.canSubmit)
    }

    @Test
    fun countdownFormatsMinutesAndSeconds() {
        assertEquals("00:45", formatCountdown(45))
        assertEquals("02:05", formatCountdown(125))
    }

    // ---- flow

    @Test
    fun requestIsIgnoredUntilTheCheckboxIsTicked() =
        runStoreTest { main ->
            val store = store(main)
            store.accept(CancelAccountStore.Intent.RequestOtp)
            advanceUntilIdle()
            assertEquals(0, repo.otpRequests)
            assertEquals(CancelAccountStore.Phase.Confirm, store.state.phase)
            store.accept(CancelAccountStore.Intent.Understand(true))
            store.accept(CancelAccountStore.Intent.RequestOtp)
            advanceUntilIdle()
            assertEquals(1, repo.otpRequests)
            assertEquals(CancelAccountStore.Phase.Otp, store.state.phase)
            assertEquals("R5M8", store.state.reference)
            store.dispose()
        }

    @Test
    fun otpRequestFailureStaysOnTheFirstStepAndIsNotRetriedByItself() =
        runStoreTest { main ->
            repo.otp = NO_INTERNET
            val store = store(main)
            store.toOtpStep()
            advanceUntilIdle()
            assertEquals(CancelAccountStore.Phase.Confirm, store.state.phase)
            assertNotNull(store.state.error)
            assertEquals(1, repo.otpRequests)
            advanceUntilIdle()
            assertEquals(1, repo.otpRequests)
            store.dispose()
        }

    @Test
    fun wrongCodeShowsAnErrorAllowsRetryAndDoesNotEndTheSession() =
        runStoreTest { main ->
            repo.confirm = apiError(ApiErrorCode.OTP_INVALID)
            val store = store(main)
            store.toOtpStep()
            advanceUntilIdle()
            store.accept(CancelAccountStore.Intent.ChangeCode("000000"))
            advanceUntilIdle()
            assertNotNull(store.state.error)
            assertEquals("", store.state.code)
            assertFalse(store.state.isVerifying)
            assertEquals(SessionState.Active, session.manager.state.value)
            assertEquals(0, session.wipes)
            // Retry with another code succeeds.
            repo.confirm = AppResult.Success(Unit)
            store.accept(CancelAccountStore.Intent.ChangeCode("123456"))
            advanceUntilIdle()
            assertEquals(listOf("000000", "123456"), repo.confirmedCodes)
            store.dispose()
        }

    @Test
    fun expiredCodeShowsAnErrorAndAllowsAResendAfterTheCooldown() =
        runStoreTest { main ->
            repo.confirm = apiError(ApiErrorCode.OTP_EXPIRED)
            val store = store(main)
            store.toOtpStep()
            advanceUntilIdle()
            store.accept(CancelAccountStore.Intent.ChangeCode("999999"))
            advanceTimeBy(1)
            assertNotNull(store.state.error)
            assertEquals(0, session.wipes)
            advanceUntilIdle()
            assertTrue(store.state.canResend)
            store.accept(CancelAccountStore.Intent.Resend)
            advanceTimeBy(1)
            assertEquals(2, repo.otpRequests)
            assertEquals("", store.state.code)
            store.dispose()
        }

    @Test
    fun resendIsBlockedDuringTheCooldown() =
        runStoreTest { main ->
            val clock = SteppingClock()
            val store = store(main, clock)
            store.toOtpStep()
            advanceTimeBy(1)
            assertEquals(30, store.state.resendSecondsLeft)
            store.accept(CancelAccountStore.Intent.Resend)
            advanceTimeBy(1)
            assertEquals(1, repo.otpRequests)
            store.dispose()
        }

    @Test
    fun correctCodeEndsTheSessionExactlyOnce() =
        runStoreTest { main ->
            val store = store(main)
            store.toOtpStep()
            advanceUntilIdle()
            store.accept(CancelAccountStore.Intent.ChangeCode("482915"))
            advanceUntilIdle()
            assertEquals(listOf("482915"), repo.confirmedCodes)
            assertEquals(SessionState.Expired, session.manager.state.value)
            assertEquals(1, session.wipes)
            assertEquals(null, session.tokens.tokens)
            assertEquals(null, session.pin.pin)
            store.dispose()
        }

    @Test
    fun connectionFailureOnConfirmKeepsTheCodeForAManualRetry() =
        runStoreTest { main ->
            repo.confirm = NO_INTERNET
            val store = store(main)
            store.toOtpStep()
            advanceUntilIdle()
            store.accept(CancelAccountStore.Intent.ChangeCode("482915"))
            advanceUntilIdle()
            assertNotNull(store.state.error)
            assertEquals("482915", store.state.code)
            assertEquals(1, repo.confirmedCodes.size)
            advanceUntilIdle()
            assertEquals(1, repo.confirmedCodes.size)
            assertEquals(0, session.wipes)
            store.dispose()
        }

    @Test
    fun backFromTheOtpStepReturnsToTheAcknowledgement() =
        runStoreTest { main ->
            val store = store(main)
            store.toOtpStep()
            advanceUntilIdle()
            store.accept(CancelAccountStore.Intent.Back)
            assertEquals(CancelAccountStore.Phase.Confirm, store.state.phase)
            assertTrue(store.state.understood)
            store.dispose()
        }
}

/** A clock frozen at one instant, so countdowns start from the full cooldown. */
private class SteppingClock : Clock {
    private val start = Instant.fromEpochSeconds(START_SECONDS)

    override fun now(): Instant = start + 0.seconds

    private companion object {
        const val START_SECONDS = 1_800_000_000L
    }
}
