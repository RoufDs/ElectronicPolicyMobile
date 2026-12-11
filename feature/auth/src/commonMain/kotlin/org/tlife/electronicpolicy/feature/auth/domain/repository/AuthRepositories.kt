package org.tlife.electronicpolicy.feature.auth.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession

interface AuthRepository {
    /** API #1: checks the customer and sends an OTP to the registered mobile. */
    suspend fun requestOtp(identity: CustomerIdentity): AppResult<OtpSession>

    suspend fun resendOtp(): AppResult<OtpSession>

    /** Verifies the OTP; on success the tokens are stored and the session becomes registered. */
    suspend fun verifyOtp(code: String): AppResult<Unit>

    /** The current OTP challenge, or null when there is none (e.g. after process death). */
    fun currentOtpSession(): OtpSession?
}

interface CredentialRepository {
    suspend fun savePin(pin: String): AppResult<Unit>

    /** Whether the device can do biometrics now, can after the user enrols one, or never. */
    suspend fun biometricAvailability(): BiometricAvailability

    /** Shows the system prompt and turns biometric unlock on. Refused without a saved PIN (the fallback). */
    suspend fun enableBiometric(prompt: BiometricPromptContent): AppResult<Unit>

    /** PIN saved: onboarding is done and the session is active. */
    fun completeOnboarding()

    /** Login: whether [pin] is the saved PIN. */
    suspend fun verifyPin(pin: String): AppResult<Boolean>

    /** Login: whether the customer turned face / fingerprint unlock on and the device can still do it. */
    suspend fun isBiometricUnlockUsable(): Boolean

    /** Login: system prompt for face / fingerprint. */
    suspend fun authenticateBiometric(prompt: BiometricPromptContent): AppResult<Unit>

    /** Login succeeded: the session becomes active. */
    fun unlock()

    /** Forgot PIN / too many wrong PINs: wipes everything and starts registration over. */
    suspend fun endSession()
}
