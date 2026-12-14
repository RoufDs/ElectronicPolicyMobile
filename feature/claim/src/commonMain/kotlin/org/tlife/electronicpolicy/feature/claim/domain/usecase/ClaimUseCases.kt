package org.tlife.electronicpolicy.feature.claim.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.media.FilePicker
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimAttachment
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimCatalog
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDetail
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDraft
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimPage
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimReceipt
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimablePolicy
import org.tlife.electronicpolicy.feature.claim.domain.model.OtpChallenge
import org.tlife.electronicpolicy.feature.claim.domain.repository.ClaimRepository

internal class GetClaimablePoliciesUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, List<ClaimablePolicy>>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.eligiblePolicies()
}

internal class GetClaimCatalogUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, ClaimCatalog>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.catalog()
}

internal class GetClaimDraftUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, ClaimDraft?>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.draft()
}

internal class SaveClaimDraftUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<ClaimForm, Unit>(dispatcher) {
    override suspend fun execute(params: ClaimForm) = repository.saveDraft(params)
}

internal class DeleteClaimDraftUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.deleteDraft()
}

/** Opens the camera / photo library / file picker; the file goes to the private store. Success(null) = cancelled. */
internal class PickAttachmentUseCase(
    private val picker: FilePicker,
    dispatcher: CoroutineDispatcher,
) : UseCase<PickSource, ClaimAttachment?>(dispatcher) {
    override suspend fun execute(params: PickSource): AppResult<ClaimAttachment?> =
        when (val result = picker.pick(params)) {
            is AppResult.Success -> {
                AppResult.Success(result.data?.let { ClaimAttachment(it.id, it.name, it.mimeType, it.sizeBytes) })
            }

            is AppResult.Failure -> {
                result
            }
        }
}

/** Removes a file the customer attached but does not want any more. */
internal class RemoveAttachmentUseCase(
    private val store: AttachmentStore,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Unit>(dispatcher) {
    override suspend fun execute(params: String): AppResult<Unit> {
        store.delete(params)
        return AppResult.Success(Unit)
    }
}

internal class RequestClaimOtpUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, OtpChallenge>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.requestOtp()
}

internal data class SubmitClaimParams(val form: ClaimForm, val otp: String, val challenge: OtpChallenge)

internal class SubmitClaimUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<SubmitClaimParams, ClaimReceipt>(dispatcher) {
    override suspend fun execute(params: SubmitClaimParams): AppResult<ClaimReceipt> {
        if (params.otp.length != OTP_LENGTH) return AppResult.Failure(AppError.Validation(mapOf("otp" to "length")))
        return repository.submit(params.form, params.otp, params.challenge)
    }

    private companion object {
        const val OTP_LENGTH = 6
    }
}

internal class GetClaimHistoryPageUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Int, ClaimPage>(dispatcher) {
    override suspend fun execute(params: Int) = repository.history(params)
}

internal class GetClaimDetailUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, ClaimDetail>(dispatcher) {
    override suspend fun execute(params: String) = repository.detail(params)
}

internal data class SendMoreDocumentsParams(val claimNo: String, val files: List<ClaimAttachment>)

internal class SendMoreDocumentsUseCase(
    private val repository: ClaimRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<SendMoreDocumentsParams, Unit>(dispatcher) {
    override suspend fun execute(params: SendMoreDocumentsParams): AppResult<Unit> =
        if (params.files.isEmpty()) {
            AppResult.Failure(AppError.Validation(mapOf("files" to "empty")))
        } else {
            repository.sendMoreDocuments(params.claimNo, params.files)
        }
}
