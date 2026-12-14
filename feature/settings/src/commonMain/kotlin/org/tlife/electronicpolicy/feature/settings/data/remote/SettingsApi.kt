package org.tlife.electronicpolicy.feature.settings.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.idempotencyKey
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.core.network.safeApiCallNoData
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.CancelConfirmRequestDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.CancelOtpDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.MarketingConsentRequestDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.NotificationsDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.SettingsDto

/**
 * Settings API (proposed routes, mock only until API Core confirms):
 * - GET `settings`: {title, firstName, lastName, maskedPhone, maskedEmail, notifications {claim, change, pay, news},
 *   marketingConsent, termsVersion ("1.2"), termsAcceptedAt (ISO date-time)}; personal values arrive already masked.
 * - PUT `settings/notifications` {claim, change, pay, news}: no data in the answer.
 * - PUT `settings/marketing-consent` {accepted}: no data in the answer.
 * - POST `settings/cancel-account/otp` + `Idempotency-Key`: sends an OTP, answers {refCode, expiresInSeconds,
 *   resendInSeconds}. Errors: ATTEMP_EXCEED when asked too often.
 * - POST `settings/cancel-account/confirm` {code} + `Idempotency-Key`: cancels the account, no data in the answer.
 *   Errors: OTP_INVALID, OTP_EXPIRED.
 * POSTs are never retried automatically.
 */
internal class SettingsApi(private val client: HttpClient) {
    suspend fun settings(): AppResult<SettingsDto> = safeApiCall { client.get(SETTINGS) }

    suspend fun saveNotifications(body: NotificationsDto): AppResult<Unit> =
        safeApiCallNoData {
            client.put(NOTIFICATIONS) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }

    suspend fun saveMarketingConsent(body: MarketingConsentRequestDto): AppResult<Unit> =
        safeApiCallNoData {
            client.put(MARKETING_CONSENT) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }

    suspend fun requestCancelOtp(idempotencyKey: String): AppResult<CancelOtpDto> =
        safeApiCall {
            client.post(CANCEL_OTP) {
                idempotencyKey(idempotencyKey)
            }
        }

    suspend fun confirmCancel(body: CancelConfirmRequestDto, idempotencyKey: String): AppResult<Unit> =
        safeApiCallNoData {
            client.post(CANCEL_CONFIRM) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    companion object {
        const val SETTINGS = "settings"
        const val NOTIFICATIONS = "settings/notifications"
        const val MARKETING_CONSENT = "settings/marketing-consent"
        const val CANCEL_OTP = "settings/cancel-account/otp"
        const val CANCEL_CONFIRM = "settings/cancel-account/confirm"
    }
}
