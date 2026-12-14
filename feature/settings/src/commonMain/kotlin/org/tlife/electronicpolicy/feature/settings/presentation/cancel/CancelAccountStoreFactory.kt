package org.tlife.electronicpolicy.feature.settings.presentation.cancel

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
import org.tlife.electronicpolicy.feature.settings.domain.model.CancelOtp
import org.tlife.electronicpolicy.feature.settings.domain.usecase.ConfirmCancelUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.RequestCancelOtpUseCase
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal class CancelAccountStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val clock: Clock,
    private val requestOtp: RequestCancelOtpUseCase,
    private val confirmCancel: ConfirmCancelUseCase,
) {
    fun create(): CancelAccountStore =
        object :
            CancelAccountStore,
            Store<CancelAccountStore.Intent, CancelAccountStore.State, CancelAccountStore.Label> by storeFactory
                .create(
                    name = "CancelAccountStore",
                    initialState = CancelAccountStore.State(),
                    executorFactory = ::ExecutorImpl,
                    reducer = CancelAccountReducer,
                ) {}

    @Suppress("TooManyFunctions") // one small function per step of the flow
    private inner class ExecutorImpl :
        BaseExecutor<
            CancelAccountStore.Intent,
            Nothing,
            CancelAccountStore.State,
            CancelAccountMsg,
            CancelAccountStore.Label,
        >(session, mainContext) {
        private var countdownJob: Job? = null
        private var expiryJob: Job? = null

        override fun executeIntent(intent: CancelAccountStore.Intent) {
            val state = state()
            when (intent) {
                is CancelAccountStore.Intent.Understand -> {
                    if (state.phase == CancelAccountStore.Phase.Confirm) {
                        dispatch(CancelAccountMsg.Understood(intent.checked))
                    }
                }

                CancelAccountStore.Intent.RequestOtp -> {
                    if (state.phase == CancelAccountStore.Phase.Confirm && state.canRequest) request()
                }

                is CancelAccountStore.Intent.ChangeCode -> {
                    changeCode(intent.value)
                }

                CancelAccountStore.Intent.Submit -> {
                    if (state.phase == CancelAccountStore.Phase.Otp && state.canSubmit) verify(state.code)
                }

                CancelAccountStore.Intent.Resend -> {
                    if (state.phase == CancelAccountStore.Phase.Otp && state.canResend) resend()
                }

                CancelAccountStore.Intent.Back -> {
                    back(state)
                }
            }
        }

        private fun back(state: CancelAccountStore.State) {
            if (state.phase == CancelAccountStore.Phase.Otp && !state.isVerifying) {
                stopTimers()
                dispatch(CancelAccountMsg.BackedToConfirm)
            } else if (state.phase == CancelAccountStore.Phase.Confirm) {
                publish(CancelAccountStore.Label.Close)
            }
        }

        private fun changeCode(value: String) {
            val state = state()
            if (state.phase != CancelAccountStore.Phase.Otp) return
            // While resending, the challenge is being replaced: a code typed now would go out with the old one.
            if (state.isLocked || state.isVerifying || state.isResending) return
            val code = value.filter(Char::isDigit).take(CancelAccountStore.CODE_LENGTH)
            dispatch(CancelAccountMsg.CodeChanged(code))
            // Auto-submit once all digits are in (also covers paste / SMS autofill).
            if (code.length == CancelAccountStore.CODE_LENGTH && code != state.code) verify(code)
        }

        private fun request() {
            launchResult(
                onStart = { dispatch(CancelAccountMsg.Requesting) },
                onError = { dispatch(CancelAccountMsg.RequestFailed(it.toErrorUi())) },
                block = { requestOtp(Unit) },
            ) { showOtp(it) }
        }

        private fun resend() {
            launchResult(
                onStart = { dispatch(CancelAccountMsg.Resending) },
                onError = { error ->
                    if (error is AppError.AttemptExceeded) {
                        stopTimers()
                        dispatch(CancelAccountMsg.Locked(error.toErrorUi()))
                    } else {
                        dispatch(CancelAccountMsg.ResendFailed(error.toErrorUi()))
                    }
                },
                block = { requestOtp(Unit) },
            ) { showOtp(it) }
        }

        private fun verify(code: String) {
            launchResult(
                onStart = { dispatch(CancelAccountMsg.Verifying) },
                onError = ::onVerifyError,
                block = { confirmCancel(code) },
            ) {
                // The account is cancelled: wipe everything. The root sees the Expired session and shows Welcome,
                // so this screen does not navigate. The screen stays "verifying" until it is replaced.
                stopTimers()
                scope.launch { session.endSession() }
            }
        }

        private fun onVerifyError(error: AppError) {
            val apiCode = (error as? AppError.Api)?.code
            when {
                error is AppError.AttemptExceeded -> {
                    stopTimers()
                    dispatch(CancelAccountMsg.Locked(error.toErrorUi()))
                }

                apiCode == ApiErrorCode.OTP_INVALID -> {
                    val ui = error.toErrorUi(Res.string.otp_error_invalid)
                    dispatch(CancelAccountMsg.VerifyFailed(ui, clearCode = true))
                }

                apiCode == ApiErrorCode.OTP_EXPIRED -> {
                    val ui = error.toErrorUi(Res.string.otp_error_expired)
                    dispatch(CancelAccountMsg.VerifyFailed(ui, clearCode = true))
                }

                else -> {
                    val ui = error.toErrorUi()
                    // Not retryable: the same code cannot succeed, so ask for it again.
                    dispatch(CancelAccountMsg.VerifyFailed(ui, clearCode = !ui.retryable))
                }
            }
        }

        private fun showOtp(otp: CancelOtp) {
            dispatch(CancelAccountMsg.OtpSent(CancelOtpUi(otp.reference)))
            val now = clock.now()
            startCountdown(now + otp.resendInSeconds.seconds)
            startExpiry(now + otp.expiresInSeconds.seconds)
        }

        private fun stopTimers() {
            countdownJob?.cancel()
            expiryJob?.cancel()
        }

        private fun startExpiry(expiresAt: Instant) {
            expiryJob?.cancel()
            expiryJob =
                scope.launch {
                    var left = secondsUntil(expiresAt)
                    while (true) {
                        dispatch(CancelAccountMsg.ExpiryTick(formatCountdown(left)))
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
                        dispatch(CancelAccountMsg.Tick(left, formatCountdown(left)))
                        if (left == 0) break
                        delay(1.seconds)
                        // delay() does not advance while the app is suspended: re-read the clock so the countdown
                        // catches up, but never count back up.
                        left = minOf(left - 1, secondsUntil(resendAvailableAt)).coerceAtLeast(0)
                    }
                }
        }

        private fun secondsUntil(instant: Instant): Int =
            (instant - clock.now()).inWholeSeconds.toInt().coerceAtLeast(
                0,
            )
    }
}

private const val SECONDS_PER_MINUTE = 60

/** 45 -> "00:45", 125 -> "02:05". */
internal fun formatCountdown(seconds: Int): String {
    val minutes = (seconds / SECONDS_PER_MINUTE).toString().padStart(2, '0')
    val rest = (seconds % SECONDS_PER_MINUTE).toString().padStart(2, '0')
    return "$minutes:$rest"
}
