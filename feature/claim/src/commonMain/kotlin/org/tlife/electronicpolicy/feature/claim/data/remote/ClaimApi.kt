package org.tlife.electronicpolicy.feature.claim.data.remote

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
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.CatalogDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimDetailDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimListDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimOtpTokenDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimReceiptDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.EligiblePoliciesDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.OtpChallengeDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.SendDocumentsRequestDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.SubmitClaimRequestDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.UploadUrlDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.UploadUrlRequestDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.VerifyClaimOtpRequestDto

/** POSTs are never retried automatically; each carries an Idempotency-Key. */
internal class ClaimApi(private val client: HttpClient) {
    suspend fun eligiblePolicies(): AppResult<EligiblePoliciesDto> = safeApiCall { client.get(ELIGIBLE) }

    suspend fun catalog(): AppResult<CatalogDto> = safeApiCall { client.get(CATALOG) }

    suspend fun requestOtp(idempotencyKey: String): AppResult<OtpChallengeDto> =
        safeApiCall { client.post(OTP) { idempotencyKey(idempotencyKey) } }

    suspend fun verifyOtp(body: VerifyClaimOtpRequestDto, idempotencyKey: String): AppResult<ClaimOtpTokenDto> =
        safeApiCall {
            client.post(OTP_VERIFY) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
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

    /** Compensation for an upload when the claim could not be sent. */
    suspend fun deleteAttachment(blobId: String): AppResult<Unit> =
        safeApiCallNoData { client.delete("$ATTACHMENTS/$blobId") }

    suspend fun submit(body: SubmitClaimRequestDto, idempotencyKey: String): AppResult<ClaimReceiptDto> =
        safeApiCall {
            client.post(CLAIMS) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    suspend fun history(page: Int): AppResult<ClaimListDto> =
        safeApiCall {
            client.get(CLAIMS) {
                parameter("page", page)
                parameter("size", PAGE_SIZE)
            }
        }

    suspend fun detail(claimNo: String): AppResult<ClaimDetailDto> = safeApiCall { client.get("$CLAIMS/$claimNo") }

    suspend fun sendDocuments(claimNo: String, body: SendDocumentsRequestDto, idempotencyKey: String): AppResult<Unit> =
        safeApiCallNoData {
            client.post("$CLAIMS/$claimNo/documents") {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    companion object {
        // Proposed routes, to confirm with API Core.
        const val CLAIMS = "claims"
        const val ELIGIBLE = "claims/eligible-policies"
        const val CATALOG = "claims/catalog"
        const val OTP = "claims/otp"
        const val OTP_VERIFY = "claims/otp/verify"
        const val UPLOAD_URL = "claims/attachments/upload-url"
        const val ATTACHMENTS = "claims/attachments"
        const val PAGE_SIZE = 10
    }
}
