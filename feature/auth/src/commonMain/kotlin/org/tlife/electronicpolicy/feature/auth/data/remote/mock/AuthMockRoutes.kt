package org.tlife.electronicpolicy.feature.auth.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.tlife.electronicpolicy.core.common.mask.Masking
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.common.message.AppPush
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.network.mock.jsonBody
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.feature.auth.data.remote.AuthApi
import kotlin.random.Random

/**
 * Fake onboarding backend used when AppConfig.useMockBackend (debug builds). Scenarios:
 * - mobile 0800000000 -> ATTEMP_EXCEED, mobile 0899999999 or passport P0000000 -> CUSTOMER_NOT_FOUND,
 *   else OTP sent (document type, number and date of birth are proposals pending API Core)
 * - OTP 000000 -> OTP_INVALID, OTP 999999 -> OTP_EXPIRED, else tokens
 */
internal class AuthMockRoutes(
    private val messages: AppMessages = AppMessages(),
) : MockRoute {
    private var lastMaskedPhone = Masking.phone(DEFAULT_MOBILE)
    private var resendCount = 0

    override suspend fun handle(request: HttpRequestData): MockReply? {
        if (request.method != HttpMethod.Post) return null
        val path = request.url.encodedPath
        val body = request.jsonBody()?.let { runCatching { it.jsonObject }.getOrNull() }
        return when {
            path.endsWith("/${AuthApi.VERIFY_CUSTOMER}") -> {
                verifyCustomer(body)
            }

            path.endsWith("/${AuthApi.RESEND_OTP}") -> {
                resendCount++
                val reference = REFERENCES[resendCount % REFERENCES.size]
                sendSms(reference)
                MockResponses.success(challenge(reference))
            }

            path.endsWith("/${AuthApi.VERIFY_OTP}") -> {
                verifyOtp(body)
            }

            else -> {
                null
            }
        }
    }

    private fun verifyCustomer(body: JsonObject?): MockReply {
        val mobile = body.string("mobileNo")
        if (body.string("docType") == "PASSPORT" && body.string("docNo") == PASSPORT_NOT_CUSTOMER) {
            return MockResponses.failure(HttpStatusCode.NotFound, code = ApiErrorCode.CUSTOMER_NOT_FOUND)
        }
        return when (mobile) {
            MOBILE_ATTEMPT_EXCEEDED -> {
                MockResponses.failure(
                    HttpStatusCode.TooManyRequests,
                    code = ApiErrorCode.ATTEMPT_EXCEED,
                    message = "Request exceed the limitation",
                )
            }

            MOBILE_NOT_CUSTOMER -> {
                MockResponses.failure(HttpStatusCode.NotFound, code = ApiErrorCode.CUSTOMER_NOT_FOUND)
            }

            else -> {
                lastMaskedPhone = Masking.phone(mobile ?: DEFAULT_MOBILE)
                resendCount = 0
                sendSms(REFERENCES.first())
                MockResponses.success(challenge(REFERENCES.first()))
            }
        }
    }

    private fun verifyOtp(body: JsonObject?): MockReply =
        when (body.string("otp")) {
            OTP_INVALID -> {
                MockResponses.failure(HttpStatusCode.BadRequest, code = ApiErrorCode.OTP_INVALID)
            }

            OTP_EXPIRED -> {
                MockResponses.failure(HttpStatusCode.BadRequest, code = ApiErrorCode.OTP_EXPIRED)
            }

            else -> {
                MockResponses.success(
                    buildJsonObject {
                        put("accessToken", "mock-access-token")
                        put("refreshToken", "mock-refresh-token")
                        put("customerId", MOCK_CUSTOMER_ID)
                    },
                )
            }
        }

    /** Simulates the SMS the real backend would send: any code is accepted by this mock except the two scenarios. */
    private fun sendSms(reference: String) {
        val code = Random.nextInt(SMS_CODE_MIN, SMS_CODE_MAX)
        messages.push(
            AppPush(
                title = SMS_TITLE,
                body = "รหัส OTP ของท่านคือ $code (Ref. $reference) ใช้ได้ภายใน 5 นาที",
            ),
        )
    }

    private fun challenge(reference: String) =
        buildJsonObject {
            put("otpRef", reference)
            put("maskedMobileNo", lastMaskedPhone)
            put("expiresInSec", OTP_VALIDITY_SECONDS)
            put("resendAfterSec", RESEND_AFTER_SECONDS)
        }

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private companion object {
        const val MOCK_CUSTOMER_ID = "C-0000123"
        const val DEFAULT_MOBILE = "0891235678"
        const val MOBILE_ATTEMPT_EXCEEDED = "0800000000"
        const val MOBILE_NOT_CUSTOMER = "0899999999"
        const val PASSPORT_NOT_CUSTOMER = "P0000000"
        const val OTP_INVALID = "000000"
        const val OTP_EXPIRED = "999999"
        const val SMS_TITLE = "SMS จาก T-LIFE"
        const val SMS_CODE_MIN = 100_000
        const val SMS_CODE_MAX = 1_000_000
        const val OTP_VALIDITY_SECONDS = 300
        const val RESEND_AFTER_SECONDS = 45
        val REFERENCES = listOf("K7Q2", "M3X9", "P8D4")
    }
}
