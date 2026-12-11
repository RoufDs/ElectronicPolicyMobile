package org.tlife.electronicpolicy.feature.auth.presentation.otp

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpPolicy

interface OtpStore : Store<OtpStore.Intent, OtpStore.State, OtpStore.Label> {
    sealed interface Intent {
        data class ChangeCode(val value: String) : Intent

        data object Submit : Intent

        data object Resend : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        /** Empty state: no OTP challenge to continue (e.g. the process was killed). */
        val sessionMissing: Boolean = false,
        val maskedPhone: String = "",
        val reference: String = "",
        val validityMinutes: Int = 0,
        val code: String = "",
        val resendSecondsLeft: Int = 0,
        /** Pre-formatted "mm:ss" (formatting happens in the executor, not in the Composable). */
        val resendCountdown: String = "00:00",
        /** Pre-formatted "mm:ss" until the code expires. */
        val expiryCountdown: String = "00:00",
        val isVerifying: Boolean = false,
        val isResending: Boolean = false,
        val error: ErrorUi? = null,
        /** ATTEMP_EXCEED: input and resend stay disabled. */
        val isLocked: Boolean = false,
        /** The backend refused a resend as not retryable: no more resends for this challenge. */
        val isResendBlocked: Boolean = false,
    ) {
        val canSubmit: Boolean
            get() = code.length == OtpPolicy.LENGTH && !isVerifying && !isResending && !isLocked

        val canResend: Boolean
            get() = resendSecondsLeft == 0 && !isResending && !isVerifying && !isLocked && !isResendBlocked
    }

    sealed interface Label {
        data object Verified : Label

        data object CodeResent : Label
    }
}

internal data class OtpSessionUi(
    val maskedPhone: String,
    val reference: String,
    val validityMinutes: Int,
)

internal sealed interface OtpMsg {
    data class SessionLoaded(val session: OtpSessionUi) : OtpMsg

    data object SessionMissing : OtpMsg

    data class CodeChanged(val code: String) : OtpMsg

    data class Tick(val secondsLeft: Int, val countdown: String) : OtpMsg

    data class ExpiryTick(val countdown: String) : OtpMsg

    data object Verifying : OtpMsg

    data object Verified : OtpMsg

    data class VerifyFailed(val error: ErrorUi, val clearCode: Boolean) : OtpMsg

    data object Resending : OtpMsg

    data class ResendFailed(val error: ErrorUi) : OtpMsg

    data class Locked(val error: ErrorUi) : OtpMsg
}

internal object OtpReducer : Reducer<OtpStore.State, OtpMsg> {
    override fun OtpStore.State.reduce(msg: OtpMsg): OtpStore.State =
        when (msg) {
            is OtpMsg.SessionLoaded -> {
                copy(
                    isLoading = false,
                    sessionMissing = false,
                    maskedPhone = msg.session.maskedPhone,
                    reference = msg.session.reference,
                    validityMinutes = msg.session.validityMinutes,
                    code = "",
                    isResending = false,
                    isResendBlocked = false,
                    error = null,
                )
            }

            OtpMsg.SessionMissing -> {
                copy(isLoading = false, sessionMissing = true)
            }

            is OtpMsg.CodeChanged -> {
                copy(code = msg.code, error = error.takeIf { isLocked })
            }

            is OtpMsg.Tick -> {
                copy(resendSecondsLeft = msg.secondsLeft, resendCountdown = msg.countdown)
            }

            is OtpMsg.ExpiryTick -> {
                copy(expiryCountdown = msg.countdown)
            }

            OtpMsg.Verifying -> {
                copy(isVerifying = true, error = null)
            }

            OtpMsg.Verified -> {
                copy(isVerifying = true)
            }

            is OtpMsg.VerifyFailed -> {
                copy(
                    isVerifying = false,
                    error = msg.error,
                    code = if (msg.clearCode) "" else code,
                )
            }

            OtpMsg.Resending -> {
                copy(isResending = true, error = null)
            }

            is OtpMsg.ResendFailed -> {
                copy(isResending = false, error = msg.error, isResendBlocked = !msg.error.retryable)
            }

            is OtpMsg.Locked -> {
                copy(isVerifying = false, isResending = false, isLocked = true, code = "", error = msg.error)
            }
        }
}
