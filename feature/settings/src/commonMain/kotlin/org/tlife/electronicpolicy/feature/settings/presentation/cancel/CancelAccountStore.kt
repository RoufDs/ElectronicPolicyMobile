package org.tlife.electronicpolicy.feature.settings.presentation.cancel

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi

/** V6 37: cancel the user account: acknowledge, then confirm with an OTP in the same screen. */
internal interface CancelAccountStore :
    Store<CancelAccountStore.Intent, CancelAccountStore.State, CancelAccountStore.Label> {
    sealed interface Intent {
        data class Understand(val checked: Boolean) : Intent

        /** "ยืนยันด้วย OTP": asks for the code. */
        data object RequestOtp : Intent

        data class ChangeCode(val value: String) : Intent

        data object Submit : Intent

        data object Resend : Intent

        /** Back arrow: from the OTP step to the acknowledgement, from there out of the screen. */
        data object Back : Intent
    }

    enum class Phase { Confirm, Otp }

    data class State(
        val phase: Phase = Phase.Confirm,
        val understood: Boolean = false,
        /** Asking for the OTP. */
        val isRequesting: Boolean = false,
        val reference: String = "",
        val code: String = "",
        val resendSecondsLeft: Int = 0,
        /** Pre-formatted "mm:ss". */
        val resendCountdown: String = "00:00",
        /** Pre-formatted "mm:ss" until the code expires. */
        val expiryCountdown: String = "00:00",
        val isVerifying: Boolean = false,
        val isResending: Boolean = false,
        val error: ErrorUi? = null,
        /** ATTEMP_EXCEED: input and resend stay disabled. */
        val isLocked: Boolean = false,
        /** The backend refused a resend as not retryable. */
        val isResendBlocked: Boolean = false,
    ) {
        val canRequest: Boolean get() = understood && !isRequesting

        val canSubmit: Boolean
            get() = code.length == CODE_LENGTH && !isVerifying && !isResending && !isLocked

        val canResend: Boolean
            get() = resendSecondsLeft == 0 && !isResending && !isVerifying && !isLocked && !isResendBlocked
    }

    sealed interface Label {
        /** Leave the screen (back from the acknowledgement step). */
        data object Close : Label
    }

    companion object {
        const val CODE_LENGTH = 6
    }
}

internal data class CancelOtpUi(val reference: String)

internal sealed interface CancelAccountMsg {
    data class Understood(val checked: Boolean) : CancelAccountMsg

    data object Requesting : CancelAccountMsg

    data class RequestFailed(val error: ErrorUi) : CancelAccountMsg

    /** An OTP was sent (first request or resend): shows its reference with an empty code field. */
    data class OtpSent(val otp: CancelOtpUi) : CancelAccountMsg

    data object BackedToConfirm : CancelAccountMsg

    data class CodeChanged(val code: String) : CancelAccountMsg

    data class Tick(val secondsLeft: Int, val countdown: String) : CancelAccountMsg

    data class ExpiryTick(val countdown: String) : CancelAccountMsg

    data object Verifying : CancelAccountMsg

    data class VerifyFailed(val error: ErrorUi, val clearCode: Boolean) : CancelAccountMsg

    data object Resending : CancelAccountMsg

    data class ResendFailed(val error: ErrorUi) : CancelAccountMsg

    data class Locked(val error: ErrorUi) : CancelAccountMsg
}

internal object CancelAccountReducer : Reducer<CancelAccountStore.State, CancelAccountMsg> {
    @Suppress("CyclomaticComplexMethod") // one branch per message
    override fun CancelAccountStore.State.reduce(msg: CancelAccountMsg): CancelAccountStore.State =
        when (msg) {
            is CancelAccountMsg.Understood -> {
                copy(understood = msg.checked, error = null)
            }

            CancelAccountMsg.Requesting -> {
                copy(isRequesting = true, error = null)
            }

            is CancelAccountMsg.RequestFailed -> {
                copy(isRequesting = false, error = msg.error)
            }

            is CancelAccountMsg.OtpSent -> {
                copy(
                    phase = CancelAccountStore.Phase.Otp,
                    isRequesting = false,
                    reference = msg.otp.reference,
                    code = "",
                    isResending = false,
                    isResendBlocked = false,
                    error = null,
                )
            }

            CancelAccountMsg.BackedToConfirm -> {
                CancelAccountStore.State(understood = understood)
            }

            is CancelAccountMsg.CodeChanged -> {
                copy(code = msg.code, error = error.takeIf { isLocked })
            }

            is CancelAccountMsg.Tick -> {
                copy(resendSecondsLeft = msg.secondsLeft, resendCountdown = msg.countdown)
            }

            is CancelAccountMsg.ExpiryTick -> {
                copy(expiryCountdown = msg.countdown)
            }

            CancelAccountMsg.Verifying -> {
                copy(isVerifying = true, error = null)
            }

            is CancelAccountMsg.VerifyFailed -> {
                copy(isVerifying = false, error = msg.error, code = if (msg.clearCode) "" else code)
            }

            CancelAccountMsg.Resending -> {
                copy(isResending = true, error = null)
            }

            is CancelAccountMsg.ResendFailed -> {
                copy(isResending = false, error = msg.error, isResendBlocked = !msg.error.retryable)
            }

            is CancelAccountMsg.Locked -> {
                copy(isVerifying = false, isResending = false, isLocked = true, code = "", error = msg.error)
            }
        }
}
