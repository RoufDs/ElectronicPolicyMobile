package org.tlife.electronicpolicy.feature.auth.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.idempotencyKey
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.OtpChallengeDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.ResendOtpRequestDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.TokenPairDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.VerifyCustomerRequestDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.VerifyOtpRequestDto

/**
 * Onboarding endpoints. POSTs are never retried automatically; each carries the Idempotency-Key of
 * its logical submission (see [org.tlife.electronicpolicy.core.network.IdempotencyKeys]).
 */
internal class AuthApi(private val client: HttpClient) {
    /** API Core #1: verify the customer (citizen id + mobile) and send an OTP. */
    suspend fun verifyCustomer(
        body: VerifyCustomerRequestDto,
        idempotencyKey: String,
    ): AppResult<OtpChallengeDto> =
        safeApiCall {
            client.post(VERIFY_CUSTOMER) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    suspend fun resendOtp(
        body: ResendOtpRequestDto,
        idempotencyKey: String,
    ): AppResult<OtpChallengeDto> =
        safeApiCall {
            client.post(RESEND_OTP) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    suspend fun verifyOtp(
        body: VerifyOtpRequestDto,
        idempotencyKey: String,
    ): AppResult<TokenPairDto> =
        safeApiCall {
            client.post(VERIFY_OTP) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    companion object {
        // Proposed routes — ยืนยันกับ API Core
        const val VERIFY_CUSTOMER = "customers/verify"
        const val RESEND_OTP = "auth/otp/resend"
        const val VERIFY_OTP = "auth/otp/verify"
    }
}
