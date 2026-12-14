package org.tlife.electronicpolicy.feature.change.data.repository

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.getOrThrow
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWork
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWorkScope
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.network.BlobUploader
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.core.network.isTransient
import org.tlife.electronicpolicy.core.network.newIdempotencyKey
import org.tlife.electronicpolicy.feature.change.data.mapper.SLOT_HOUSE_REGISTRATION
import org.tlife.electronicpolicy.feature.change.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.change.data.mapper.toRequest
import org.tlife.electronicpolicy.feature.change.data.remote.ChangeApi
import org.tlife.electronicpolicy.feature.change.data.remote.dto.AttachmentRefDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.UploadUrlRequestDto
import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeAttachment
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeablePolicy
import org.tlife.electronicpolicy.feature.change.domain.model.CurrentAddress
import org.tlife.electronicpolicy.feature.change.domain.repository.ChangeRepository

internal class ChangeRepositoryImpl(
    private val api: ChangeApi,
    private val uploader: BlobUploader,
    private val attachments: AttachmentStore,
    private val unitOfWork: UnitOfWork,
    private val idempotencyKeys: IdempotencyKeys = IdempotencyKeys(),
) : ChangeRepository {
    // The address lists change rarely: kept for the life of the process.
    private var catalogCache: AddressCatalog? = null

    override suspend fun policies(): AppResult<List<ChangeablePolicy>> =
        api.policies().map { dto -> dto.items.map { it.toDomain() } }

    override suspend fun addressCatalog(): AppResult<AddressCatalog> {
        catalogCache?.let { return AppResult.Success(it) }
        return api.addressCatalog().map { it.toDomain() }.also { result ->
            if (result is AppResult.Success) catalogCache = result.data
        }
    }

    override suspend fun currentAddress(policyId: String?): AppResult<CurrentAddress> =
        api.currentAddress(policyId).map { it.toDomain() }

    override suspend fun submitAddress(form: AddressForm): AppResult<ChangeRequest> {
        val fingerprint =
            listOf(
                form.policyId.orEmpty(),
                form.type.name,
                form.houseNo,
                form.moo,
                form.soi,
                form.building,
                form.road,
                form.province,
                form.district,
                form.subdistrict,
                form.postalCode,
                form.documents.joinToString(",") { it.id },
            ).joinToString("|")
        return idempotencyKeys.submit("change-address", fingerprint) { key ->
            unitOfWork.execute {
                // true once the request may have reached the backend: its files must then be kept.
                var outcomeUnknown = false
                val refs = upload(form.documents) { outcomeUnknown }
                val sent = api.submitAddress(form.toRequest(refs), key)
                if (sent is AppResult.Failure && sent.error.isTransient) outcomeUnknown = true
                val request = sent.getOrThrow().toDomain()
                onCommit { form.documents.forEach { attachments.delete(it.id) } }
                request
            }
        }
    }

    override suspend fun requests(): AppResult<List<ChangeRequest>> =
        api.requests().map { dto -> dto.items.map { it.toDomain() }.sortedByDescending { it.submittedAt } }

    override suspend fun request(refNo: String): AppResult<ChangeRequest> =
        when (val result = requests()) {
            is AppResult.Success -> {
                result.data
                    .firstOrNull { it.refNo == refNo }
                    ?.let { AppResult.Success(it) }
                    ?: AppResult.Failure(AppError.Local("change request not found"))
            }

            is AppResult.Failure -> {
                result
            }
        }

    /**
     * Uploads each file to its pre-signed URL. Each upload registers its compensation (delete the stored file), unless
     * [outcomeUnknown]: when the request that references the files may have succeeded, deleting them would break it.
     */
    private suspend fun UnitOfWorkScope.upload(
        files: List<ChangeAttachment>,
        outcomeUnknown: () -> Boolean,
    ): List<AttachmentRefDto> =
        files.map { file ->
            val bytes = attachments.read(file.id) ?: throw AppException(AppError.Local("attachment missing"))
            val target =
                api
                    .uploadUrl(
                        UploadUrlRequestDto(file.name, file.mimeType, file.sizeBytes, SLOT_HOUSE_REGISTRATION),
                        newIdempotencyKey(),
                    ).getOrThrow()
            uploader.put(target.url, bytes, file.mimeType).getOrThrow()
            onRollback { if (!outcomeUnknown()) api.deleteAttachment(target.blobId) }
            AttachmentRefDto(target.blobId, SLOT_HOUSE_REGISTRATION, file.name, file.mimeType)
        }
}
