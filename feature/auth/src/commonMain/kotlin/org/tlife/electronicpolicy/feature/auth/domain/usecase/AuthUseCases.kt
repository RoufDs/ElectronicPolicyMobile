package org.tlife.electronicpolicy.feature.auth.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDateValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.DocumentType
import org.tlife.electronicpolicy.feature.auth.domain.model.MobileNumberValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpPolicy
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession
import org.tlife.electronicpolicy.feature.auth.domain.model.PassportValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import org.tlife.electronicpolicy.feature.auth.domain.repository.AuthRepository
import org.tlife.electronicpolicy.feature.auth.domain.repository.CredentialRepository
import kotlin.time.Clock

internal object AuthFields {
    const val DOCUMENT_NO = "documentNo"
    const val BIRTH_DATE = "birthDate"
    const val MOBILE = "mobile"
    const val OTP = "otp"
    const val PIN = "pin"
    const val INVALID = "invalid"
}

/** Validates the identity, then asks API #1 to verify the customer and send an OTP. */
internal class VerifyCustomerUseCase(
    private val repository: AuthRepository,
    private val clock: Clock,
    dispatcher: CoroutineDispatcher,
) : UseCase<CustomerIdentity, OtpSession>(dispatcher) {
    override suspend fun execute(params: CustomerIdentity): AppResult<OtpSession> {
        val invalid =
            buildMap {
                when (params.documentType) {
                    DocumentType.CitizenId -> {
                        CitizenIdValidator.validate(params.documentNo)?.let { put(AuthFields.DOCUMENT_NO, it.name) }
                    }

                    DocumentType.Passport -> {
                        if (!PassportValidator.isValid(
                                params.documentNo,
                            )
                        ) {
                            put(AuthFields.DOCUMENT_NO, AuthFields.INVALID)
                        }
                    }
                }
                BirthDateValidator
                    .validate(params.birthDate, BirthDate.today(clock.now()))
                    ?.let { put(AuthFields.BIRTH_DATE, it.name) }
                if (!MobileNumberValidator.isValid(params.mobile)) put(AuthFields.MOBILE, AuthFields.INVALID)
            }
        if (invalid.isNotEmpty()) return AppResult.Failure(AppError.Validation(invalid))
        return repository.requestOtp(params)
    }
}

internal class ResendOtpUseCase(
    private val repository: AuthRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, OtpSession>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<OtpSession> = repository.resendOtp()
}

internal class VerifyOtpUseCase(
    private val repository: AuthRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Unit>(dispatcher) {
    override suspend fun execute(params: String): AppResult<Unit> {
        if (params.length != OtpPolicy.LENGTH || !params.all(Char::isDigit)) {
            return AppResult.Failure(AppError.Validation(mapOf(AuthFields.OTP to AuthFields.INVALID)))
        }
        return repository.verifyOtp(params)
    }
}

/** Success(null) means there is no OTP challenge to continue (empty state). */
internal class GetOtpSessionUseCase(
    private val repository: AuthRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, OtpSession?>(dispatcher) {
    override suspend fun execute(
        params: Unit,
    ): AppResult<OtpSession?> = AppResult.Success(repository.currentOtpSession())
}

internal class SetPinUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Unit>(dispatcher) {
    override suspend fun execute(params: String): AppResult<Unit> {
        if (!PinPolicy.isAcceptable(params)) {
            return AppResult.Failure(AppError.Validation(mapOf(AuthFields.PIN to AuthFields.INVALID)))
        }
        return repository.savePin(params)
    }
}

/** Tri-state so the UI can offer enrolment (NotEnrolled) instead of hiding the option. */
internal class GetBiometricSupportUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, BiometricAvailability>(dispatcher) {
    override suspend fun execute(
        params: Unit,
    ): AppResult<BiometricAvailability> = AppResult.Success(repository.biometricAvailability())
}

/** Opens the device's biometric enrolment screen. Fails when the device has no screen to open. */
internal class OpenBiometricSettingsUseCase(
    private val launcher: DeviceSettingsLauncher,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> =
        if (launcher.openBiometricSettings()) {
            AppResult.Success(Unit)
        } else {
            AppResult.Failure(AppError.Biometric(BiometricFailure.NotAvailable))
        }
}

internal class EnableBiometricUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<BiometricPromptContent, Unit>(dispatcher) {
    override suspend fun execute(params: BiometricPromptContent): AppResult<Unit> = repository.enableBiometric(params)
}

/** Login: true when the PIN matches. A wrong PIN is a normal answer, not an error. */
internal class VerifyPinUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Boolean>(dispatcher) {
    override suspend fun execute(params: String): AppResult<Boolean> = repository.verifyPin(params)
}

internal class GetBiometricUnlockUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Boolean>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Boolean> =
        AppResult.Success(repository.isBiometricUnlockUsable())
}

internal class UnlockWithBiometricUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<BiometricPromptContent, Unit>(dispatcher) {
    override suspend fun execute(params: BiometricPromptContent): AppResult<Unit> =
        repository.authenticateBiometric(params).also { if (it is AppResult.Success) repository.unlock() }
}

internal class UnlockUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> {
        repository.unlock()
        return AppResult.Success(Unit)
    }
}

/** Forgot PIN, or too many wrong PINs: the customer registers again from the start. */
internal class ResetRegistrationUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> {
        repository.endSession()
        return AppResult.Success(Unit)
    }
}

internal class CompleteOnboardingUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> {
        repository.completeOnboarding()
        return AppResult.Success(Unit)
    }
}
