package org.tlife.electronicpolicy.feature.settings.data.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.feature.settings.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.settings.data.mapper.toDto
import org.tlife.electronicpolicy.feature.settings.data.remote.SettingsApi
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.CancelConfirmRequestDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.MarketingConsentRequestDto
import org.tlife.electronicpolicy.feature.settings.domain.model.CancelOtp
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import org.tlife.electronicpolicy.feature.settings.domain.model.UserSettings
import org.tlife.electronicpolicy.feature.settings.domain.repository.SettingsRepository

/**
 * Nothing is cached: the screen is the only reader and the values are quick to fetch. The pending
 * Idempotency-Keys of the two cancel-account POSTs live in memory: a transient failure keeps the key, so the
 * customer's explicit retry re-sends it and API Core can drop a duplicate.
 */
internal class SettingsRepositoryImpl(
    private val api: SettingsApi,
    private val idempotencyKeys: IdempotencyKeys = IdempotencyKeys(),
) : SettingsRepository {
    override suspend fun settings(): AppResult<UserSettings> = api.settings().map { it.toDomain() }

    override suspend fun saveNotifications(prefs: NotificationPrefs): AppResult<Unit> =
        api.saveNotifications(prefs.toDto())

    override suspend fun saveMarketingConsent(accepted: Boolean): AppResult<Unit> =
        api.saveMarketingConsent(MarketingConsentRequestDto(accepted))

    override suspend fun requestCancelOtp(): AppResult<CancelOtp> =
        idempotencyKeys
            .submit(OP_OTP, fingerprint = "") { key -> api.requestCancelOtp(key) }
            .map { it.toDomain() }

    override suspend fun confirmCancel(code: String): AppResult<Unit> =
        idempotencyKeys.submit(OP_CONFIRM, fingerprint = code) { key ->
            api.confirmCancel(CancelConfirmRequestDto(code), key)
        }

    private companion object {
        const val OP_OTP = "settings-cancel-otp"
        const val OP_CONFIRM = "settings-cancel-confirm"
    }
}
