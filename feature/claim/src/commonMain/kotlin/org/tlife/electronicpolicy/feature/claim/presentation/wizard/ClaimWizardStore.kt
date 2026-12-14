package org.tlife.electronicpolicy.feature.claim.presentation.wizard

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimCatalog
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimablePolicy
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimField
import org.tlife.electronicpolicy.feature.claim.domain.validation.FieldError
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_CONSENT

/** V6 18-22: the five-step claim form, with the OTP confirmation as a sheet over the last step. */
internal interface ClaimWizardStore : Store<ClaimWizardStore.Intent, ClaimWizardStore.State, ClaimWizardStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        /** Previous step; from the first step it leaves the form. Closes the OTP sheet first when it is open. */
        data object Back : Intent

        data object Next : Intent

        /** "Edit" on the review: jump back to [step]. */
        data class GoToStep(val step: Int) : Intent

        data object SaveDraft : Intent

        data class Edit(val edit: FormEdit) : Intent

        data class Pick(val slot: AttachmentSlot, val source: PickSource) : Intent

        data class RemoveFile(val slot: AttachmentSlot, val id: String) : Intent

        data object DismissNotice : Intent

        data class OtpChanged(val code: String) : Intent

        data object SubmitOtp : Intent

        data object ResendOtp : Intent

        data object CloseOtp : Intent

        /** The consent step's "other ways to claim" link. */
        data object OpenContact : Intent
    }

    data class State(
        val phase: Phase = Phase.Loading,
        val error: ErrorUi? = null,
        val step: Int = STEP_CONSENT,
        val form: ClaimForm = ClaimForm(policyId = ""),
        val catalog: ClaimCatalog? = null,
        val policy: ClaimablePolicy? = null,
        val errors: Map<ClaimField, FieldError> = emptyMap(),
        val display: ClaimDisplay = ClaimDisplay(),
        /** Today in Thailand (ISO): the latest date a hospital stay can have. */
        val today: String = "",
        /** The box a picker is open for / a file is being copied into. */
        val pickingSlot: AttachmentSlot? = null,
        val savingDraft: Boolean = false,
        val requestingOtp: Boolean = false,
        val notice: Notice? = null,
        val otp: OtpState? = null,
    )

    enum class Phase { Loading, Failed, Ready }

    sealed interface Label {
        /** The form is closed without sending. */
        data object Leave : Label

        data class Submitted(val claimNo: String) : Label

        data object OpenContact : Label
    }
}

/** A short message shown once over the form (snackbar). */
internal sealed interface Notice {
    data object DraftSaved : Notice

    data class Failed(val error: ErrorUi) : Notice
}

/** The OTP sheet. [resendIn] counts down in seconds; the "send again" action is enabled at 0. */
internal data class OtpState(
    val reference: String,
    val code: String = "",
    val resendIn: Int = 0,
    val submitting: Boolean = false,
    val resending: Boolean = false,
    val error: ErrorUi? = null,
)

internal sealed interface ClaimWizardMsg {
    data object Loading : ClaimWizardMsg

    data class Failed(val error: ErrorUi) : ClaimWizardMsg

    data class Loaded(
        val catalog: ClaimCatalog,
        val policy: ClaimablePolicy,
        val form: ClaimForm,
        val display: ClaimDisplay,
        val today: String,
    ) : ClaimWizardMsg

    data class Form(val form: ClaimForm, val display: ClaimDisplay, val clearedErrors: Set<ClaimField>) : ClaimWizardMsg

    data class Step(val step: Int) : ClaimWizardMsg

    data class Errors(val errors: Map<ClaimField, FieldError>) : ClaimWizardMsg

    data class Picking(val slot: AttachmentSlot?) : ClaimWizardMsg

    data class Saving(val saving: Boolean) : ClaimWizardMsg

    data class RequestingOtp(val requesting: Boolean) : ClaimWizardMsg

    data class ShowNotice(val notice: Notice?) : ClaimWizardMsg

    data class OtpOpened(val otp: OtpState) : ClaimWizardMsg

    data class OtpCode(val code: String) : ClaimWizardMsg

    data class OtpTick(val resendIn: Int) : ClaimWizardMsg

    data class OtpSubmitting(val submitting: Boolean) : ClaimWizardMsg

    data class OtpResending(val resending: Boolean) : ClaimWizardMsg

    data class OtpFailed(val error: ErrorUi) : ClaimWizardMsg

    data object OtpClosed : ClaimWizardMsg
}

@Suppress("CyclomaticComplexMethod", "LongMethod") // one branch per message
internal object ClaimWizardReducer : Reducer<ClaimWizardStore.State, ClaimWizardMsg> {
    override fun ClaimWizardStore.State.reduce(msg: ClaimWizardMsg): ClaimWizardStore.State =
        when (msg) {
            ClaimWizardMsg.Loading -> {
                copy(phase = ClaimWizardStore.Phase.Loading, error = null)
            }

            is ClaimWizardMsg.Failed -> {
                copy(phase = ClaimWizardStore.Phase.Failed, error = msg.error)
            }

            is ClaimWizardMsg.Loaded -> {
                copy(
                    phase = ClaimWizardStore.Phase.Ready,
                    error = null,
                    catalog = msg.catalog,
                    policy = msg.policy,
                    form = msg.form,
                    display = msg.display,
                    today = msg.today,
                )
            }

            is ClaimWizardMsg.Form -> {
                copy(form = msg.form, display = msg.display, errors = errors - msg.clearedErrors)
            }

            is ClaimWizardMsg.Step -> {
                copy(step = msg.step, errors = emptyMap())
            }

            is ClaimWizardMsg.Errors -> {
                copy(errors = msg.errors)
            }

            is ClaimWizardMsg.Picking -> {
                copy(pickingSlot = msg.slot)
            }

            is ClaimWizardMsg.Saving -> {
                copy(savingDraft = msg.saving)
            }

            is ClaimWizardMsg.RequestingOtp -> {
                copy(requestingOtp = msg.requesting)
            }

            is ClaimWizardMsg.ShowNotice -> {
                copy(notice = msg.notice)
            }

            is ClaimWizardMsg.OtpOpened -> {
                copy(otp = msg.otp, requestingOtp = false)
            }

            is ClaimWizardMsg.OtpCode -> {
                copy(otp = otp?.copy(code = msg.code, error = null))
            }

            is ClaimWizardMsg.OtpTick -> {
                copy(otp = otp?.copy(resendIn = msg.resendIn))
            }

            is ClaimWizardMsg.OtpSubmitting -> {
                copy(otp = otp?.copy(submitting = msg.submitting, error = null))
            }

            is ClaimWizardMsg.OtpResending -> {
                copy(otp = otp?.copy(resending = msg.resending))
            }

            is ClaimWizardMsg.OtpFailed -> {
                copy(otp = otp?.copy(submitting = false, resending = false, error = msg.error))
            }

            ClaimWizardMsg.OtpClosed -> {
                copy(otp = null)
            }
        }
}
