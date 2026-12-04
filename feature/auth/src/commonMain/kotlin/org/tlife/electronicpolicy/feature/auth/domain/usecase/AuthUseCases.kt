package org.tlife.electronicpolicy.feature.auth.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.MobileNumberValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpPolicy
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import org.tlife.electronicpolicy.feature.auth.domain.repository.AuthRepository
import org.tlife.electronicpolicy.feature.auth.domain.repository.CredentialRepository

internal object AuthFields {
    const val CITIZEN_ID = "citizenId"
    const val MOBILE = "mobile"
    const val OTP = "otp"
    const val PIN = "pin"
    const val INVALID = "invalid"
}

/** Validates the identity, then asks API #1 to verify the customer and send an OTP. */
internal class VerifyCustomerUseCase(
    private val repository: AuthRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<CustomerIdentity, OtpSession>(dispatcher) {
    override suspend fun execute(params: CustomerIdentity): AppResult<OtpSession> {
        val invalid =
            buildMap {
                CitizenIdValidator.validate(params.citizenId)?.let { put(AuthFields.CITIZEN_ID, it.name) }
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

internal class GetBiometricSupportUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Boolean>(dispatcher) {
    override suspend fun execute(
        params: Unit,
    ): AppResult<Boolean> = AppResult.Success(repository.isBiometricSupported())
}

internal class EnableBiometricUseCase(
    private val repository: CredentialRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<BiometricPromptContent, Unit>(dispatcher) {
    override suspend fun execute(params: BiometricPromptContent): AppResult<Unit> = repository.enableBiometric(params)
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
