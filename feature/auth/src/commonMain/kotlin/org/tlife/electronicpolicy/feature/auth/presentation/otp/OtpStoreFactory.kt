package org.tlife.electronicpolicy.feature.auth.presentation.otp

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.otp_error_expired
import org.tlife.electronicpolicy.core.resources.otp_error_invalid
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.auth.domain.model.InMemoryRegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpPolicy
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetOtpSessionUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResendOtpUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyOtpUseCase
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class OtpStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val clock: Clock,
    private val getOtpSession: GetOtpSessionUseCase,
    private val verifyOtp: VerifyOtpUseCase,
    private val resendOtp: ResendOtpUseCase,
    private val guard: RegistrationGuard = InMemoryRegistrationGuard(),
) {
    fun create(): OtpStore =
        object :
            OtpStore,
            Store<OtpStore.Intent, OtpStore.State, OtpStore.Label> by storeFactory.create(
                name = "OtpStore",
                initialState = OtpStore.State(),
                bootstrapper = SimpleBootstrapper(Action.LoadSession),
                executorFactory = ::ExecutorImpl,
                reducer = OtpReducer,
            ) {}

    private sealed interface Action {
        data object LoadSession : Action
    }

    private inner class ExecutorImpl :
        BaseExecutor<OtpStore.Intent, Action, OtpStore.State, OtpMsg, OtpStore.Label>(session, mainContext) {
        private var countdownJob: Job? = null
        private var expiryJob: Job? = null

        override fun executeAction(action: Action) {
            when (action) {
                Action.LoadSession -> {
                    launchResult(
                        onError = { dispatch(OtpMsg.SessionMissing) },
                        block = { getOtpSession(Unit) },
                    ) { otp -> if (otp == null) dispatch(OtpMsg.SessionMissing) else showSession(otp) }
                }
            }
        }

        override fun executeIntent(intent: OtpStore.Intent) {
            val state = state()
            when (intent) {
                is OtpStore.Intent.ChangeCode -> {
                    // While resending, the challenge is being replaced: a code typed now would go out with
                    // the old reference (and SessionLoaded clears the field anyway).
                    if (state.isLocked || state.isVerifying || state.isResending) return
                    val code = intent.value.filter(Char::isDigit).take(OtpPolicy.LENGTH)
                    dispatch(OtpMsg.CodeChanged(code))
                    // Auto-submit once all 6 digits are in (also covers paste / SMS autofill).
                    if (code.length == OtpPolicy.LENGTH && code != state.code) verify(code)
                }

                OtpStore.Intent.Submit -> {
                    if (state.canSubmit) verify(state.code)
                }

                OtpStore.Intent.Resend -> {
                    if (state.canResend) resend()
                }
            }
        }

        private fun verify(code: String) {
            launchResult(
                onStart = { dispatch(OtpMsg.Verifying) },
                onError = ::onVerifyError,
                block = { verifyOtp(code) },
            ) {
                dispatch(OtpMsg.Verified)
                publish(OtpStore.Label.Verified)
            }
        }

        private fun onVerifyError(error: AppError) {
            val apiCode = (error as? AppError.Api)?.code
            when {
                error is AppError.AttemptExceeded -> {
                    countdownJob?.cancel()
                    expiryJob?.cancel()
                    scope.launch { guard.lock() }
                    dispatch(OtpMsg.Locked(error.toErrorUi()))
                }

                apiCode == ApiErrorCode.OTP_INVALID -> {
                    dispatch(OtpMsg.VerifyFailed(error.toErrorUi(Res.string.otp_error_invalid), clearCode = true))
                }

                apiCode == ApiErrorCode.OTP_EXPIRED -> {
                    dispatch(OtpMsg.VerifyFailed(error.toErrorUi(Res.string.otp_error_expired), clearCode = true))
                }

                else -> {
                    val ui = error.toErrorUi()
                    // Not retryable: the same code cannot succeed, so ask for it again.
                    dispatch(OtpMsg.VerifyFailed(ui, clearCode = !ui.retryable))
                }
            }
        }

        private fun resend() {
            launchResult(
                onStart = { dispatch(OtpMsg.Resending) },
                onError = { error ->
                    if (error is AppError.AttemptExceeded) {
                        scope.launch { guard.lock() }
                        dispatch(OtpMsg.Locked(error.toErrorUi()))
                    } else {
                        dispatch(OtpMsg.ResendFailed(error.toErrorUi()))
                    }
                },
                block = { resendOtp(Unit) },
            ) { otp ->
                showSession(otp)
                publish(OtpStore.Label.CodeResent)
            }
        }

        private fun showSession(otp: OtpSession) {
            dispatch(
                OtpMsg.SessionLoaded(
                    OtpSessionUi(
                        maskedPhone = otp.maskedPhone,
                        reference = otp.reference,
                        validityMinutes = otp.validFor.inWholeMinutes.toInt(),
                    ),
                ),
            )
            startCountdown(otp.resendAvailableAt)
            startExpiry(otp.expiresAt)
        }

        private fun startExpiry(expiresAt: Instant) {
            expiryJob?.cancel()
            expiryJob =
                scope.launch {
                    var left = secondsUntil(expiresAt)
                    while (true) {
                        dispatch(OtpMsg.ExpiryTick(formatCountdown(left)))
                        if (left == 0) break
                        delay(1.seconds)
                        left = minOf(left - 1, secondsUntil(expiresAt)).coerceAtLeast(0)
                    }
                }
        }

        private fun startCountdown(resendAvailableAt: Instant) {
            countdownJob?.cancel()
            countdownJob =
                scope.launch {
                    var left = secondsUntil(resendAvailableAt)
                    while (true) {
                        dispatch(OtpMsg.Tick(left, formatCountdown(left)))
                        if (left == 0) break
                        delay(1.seconds)
                        // delay() does not advance while the app is suspended (iOS background, Android deep
                        // sleep): re-read the clock so the countdown catches up, but never count back up.
                        left = minOf(left - 1, secondsUntil(resendAvailableAt)).coerceAtLeast(0)
                    }
                }
        }

        private fun secondsUntil(instant: Instant): Int =
            (instant - clock.now()).inWholeSeconds.toInt().coerceAtLeast(0)
    }
}

private const val SECONDS_PER_MINUTE = 60

/** 45 -> "00:45", 125 -> "02:05". */
internal fun formatCountdown(seconds: Int): String {
    val minutes = (seconds / SECONDS_PER_MINUTE).toString().padStart(2, '0')
    val rest = (seconds % SECONDS_PER_MINUTE).toString().padStart(2, '0')
    return "$minutes:$rest"
}
