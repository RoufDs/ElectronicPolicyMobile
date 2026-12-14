package org.tlife.electronicpolicy.feature.change.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.idempotencyKey
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.core.network.safeApiCallNoData
import org.tlife.electronicpolicy.feature.change.data.remote.dto.AddressCatalogDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeRequestDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeRequestsDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeablePoliciesDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.CurrentAddressDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.SubmitAddressRequestDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.UploadUrlDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.UploadUrlRequestDto

/**
 * Proposed routes (mock only until API Core confirms): GET change/policies, GET change/address-catalog,
 * GET change/address/current?policyId=, POST change/attachments/upload-url, DELETE change/attachments/{blobId},
 * POST change/requests (Idempotency-Key), GET change/requests.
 * POSTs are never retried automatically; each carries an Idempotency-Key.
 */
internal class ChangeApi(private val client: HttpClient) {
    suspend fun policies(): AppResult<ChangeablePoliciesDto> = safeApiCall { client.get(POLICIES) }

    suspend fun addressCatalog(): AppResult<AddressCatalogDto> = safeApiCall { client.get(ADDRESS_CATALOG) }

    suspend fun currentAddress(policyId: String?): AppResult<CurrentAddressDto> =
        safeApiCall {
            client.get(ADDRESS_CURRENT) {
                if (policyId != null) parameter("policyId", policyId)
            }
        }

    suspend fun uploadUrl(body: UploadUrlRequestDto, idempotencyKey: String): AppResult<UploadUrlDto> =
        safeApiCall {
            client.post(UPLOAD_URL) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    /** Compensation for an upload when the request could not be sent. */
    suspend fun deleteAttachment(blobId: String): AppResult<Unit> =
        safeApiCallNoData { client.delete("$ATTACHMENTS/$blobId") }

    suspend fun submitAddress(body: SubmitAddressRequestDto, idempotencyKey: String): AppResult<ChangeRequestDto> =
        safeApiCall {
            client.post(REQUESTS) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    suspend fun requests(): AppResult<ChangeRequestsDto> = safeApiCall { client.get(REQUESTS) }

    companion object {
        const val POLICIES = "change/policies"
        const val ADDRESS_CATALOG = "change/address-catalog"
        const val ADDRESS_CURRENT = "change/address/current"
        const val UPLOAD_URL = "change/attachments/upload-url"
        const val ATTACHMENTS = "change/attachments"
        const val REQUESTS = "change/requests"
    }
}
