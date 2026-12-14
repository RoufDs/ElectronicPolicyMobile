package org.tlife.electronicpolicy.feature.settings.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.core.security.biometric.BiometricPromptText
import org.tlife.electronicpolicy.feature.settings.domain.model.BiometricState
import org.tlife.electronicpolicy.feature.settings.domain.model.CancelOtp
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import org.tlife.electronicpolicy.feature.settings.domain.model.UserSettings
import org.tlife.electronicpolicy.feature.settings.domain.repository.SecurityRepository
import org.tlife.electronicpolicy.feature.settings.domain.repository.SettingsRepository

internal class GetSettingsUseCase(
    private val repository: SettingsRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, UserSettings>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.settings()
}

internal class SaveNotificationsUseCase(
    private val repository: SettingsRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<NotificationPrefs, Unit>(dispatcher) {
    override suspend fun execute(params: NotificationPrefs) = repository.saveNotifications(params)
}

internal class SaveMarketingConsentUseCase(
    private val repository: SettingsRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Boolean, Unit>(dispatcher) {
    override suspend fun execute(params: Boolean) = repository.saveMarketingConsent(params)
}

internal class RequestCancelOtpUseCase(
    private val repository: SettingsRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, CancelOtp>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.requestCancelOtp()
}

internal class ConfirmCancelUseCase(
    private val repository: SettingsRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Unit>(dispatcher) {
    override suspend fun execute(params: String) = repository.confirmCancel(params)
}

internal class GetBiometricStateUseCase(
    private val repository: SecurityRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, BiometricState>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<BiometricState> =
        AppResult.Success(BiometricState(repository.biometricAvailability(), repository.isBiometricEnabled()))
}

internal class EnableBiometricUseCase(
    private val repository: SecurityRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<BiometricPromptText, Unit>(dispatcher) {
    override suspend fun execute(params: BiometricPromptText) = repository.enableBiometric(params)
}

internal class DisableBiometricUseCase(
    private val repository: SecurityRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> {
        repository.disableBiometric()
        return AppResult.Success(Unit)
    }
}

/** Opens the device's biometric enrolment screen. Fails when the device has none to open. */
internal class OpenBiometricSettingsUseCase(
    private val repository: SecurityRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> =
        if (repository.openBiometricSettings()) {
            AppResult.Success(Unit)
        } else {
            AppResult.Failure(AppError.Biometric(BiometricFailure.NotAvailable))
        }
}

/** True when the PIN matches. A wrong PIN is a normal answer, not an error. */
internal class VerifyPinUseCase(
    private val repository: SecurityRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Boolean>(dispatcher) {
    override suspend fun execute(params: String): AppResult<Boolean> = AppResult.Success(repository.verifyPin(params))
}

internal class SavePinUseCase(
    private val repository: SecurityRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Unit>(dispatcher) {
    override suspend fun execute(params: String): AppResult<Unit> {
        repository.savePin(params)
        return AppResult.Success(Unit)
    }
}
