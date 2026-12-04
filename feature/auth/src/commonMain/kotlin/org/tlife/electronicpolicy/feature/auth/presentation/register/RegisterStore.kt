package org.tlife.electronicpolicy.feature.auth.presentation.register

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.MobileNumberValidator

interface RegisterStore : Store<RegisterStore.Intent, RegisterStore.State, RegisterStore.Label> {
    sealed interface Intent {
        data class ChangeCitizenId(val value: String) : Intent

        data class ChangeMobile(val value: String) : Intent

        data object CitizenIdFocusLost : Intent

        data object MobileFocusLost : Intent

        data object Submit : Intent
    }

    /** Field values are digits only; the UI adds the dashes with a visual transformation. */
    data class State(
        val citizenId: String = "",
        val mobile: String = "",
        val citizenIdError: StringResource? = null,
        val mobileError: StringResource? = null,
        val isSubmitting: Boolean = false,
        val error: ErrorUi? = null,
        /** ATTEMP_EXCEED: the request button stays disabled and is never retried automatically. */
        val isLocked: Boolean = false,
        /** The backend rejected this exact input as not retryable: editing a field unblocks it. */
        val isBlockedUntilEdit: Boolean = false,
    ) {
        val canSubmit: Boolean
            get() =
                !isSubmitting && !isLocked && !isBlockedUntilEdit &&
                    citizenId.length == CitizenIdValidator.LENGTH && mobile.length == MobileNumberValidator.LENGTH
    }

    sealed interface Label {
        data object OtpRequested : Label
    }
}

internal sealed interface RegisterMsg {
    data class CitizenIdChanged(val value: String) : RegisterMsg

    data class MobileChanged(val value: String) : RegisterMsg

    data class FieldErrors(val citizenId: StringResource?, val mobile: StringResource?) : RegisterMsg

    data object Submitting : RegisterMsg

    data object Submitted : RegisterMsg

    data class SubmitFailed(val error: ErrorUi) : RegisterMsg

    data class Locked(val error: ErrorUi) : RegisterMsg
}

internal object RegisterReducer : Reducer<RegisterStore.State, RegisterMsg> {
    override fun RegisterStore.State.reduce(msg: RegisterMsg): RegisterStore.State =
        when (msg) {
            is RegisterMsg.CitizenIdChanged -> {
                copy(
                    citizenId = msg.value,
                    citizenIdError = null,
                    error = error.takeIf { isLocked },
                    isBlockedUntilEdit = false,
                )
            }

            is RegisterMsg.MobileChanged -> {
                copy(
                    mobile = msg.value,
                    mobileError = null,
                    error = error.takeIf { isLocked },
                    isBlockedUntilEdit = false,
                )
            }

            is RegisterMsg.FieldErrors -> {
                copy(citizenIdError = msg.citizenId, mobileError = msg.mobile)
            }

            RegisterMsg.Submitting -> {
                copy(isSubmitting = true, error = null)
            }

            RegisterMsg.Submitted -> {
                copy(isSubmitting = false)
            }

            is RegisterMsg.SubmitFailed -> {
                copy(isSubmitting = false, error = msg.error, isBlockedUntilEdit = !msg.error.retryable)
            }

            is RegisterMsg.Locked -> {
                copy(isSubmitting = false, isLocked = true, error = msg.error)
            }
        }
}
