package org.tlife.electronicpolicy.feature.claim.data.repository

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.getOrThrow
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWork
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWorkScope
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.network.BlobUploader
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.core.network.isTransient
import org.tlife.electronicpolicy.core.network.newIdempotencyKey
import org.tlife.electronicpolicy.feature.claim.data.local.ClaimDraftLocalDataSource
import org.tlife.electronicpolicy.feature.claim.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.claim.data.mapper.toRequest
import org.tlife.electronicpolicy.feature.claim.data.mapper.wire
import org.tlife.electronicpolicy.feature.claim.data.remote.ClaimApi
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.AttachmentRefDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.SendDocumentsRequestDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.UploadUrlRequestDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.VerifyClaimOtpRequestDto
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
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
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

@Suppress("TooManyFunctions") // the claim API surface: one function per endpoint
internal class ClaimRepositoryImpl(
    private val api: ClaimApi,
    private val uploader: BlobUploader,
    private val drafts: ClaimDraftLocalDataSource,
    private val attachments: AttachmentStore,
    private val unitOfWork: UnitOfWork,
    private val session: SessionManager,
    private val clock: Clock,
    private val idempotencyKeys: IdempotencyKeys = IdempotencyKeys(),
) : ClaimRepository {
    // The catalog (claim types, hospitals, banks) changes rarely: kept for the life of the process.
    private var catalogCache: ClaimCatalog? = null

    // (reference:otp, token) of the last verified code, kept until the claim is sent.
    private var verifiedToken: Pair<String, String>? = null

    override suspend fun eligiblePolicies(): AppResult<List<ClaimablePolicy>> =
        api.eligiblePolicies().map { dto -> dto.items.map { it.toDomain() } }

    override suspend fun catalog(): AppResult<ClaimCatalog> {
        catalogCache?.let { return AppResult.Success(it) }
        return api.catalog().map { it.toDomain() }.also { result ->
            if (result is AppResult.Success) catalogCache = result.data
        }
    }

    override suspend fun draft(): AppResult<ClaimDraft?> {
        val customer = customerId() ?: return AppResult.Success(null)
        val saved = drafts.load(customer) ?: return AppResult.Success(null)
        val age = clock.now().toEpochMilliseconds() - saved.savedAtMillis
        if (age > DRAFT_LIFETIME.inWholeMilliseconds) {
            discard(customer, saved)
            return AppResult.Success(null)
        }
        return AppResult.Success(saved)
    }

    override suspend fun saveDraft(form: ClaimForm): AppResult<Unit> {
        val customer = customerId() ?: return AppResult.Failure(AppError.Unauthorized)
        val previous = drafts.load(customer)
        drafts.save(customer, form, clock.now().toEpochMilliseconds())
        // Files of the previous draft that this form no longer uses are removed.
        previous
            ?.form
            ?.attachmentIds
            ?.minus(form.attachmentIds)
            ?.forEach { attachments.delete(it) }
        return AppResult.Success(Unit)
    }

    override suspend fun deleteDraft(): AppResult<Unit> {
        val customer = customerId() ?: return AppResult.Success(Unit)
        drafts.load(customer)?.let { discard(customer, it) }
        return AppResult.Success(Unit)
    }

    override suspend fun requestOtp(): AppResult<OtpChallenge> =
        api.requestOtp(newIdempotencyKey()).map { it.toDomain() }

    override suspend fun submit(form: ClaimForm, otp: String, challenge: OtpChallenge): AppResult<ClaimReceipt> {
        // The code is checked first: a wrong code must not cost an upload and has nothing to roll back.
        // A retry after a later failure re-uses the token: an OTP can only be verified once.
        val otpKey = "${challenge.reference}:$otp"
        val token =
            verifiedToken?.takeIf { it.first == otpKey }?.second
                ?: when (
                    val verified =
                        idempotencyKeys.submit("claim-otp", otpKey) { key ->
                            api.verifyOtp(VerifyClaimOtpRequestDto(challenge.reference, otp), key)
                        }
                ) {
                    is AppResult.Success -> verified.data.token.also { verifiedToken = otpKey to it }
                    is AppResult.Failure -> return verified
                }
        val fingerprint = "$token:${form.policyId}:${form.amount}:${form.admitDate}:${form.filesToSend.size}"
        return idempotencyKeys.submit("claim-submit", fingerprint) { key ->
            unitOfWork.execute {
                // true once the claim request may have reached the backend: its files must then be kept.
                var outcomeUnknown = false
                val refs = upload(form.filesToSend) { outcomeUnknown }
                val sent = api.submit(form.toRequest(token, refs), key)
                if (sent is AppResult.Failure && sent.error.isTransient) outcomeUnknown = true
                val receipt = sent.getOrThrow().toDomain()
                verifiedToken = null
                onCommit {
                    customerId()?.let { drafts.delete(it) }
                    form.attachmentIds.forEach { attachments.delete(it) }
                }
                receipt
            }
        }
    }

    override suspend fun history(page: Int): AppResult<ClaimPage> = api.history(page).map { it.toDomain() }

    override suspend fun detail(claimNo: String): AppResult<ClaimDetail> = api.detail(claimNo).map { it.toDomain() }

    override suspend fun sendMoreDocuments(claimNo: String, files: List<ClaimAttachment>): AppResult<Unit> {
        val fingerprint = "$claimNo:${files.joinToString(",") { it.id }}"
        return idempotencyKeys.submit("claim-docs", fingerprint) { key ->
            unitOfWork.execute {
                var outcomeUnknown = false
                val refs = upload(files.map { AttachmentSlot.Other to it }) { outcomeUnknown }
                val sent = api.sendDocuments(claimNo, SendDocumentsRequestDto(refs), key)
                if (sent is AppResult.Failure && sent.error.isTransient) outcomeUnknown = true
                sent.getOrThrow()
                onCommit { files.forEach { attachments.delete(it.id) } }
            }
        }
    }

    /**
     * Uploads each file to its pre-signed URL. Each upload registers its compensation (delete the stored file), unless
     * [outcomeUnknown]: when the request that references the files may have succeeded, deleting them would break it.
     */
    private suspend fun UnitOfWorkScope.upload(
        files: List<Pair<AttachmentSlot, ClaimAttachment>>,
        outcomeUnknown: () -> Boolean,
    ): List<AttachmentRefDto> =
        files.map { (slot, file) ->
            val bytes = attachments.read(file.id) ?: throw AppException(AppError.Local("attachment missing"))
            val target =
                api
                    .uploadUrl(
                        UploadUrlRequestDto(file.name, file.mimeType, file.sizeBytes, slot.wire()),
                        newIdempotencyKey(),
                    ).getOrThrow()
            uploader.put(target.url, bytes, file.mimeType).getOrThrow()
            onRollback { if (!outcomeUnknown()) api.deleteAttachment(target.blobId) }
            AttachmentRefDto(target.blobId, slot.wire(), file.name, file.mimeType)
        }

    private suspend fun discard(customer: String, saved: ClaimDraft) {
        drafts.delete(customer)
        saved.form.attachmentIds.forEach { attachments.delete(it) }
    }

    private suspend fun customerId(): String? = session.customerId()

    private companion object {
        val DRAFT_LIFETIME = 30.days
    }
}
