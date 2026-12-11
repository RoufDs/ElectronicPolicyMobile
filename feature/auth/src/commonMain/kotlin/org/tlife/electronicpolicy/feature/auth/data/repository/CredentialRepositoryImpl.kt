package org.tlife.electronicpolicy.feature.auth.data.repository

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.security.biometric.BiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.biometric.BiometricPromptText
import org.tlife.electronicpolicy.core.security.pin.PinStore
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent
import org.tlife.electronicpolicy.feature.auth.domain.repository.CredentialRepository
import kotlin.coroutines.cancellation.CancellationException

internal class CredentialRepositoryImpl(
    private val pinStore: PinStore,
    private val biometric: BiometricAuthenticator,
    private val biometricPreference: BiometricPreference,
    private val session: SessionManager,
) : CredentialRepository {
    override suspend fun savePin(pin: String): AppResult<Unit> =
        localCall {
            pinStore.save(pin) // hashed (PBKDF2 + salt) inside SecureStorage
            session.markPinSet()
        }

    override suspend fun biometricAvailability(): BiometricAvailability =
        runCatching { biometric.availability() }.getOrDefault(BiometricAvailability.Unavailable)

    override suspend fun enableBiometric(prompt: BiometricPromptContent): AppResult<Unit> {
        // Face / fingerprint unlock always needs a PIN to fall back to: never turn it on without one.
        if (!hasPin()) return AppResult.Failure(AppError.Local("biometric without PIN"))
        val result = biometric.authenticate(BiometricPromptText(prompt.title, prompt.subtitle, prompt.cancel))
        if (result is AppResult.Failure) return result
        return localCall { biometricPreference.setEnabled(true) }
    }

    override fun completeOnboarding() = session.activate()

    override suspend fun verifyPin(pin: String): AppResult<Boolean> =
        try {
            AppResult.Success(pinStore.verify(pin))
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            AppResult.Failure(AppError.Local(e::class.simpleName ?: "credential storage"))
        }

    override suspend fun isBiometricUnlockUsable(): Boolean =
        runCatching {
            biometricPreference.isEnabled() && biometric.availability() == BiometricAvailability.Available
        }.getOrDefault(false)

    override suspend fun authenticateBiometric(prompt: BiometricPromptContent): AppResult<Unit> =
        biometric.authenticate(BiometricPromptText(prompt.title, prompt.subtitle, prompt.cancel))

    override fun unlock() = session.activate()

    override suspend fun endSession() = session.endSession()

    @Suppress("TooGenericExceptionCaught", "SwallowedException") // unreadable storage = no usable PIN
    private suspend fun hasPin(): Boolean =
        try {
            pinStore.isSet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }

    @Suppress("TooGenericExceptionCaught") // secure storage failure -> AppError.Local
    private suspend fun localCall(block: suspend () -> Unit): AppResult<Unit> =
        try {
            block()
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Failure(AppError.Local(e::class.simpleName ?: "credential storage"))
        }
}
