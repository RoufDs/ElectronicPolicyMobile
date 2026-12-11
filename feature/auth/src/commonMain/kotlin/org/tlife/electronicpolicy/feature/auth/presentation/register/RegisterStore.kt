package org.tlife.electronicpolicy.feature.auth.presentation.register

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.DocumentType
import org.tlife.electronicpolicy.feature.auth.domain.model.MobileNumberValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.PassportValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationGuard

interface RegisterStore : Store<RegisterStore.Intent, RegisterStore.State, RegisterStore.Label> {
    sealed interface Intent {
        data class ChangeDocumentType(val type: DocumentType) : Intent

        data class ChangeDocumentNo(val value: String) : Intent

        data class ChangeBirthDate(val date: BirthDate) : Intent

        data class ChangeMobile(val value: String) : Intent

        data object DocumentNoFocusLost : Intent

        data object MobileFocusLost : Intent

        data object Submit : Intent
    }

    /**
     * [documentNo] is digits only for a citizen id (the UI adds the dashes with a visual transformation) and
     * upper-case letters and digits for a passport.
     */
    data class State(
        val documentType: DocumentType = DocumentType.CitizenId,
        val documentNo: String = "",
        val birthDate: BirthDate? = null,
        val mobile: String = "",
        val documentNoError: StringResource? = null,
        val birthDateError: StringResource? = null,
        val mobileError: StringResource? = null,
        val isSubmitting: Boolean = false,
        val error: ErrorUi? = null,
        /** ATTEMP_EXCEED: the request button stays disabled and is never retried automatically. */
        val isLocked: Boolean = false,
        /** The backend rejected this exact input as not retryable: editing a field unblocks it. */
        val isBlockedUntilEdit: Boolean = false,
        /** Customer look-ups that found nobody (persisted); 3 or more show the Call Center hint. */
        val failureCount: Int = 0,
    ) {
        val showCallCenterHint: Boolean
            get() = failureCount >= RegistrationGuard.FAILURES_BEFORE_HINT

        val documentNoComplete: Boolean
            get() =
                when (documentType) {
                    DocumentType.CitizenId -> documentNo.length == CitizenIdValidator.LENGTH
                    DocumentType.Passport -> documentNo.length >= PassportValidator.MIN_LENGTH
                }

        val canSubmit: Boolean
            get() =
                !isSubmitting && !isLocked && !isBlockedUntilEdit &&
                    documentNoComplete && birthDate != null && birthDateError == null &&
                    mobile.length == MobileNumberValidator.LENGTH
    }

    sealed interface Label {
        data object OtpRequested : Label
    }
}

internal sealed interface RegisterMsg {
    data class DocumentTypeChanged(val type: DocumentType) : RegisterMsg

    data class DocumentNoChanged(val value: String) : RegisterMsg

    data class BirthDateChanged(val date: BirthDate, val error: StringResource?) : RegisterMsg

    data class MobileChanged(val value: String) : RegisterMsg

    data class FieldErrors(
        val documentNo: StringResource?,
        val birthDate: StringResource?,
        val mobile: StringResource?,
    ) : RegisterMsg

    data object Submitting : RegisterMsg

    data object Submitted : RegisterMsg

    data class SubmitFailed(val error: ErrorUi) : RegisterMsg

    data class Locked(val error: ErrorUi) : RegisterMsg

    data class FailureCount(val count: Int) : RegisterMsg
}

internal object RegisterReducer : Reducer<RegisterStore.State, RegisterMsg> {
    override fun RegisterStore.State.reduce(msg: RegisterMsg): RegisterStore.State =
        when (msg) {
            is RegisterMsg.DocumentTypeChanged -> {
                if (msg.type == documentType) {
                    this
                } else {
                    copy(
                        documentType = msg.type,
                        documentNo = "",
                        documentNoError = null,
                        error = error.takeIf { isLocked },
                        isBlockedUntilEdit = false,
                    )
                }
            }

            is RegisterMsg.DocumentNoChanged -> {
                copy(
                    documentNo = msg.value,
                    documentNoError = null,
                    error = error.takeIf { isLocked },
                    isBlockedUntilEdit = false,
                )
            }

            is RegisterMsg.BirthDateChanged -> {
                copy(
                    birthDate = msg.date,
                    birthDateError = msg.error,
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
                copy(documentNoError = msg.documentNo, birthDateError = msg.birthDate, mobileError = msg.mobile)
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

            is RegisterMsg.FailureCount -> {
                copy(failureCount = msg.count)
            }
        }
}
