package org.tlife.electronicpolicy.feature.auth.data.repository

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.mapper.Mapper
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.common.result.onSuccess
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.security.token.TokenStore
import org.tlife.electronicpolicy.feature.auth.data.remote.AuthApi
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.OtpChallengeDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.ResendOtpRequestDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.TokenPairDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.VerifyCustomerRequestDto
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.VerifyOtpRequestDto
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.DocumentType
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationDraft
import org.tlife.electronicpolicy.feature.auth.domain.repository.AuthRepository
import kotlin.concurrent.Volatile
import kotlin.coroutines.cancellation.CancellationException

internal class AuthRepositoryImpl(
    private val api: AuthApi,
    private val tokens: TokenStore,
    private val session: SessionManager,
    private val mapper: Mapper<OtpChallengeDto, OtpSession>,
    private val idempotencyKeys: IdempotencyKeys = IdempotencyKeys(),
    private val draft: RegistrationDraft = RegistrationDraft(),
) : AuthRepository {
    /** Memory only: the OTP challenge must not outlive the process (no PII in saved state). */
    @Volatile
    private var otpSession: OtpSession? = null

    override suspend fun requestOtp(identity: CustomerIdentity): AppResult<OtpSession> {
        val body =
            VerifyCustomerRequestDto(
                docType = identity.documentType.wireName(),
                docNo = identity.documentNo,
                birthDate = identity.birthDate.toIso(),
                mobileNo = identity.mobile,
            )
        val fingerprint = "${body.docType}|${body.docNo}|${body.birthDate}|${body.mobileNo}"
        return idempotencyKeys
            .submit(VERIFY_CUSTOMER, fingerprint = fingerprint) { key ->
                api.verifyCustomer(body, key)
            }.map(mapper::map)
            .onSuccess {
                otpSession = it
                draft.birthDate = identity.birthDate
            }
    }

    override suspend fun resendOtp(): AppResult<OtpSession> {
        val current = otpSession ?: return noSession()
        return idempotencyKeys
            .submit(RESEND_OTP, fingerprint = current.reference) { key ->
                api.resendOtp(ResendOtpRequestDto(current.reference), key)
            }.map(mapper::map)
            .onSuccess { otpSession = it }
    }

    override suspend fun verifyOtp(code: String): AppResult<Unit> {
        val current = otpSession ?: return noSession()
        val result =
            idempotencyKeys.submit(VERIFY_OTP, fingerprint = "${current.reference}|$code") { key ->
                api.verifyOtp(VerifyOtpRequestDto(otpRef = current.reference, otp = code), key)
            }
        return when (result) {
            is AppResult.Success -> storeTokens(result.data)
            is AppResult.Failure -> result
        }
    }

    override fun currentOtpSession(): OtpSession? = otpSession

    @Suppress("TooGenericExceptionCaught") // secure storage failure -> AppError.Local
    private suspend fun storeTokens(dto: TokenPairDto): AppResult<Unit> =
        try {
            // Saving the new customer's tokens and clearing the previous customer's PIN go together:
            // leaving the screen in between must not pair new tokens with an old PIN.
            withContext(NonCancellable) {
                tokens.save(
                    AuthTokens(
                        accessToken = dto.accessToken,
                        refreshToken = dto.refreshToken,
                        customerId = dto.customerId,
                    ),
                )
                otpSession = null
                session.onRegistered()
            }
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Failure(AppError.Local(e::class.simpleName ?: "token storage"))
        }

    private fun DocumentType.wireName(): String =
        when (this) {
            DocumentType.CitizenId -> "CITIZEN_ID"
            DocumentType.Passport -> "PASSPORT"
        }

    private fun noSession(): AppResult.Failure = AppResult.Failure(AppError.Local("no OTP session"))

    private companion object {
        // Operation names for IdempotencyKeys (one pending submission each).
        const val VERIFY_CUSTOMER = "verifyCustomer"
        const val RESEND_OTP = "resendOtp"
        const val VERIFY_OTP = "verifyOtp"
    }
}
