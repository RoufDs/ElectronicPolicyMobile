package org.tlife.electronicpolicy.feature.claim.presentation.wizard

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.format.thailandIsoDate
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.claim_draft_missing
import org.tlife.electronicpolicy.core.resources.claim_policy_unavailable
import org.tlife.electronicpolicy.core.resources.otp_error_expired
import org.tlife.electronicpolicy.core.resources.otp_error_invalid
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.OtpChallenge
import org.tlife.electronicpolicy.feature.claim.domain.usecase.DeleteClaimDraftUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimCatalogUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimDraftUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimablePoliciesUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.PickAttachmentUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.RemoveAttachmentUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.RequestClaimOtpUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SaveClaimDraftUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SubmitClaimParams
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SubmitClaimUseCase
import org.tlife.electronicpolicy.feature.claim.domain.validation.CLAIM_STEPS
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimField
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimValidator
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_CONSENT
import org.tlife.electronicpolicy.feature.claim.presentation.common.ClaimReceiptHolder
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/** Every use case the wizard needs, so the factory's constructor stays readable. */
internal class ClaimWizardUseCases(
    val getCatalog: GetClaimCatalogUseCase,
    val getPolicies: GetClaimablePoliciesUseCase,
    val getDraft: GetClaimDraftUseCase,
    val saveDraft: SaveClaimDraftUseCase,
    val deleteDraft: DeleteClaimDraftUseCase,
    val pickAttachment: PickAttachmentUseCase,
    val removeAttachment: RemoveAttachmentUseCase,
    val requestOtp: RequestClaimOtpUseCase,
    val submitClaim: SubmitClaimUseCase,
)

internal class ClaimWizardStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val clock: Clock,
    private val useCases: ClaimWizardUseCases,
    private val receipts: ClaimReceiptHolder,
) {
    /** [policyId] starts a new claim for that policy; [resume] continues the saved draft instead. */
    fun create(policyId: String?, resume: Boolean): ClaimWizardStore =
        object :
            ClaimWizardStore,
            Store<ClaimWizardStore.Intent, ClaimWizardStore.State, ClaimWizardStore.Label> by storeFactory.create(
                name = "ClaimWizardStore",
                initialState = ClaimWizardStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = { ExecutorImpl(policyId, resume) },
                reducer = ClaimWizardReducer,
            ) {}

    @Suppress("TooManyFunctions") // one function per wizard action
    private inner class ExecutorImpl(
        private val policyId: String?,
        private val resume: Boolean,
    ) : BaseExecutor<ClaimWizardStore.Intent, Unit, ClaimWizardStore.State, ClaimWizardMsg, ClaimWizardStore.Label>(
            session,
            mainContext,
        ) {
        // Files picked in this session, and the files the saved draft refers to: anything else is deleted on exit.
        private val picked = mutableSetOf<String>()
        private var savedIds: Set<String> = emptySet()
        private var countdown: Job? = null

        override fun executeAction(action: Unit) = load()

        @Suppress("CyclomaticComplexMethod") // one branch per intent
        override fun executeIntent(intent: ClaimWizardStore.Intent) {
            when (intent) {
                ClaimWizardStore.Intent.Retry -> {
                    load()
                }

                ClaimWizardStore.Intent.Back -> {
                    back()
                }

                ClaimWizardStore.Intent.Next -> {
                    next()
                }

                is ClaimWizardStore.Intent.GoToStep -> {
                    dispatch(ClaimWizardMsg.Step(intent.step))
                }

                ClaimWizardStore.Intent.SaveDraft -> {
                    saveDraft()
                }

                is ClaimWizardStore.Intent.Edit -> {
                    edit(intent.edit)
                }

                is ClaimWizardStore.Intent.Pick -> {
                    pick(intent.slot, intent.source)
                }

                is ClaimWizardStore.Intent.RemoveFile -> {
                    removeFile(intent.slot, intent.id)
                }

                ClaimWizardStore.Intent.DismissNotice -> {
                    dispatch(ClaimWizardMsg.ShowNotice(null))
                }

                is ClaimWizardStore.Intent.OtpChanged -> {
                    dispatch(
                        ClaimWizardMsg.OtpCode(intent.code.filter(Char::isDigit).take(OTP_LENGTH)),
                    )
                }

                ClaimWizardStore.Intent.SubmitOtp -> {
                    submit()
                }

                ClaimWizardStore.Intent.ResendOtp -> {
                    resend()
                }

                ClaimWizardStore.Intent.CloseOtp -> {
                    closeOtp()
                }

                ClaimWizardStore.Intent.OpenContact -> {
                    publish(ClaimWizardStore.Label.OpenContact)
                }
            }
        }

        private fun load() {
            dispatch(ClaimWizardMsg.Loading)
            scope.launch {
                val (catalog, policies, draft) =
                    coroutineScope {
                        val catalogJob = async { useCases.getCatalog(Unit) }
                        val policiesJob = async { useCases.getPolicies(Unit) }
                        val draftJob = async { if (resume) useCases.getDraft(Unit) else AppResult.Success(null) }
                        Triple(catalogJob.await(), policiesJob.await(), draftJob.await())
                    }
                val failure = listOf(catalog, policies, draft).filterIsInstance<AppResult.Failure>().firstOrNull()
                if (failure != null) return@launch fail(failure.error)
                val catalogData = (catalog as AppResult.Success).data
                val policyList = (policies as AppResult.Success).data
                val saved = (draft as AppResult.Success).data
                if (resume &&
                    saved == null
                ) {
                    return@launch dispatch(
                        ClaimWizardMsg.Failed(ErrorUi(Res.string.claim_draft_missing, retryable = false)),
                    )
                }
                val form = saved?.form ?: ClaimForm(policyId = policyId.orEmpty())
                val policy =
                    policyList.firstOrNull { it.id == form.policyId }
                        ?: return@launch dispatch(
                            ClaimWizardMsg.Failed(ErrorUi(Res.string.claim_policy_unavailable, retryable = false)),
                        )
                savedIds = saved?.form?.attachmentIds.orEmpty()
                dispatch(
                    ClaimWizardMsg.Loaded(
                        catalogData,
                        policy,
                        form,
                        buildDisplay(form, catalogData, policy),
                        thailandIsoDate(clock.now()),
                    ),
                )
            }
        }

        private fun fail(error: AppError) {
            if (!handleUnauthorized(error)) dispatch(ClaimWizardMsg.Failed(error.toErrorUi()))
        }

        private fun back() {
            val state = state()
            when {
                state.otp != null -> closeOtp()
                state.step > STEP_CONSENT -> dispatch(ClaimWizardMsg.Step(state.step - 1))
                else -> leave()
            }
        }

        /** Closing the form drops the files that were never saved in a draft. */
        private fun leave() {
            scope.launch {
                (picked - savedIds).forEach { useCases.removeAttachment(it) }
                publish(ClaimWizardStore.Label.Leave)
            }
        }

        private fun next() {
            val state = state()
            val catalog = state.catalog ?: return
            val errors = ClaimValidator.validate(state.step, state.form, catalog, thailandIsoDate(clock.now()))
            when {
                errors.isNotEmpty() -> dispatch(ClaimWizardMsg.Errors(errors))
                state.step < CLAIM_STEPS -> dispatch(ClaimWizardMsg.Step(state.step + 1))
                else -> startOtp()
            }
        }

        private fun edit(edit: FormEdit) {
            val state = state()
            commit(state.form.edit(edit), edit.clears())
        }

        private fun commit(form: ClaimForm, clears: Set<ClaimField>) {
            val state = state()
            dispatch(ClaimWizardMsg.Form(form, buildDisplay(form, state.catalog, state.policy), clears))
        }

        private fun saveDraft() {
            if (state().savingDraft) return
            val form = state().form
            launchResult(
                onStart = { dispatch(ClaimWizardMsg.Saving(true)) },
                onError = {
                    dispatch(ClaimWizardMsg.Saving(false))
                    dispatch(ClaimWizardMsg.ShowNotice(Notice.Failed(it.toErrorUi())))
                },
                block = { useCases.saveDraft(form) },
            ) {
                // Files no longer in the form (removed before saving) can go now.
                (picked - form.attachmentIds).forEach { id -> scope.launch { useCases.removeAttachment(id) } }
                picked.retainAll(form.attachmentIds)
                savedIds = form.attachmentIds
                dispatch(ClaimWizardMsg.Saving(false))
                dispatch(ClaimWizardMsg.ShowNotice(Notice.DraftSaved))
            }
        }

        private fun pick(slot: AttachmentSlot, source: PickSource) {
            val state = state()
            if (state.pickingSlot != null) return
            launchResult(
                onStart = { dispatch(ClaimWizardMsg.Picking(slot)) },
                onError = {
                    dispatch(ClaimWizardMsg.Picking(null))
                    dispatch(ClaimWizardMsg.ShowNotice(Notice.Failed(it.toErrorUi())))
                },
                block = { useCases.pickAttachment(source) },
            ) { file ->
                dispatch(ClaimWizardMsg.Picking(null))
                if (file != null) {
                    picked += file.id
                    val form = state().form
                    commit(form.copy(attachments = form.attachments + (slot to form.files(slot) + file)), slot.clears())
                }
            }
        }

        private fun removeFile(slot: AttachmentSlot, id: String) {
            val form = state().form
            // The file itself is deleted on save / exit: a saved draft may still refer to it until then.
            commit(
                form.copy(attachments = form.attachments + (slot to form.files(slot).filterNot { it.id == id })),
                slot.clears(),
            )
        }

        private fun startOtp() {
            if (state().requestingOtp) return
            launchResult(
                onStart = { dispatch(ClaimWizardMsg.RequestingOtp(true)) },
                onError = {
                    dispatch(ClaimWizardMsg.RequestingOtp(false))
                    dispatch(ClaimWizardMsg.ShowNotice(Notice.Failed(it.toErrorUi())))
                },
                block = { useCases.requestOtp(Unit) },
            ) { challenge ->
                dispatch(
                    ClaimWizardMsg.OtpOpened(OtpState(challenge.reference, resendIn = challenge.resendAfterSeconds)),
                )
                startCountdown(challenge.resendAfterSeconds)
            }
        }

        private fun resend() {
            val otp = state().otp ?: return
            if (otp.resendIn > 0 || otp.resending || otp.submitting) return
            launchResult(
                onStart = { dispatch(ClaimWizardMsg.OtpResending(true)) },
                onError = { dispatch(ClaimWizardMsg.OtpFailed(it.otpError())) },
                block = { useCases.requestOtp(Unit) },
            ) { challenge ->
                dispatch(
                    ClaimWizardMsg.OtpOpened(OtpState(challenge.reference, resendIn = challenge.resendAfterSeconds)),
                )
                startCountdown(challenge.resendAfterSeconds)
            }
        }

        private fun startCountdown(seconds: Int) {
            countdown?.cancel()
            countdown =
                scope.launch {
                    var left = seconds
                    while (left > 0) {
                        delay(ONE_SECOND_MS)
                        left--
                        dispatch(ClaimWizardMsg.OtpTick(left))
                    }
                }
        }

        private fun closeOtp() {
            val otp = state().otp ?: return
            if (otp.submitting) return // a claim being sent cannot be taken back
            countdown?.cancel()
            dispatch(ClaimWizardMsg.OtpClosed)
        }

        private fun submit() {
            val state = state()
            val otp = state.otp ?: return
            if (otp.submitting || otp.code.length != OTP_LENGTH) return
            val challenge = OtpChallenge(otp.reference, otp.resendIn)
            launchResult(
                onStart = { dispatch(ClaimWizardMsg.OtpSubmitting(true)) },
                onError = { dispatch(ClaimWizardMsg.OtpFailed(it.otpError())) },
                block = { useCases.submitClaim(SubmitClaimParams(state.form, otp.code, challenge)) },
            ) { receipt ->
                countdown?.cancel()
                picked.clear()
                savedIds = emptySet()
                receipts.put(receipt)
                publish(ClaimWizardStore.Label.Submitted(receipt.no))
            }
        }
    }
}

private const val OTP_LENGTH = 6
private const val ONE_SECOND_MS = 1_000L

private fun AttachmentSlot.clears(): Set<ClaimField> =
    when (this) {
        AttachmentSlot.BankBook -> setOf(ClaimField.BankBook)
        AttachmentSlot.Receipt, AttachmentSlot.MedicalCert -> setOf(ClaimField.Documents)
        AttachmentSlot.Other -> emptySet()
    }

private fun AppError.otpError(): ErrorUi =
    when {
        this is AppError.Api && code == ApiErrorCode.OTP_INVALID -> ErrorUi(Res.string.otp_error_invalid)
        this is AppError.Api && code == ApiErrorCode.OTP_EXPIRED -> ErrorUi(Res.string.otp_error_expired)
        else -> toErrorUi()
    }
