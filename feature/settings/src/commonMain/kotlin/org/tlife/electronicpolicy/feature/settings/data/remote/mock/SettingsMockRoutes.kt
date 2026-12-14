package org.tlife.electronicpolicy.feature.settings.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.common.message.AppPush
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.network.mock.jsonBody
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.CancelOtpDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.NotificationsDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.SettingsDto
import kotlin.random.Random

/**
 * Fake settings backend for debug builds with the V6.0 demo's profile (นายสมชาย ใจดี, terms v1.2). Stateful until
 * the app exits: saved notification and marketing choices come back on the next GET.
 * Cancel account: the OTP is "sent" as a simulated SMS push (same mechanism as the onboarding OTP); any 6-digit
 * code is accepted except 000000 (OTP_INVALID) and 999999 (OTP_EXPIRED). A POST without an Idempotency-Key header
 * answers 400 IDEMPOTENCY_KEY_REQUIRED.
 */
internal class SettingsMockRoutes(private val messages: AppMessages = AppMessages()) : MockRoute {
    private var notifications = NotificationsDto(claim = true, change = true, pay = true, news = false)
    private var marketing = false
    private var otpRequests = 0

    override suspend fun handle(request: HttpRequestData): MockReply? {
        val tail =
            ROUTE
                .matchEntire(request.url.encodedPath)
                ?.groupValues
                ?.get(1)
                .orEmpty()
        val body = request.jsonBody()?.let { runCatching { it.jsonObject }.getOrNull() }
        return when {
            request.method == HttpMethod.Get && tail.isEmpty() -> {
                MockResponses.success(json(SettingsDto.serializer(), profile()))
            }

            request.method == HttpMethod.Put && tail == "notifications" -> {
                saveNotifications(body)
            }

            request.method == HttpMethod.Put && tail == "marketing-consent" -> {
                marketing = body.bool("accepted") ?: marketing
                MockResponses.success(JsonNull)
            }

            request.method == HttpMethod.Post && tail == "cancel-account/otp" -> {
                withKey(request) { cancelOtp() }
            }

            request.method == HttpMethod.Post && tail == "cancel-account/confirm" -> {
                withKey(request) { confirmCancel(body) }
            }

            else -> {
                null
            }
        }
    }

    private fun profile() =
        SettingsDto(
            title = "นาย",
            firstName = "สมชาย",
            lastName = "ใจดี",
            maskedPhone = "08X-XXX-5678",
            maskedEmail = "somchai.j@example.com",
            notifications = notifications,
            marketingConsent = marketing,
            termsVersion = "1.2",
            termsAcceptedAt = "2026-12-01T10:15:00",
        )

    private fun saveNotifications(body: JsonObject?): MockReply {
        notifications =
            NotificationsDto(
                claim = body.bool("claim") ?: notifications.claim,
                change = body.bool("change") ?: notifications.change,
                pay = body.bool("pay") ?: notifications.pay,
                news = body.bool("news") ?: notifications.news,
            )
        return MockResponses.success(JsonNull)
    }

    private fun withKey(request: HttpRequestData, reply: () -> MockReply): MockReply =
        if (request.headers["Idempotency-Key"].isNullOrBlank()) {
            MockResponses.failure(HttpStatusCode.BadRequest, code = "IDEMPOTENCY_KEY_REQUIRED")
        } else {
            reply()
        }

    private fun cancelOtp(): MockReply {
        otpRequests++
        val reference = REFERENCES[otpRequests % REFERENCES.size]
        val code = Random.nextInt(SMS_CODE_MIN, SMS_CODE_MAX)
        messages.push(
            AppPush(
                title = SMS_TITLE,
                body = "รหัส OTP ยืนยันการยกเลิกบัญชีของท่านคือ $code (Ref. $reference) ใช้ได้ภายใน 5 นาที",
            ),
        )
        val dto = CancelOtpDto(reference, OTP_VALIDITY_SECONDS, RESEND_AFTER_SECONDS)
        return MockResponses.success(json(CancelOtpDto.serializer(), dto))
    }

    private fun confirmCancel(body: JsonObject?): MockReply =
        when (body.string("code")) {
            OTP_INVALID -> MockResponses.failure(HttpStatusCode.BadRequest, code = ApiErrorCode.OTP_INVALID)
            OTP_EXPIRED -> MockResponses.failure(HttpStatusCode.BadRequest, code = ApiErrorCode.OTP_EXPIRED)
            else -> MockResponses.success(JsonNull)
        }

    private fun <T> json(serializer: KSerializer<T>, value: T): JsonElement =
        Json.encodeToJsonElement(serializer, value)

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject?.bool(key: String): Boolean? = string(key)?.toBooleanStrictOrNull()

    private companion object {
        val ROUTE = Regex(".*/settings(?:/(.*))?")
        val REFERENCES = listOf("R5M8", "T2K9", "W4N6", "H7Q3")
        const val OTP_INVALID = "000000"
        const val OTP_EXPIRED = "999999"
        const val SMS_TITLE = "SMS จาก T-LIFE"
        const val SMS_CODE_MIN = 100_000
        const val SMS_CODE_MAX = 1_000_000
        const val OTP_VALIDITY_SECONDS = 300
        const val RESEND_AFTER_SECONDS = 30
    }
}
