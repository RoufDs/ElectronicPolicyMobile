package org.tlife.electronicpolicy.feature.settings.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.BiometricPromptText
import org.tlife.electronicpolicy.feature.settings.domain.model.CancelOtp
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import org.tlife.electronicpolicy.feature.settings.domain.model.UserSettings

/** Settings that live on the backend. */
internal interface SettingsRepository {
    suspend fun settings(): AppResult<UserSettings>

    suspend fun saveNotifications(prefs: NotificationPrefs): AppResult<Unit>

    suspend fun saveMarketingConsent(accepted: Boolean): AppResult<Unit>

    suspend fun requestCancelOtp(): AppResult<CancelOtp>

    /** Confirms cancelling the account with the OTP. The caller ends the session on success. */
    suspend fun confirmCancel(code: String): AppResult<Unit>
}

/** What stays on the device: PIN and the face / fingerprint choice. */
internal interface SecurityRepository {
    suspend fun biometricAvailability(): BiometricAvailability

    suspend fun isBiometricEnabled(): Boolean

    /** Proves the biometric works with one prompt, then stores the choice. A failed prompt stores nothing. */
    suspend fun enableBiometric(prompt: BiometricPromptText): AppResult<Unit>

    suspend fun disableBiometric()

    /** @return false when the device has no settings screen to open. */
    fun openBiometricSettings(): Boolean

    suspend fun verifyPin(pin: String): Boolean

    suspend fun savePin(pin: String)
}
