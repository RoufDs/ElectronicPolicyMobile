package org.tlife.electronicpolicy.feature.settings.data.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.security.biometric.BiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.biometric.BiometricPromptText
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.pin.PinStore
import org.tlife.electronicpolicy.feature.settings.domain.repository.SecurityRepository

internal class SecurityRepositoryImpl(
    private val authenticator: BiometricAuthenticator,
    private val preference: BiometricPreference,
    private val launcher: DeviceSettingsLauncher,
    private val pinStore: PinStore,
) : SecurityRepository {
    override suspend fun biometricAvailability(): BiometricAvailability = authenticator.availability()

    override suspend fun isBiometricEnabled(): Boolean = preference.isEnabled()

    override suspend fun enableBiometric(prompt: BiometricPromptText): AppResult<Unit> =
        when (val result = authenticator.authenticate(prompt)) {
            is AppResult.Success -> {
                preference.setEnabled(true)
                result
            }

            is AppResult.Failure -> {
                result
            }
        }

    override suspend fun disableBiometric() = preference.setEnabled(false)

    override fun openBiometricSettings(): Boolean = launcher.openBiometricSettings()

    override suspend fun verifyPin(pin: String): Boolean = pinStore.verify(pin)

    override suspend fun savePin(pin: String) = pinStore.save(pin)
}
