package org.tlife.electronicpolicy.feature.auth

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.testing.FakeBiometricAuthenticator
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.auth.data.mapper.OtpChallengeMapper
import org.tlife.electronicpolicy.feature.auth.data.remote.AuthApi
import org.tlife.electronicpolicy.feature.auth.data.remote.mock.AuthMockRoutes
import org.tlife.electronicpolicy.feature.auth.data.repository.AuthRepositoryImpl
import org.tlife.electronicpolicy.feature.auth.data.repository.CredentialRepositoryImpl
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.DocumentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Repository + AuthApi + safeApiCall against the same mock routes the debug app uses. */
class AuthRepositoryTest {
    private val now = Instant.fromEpochSeconds(1_800_000_000)
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val tokens = FakeTokenStore()
    private val pinStore = FakePinStore()
    private val biometricPreference = BiometricPreference(FakeSecureStorage())
    private val session = SessionManager(tokens, pinStore, biometricPreference, UserDataCleaner {}, clock, 5.minutes)
    private val requests = mutableListOf<HttpRequestData>()

    /** Fails the next N requests with a bare 503 (a transient Server error), then lets the mock routes answer. */
    private var failNext = 0
    private val flakyGateway =
        MockRoute {
            if (failNext > 0) {
                failNext--
                MockReply(HttpStatusCode.ServiceUnavailable, "")
            } else {
                null
            }
        }
    private val repository =
        AuthRepositoryImpl(
            api = AuthApi(mockHttpClient(flakyGateway, AuthMockRoutes()) { requests += it }),
            tokens = tokens,
            session = session,
            mapper = OtpChallengeMapper(clock),
        )

    private val validIdentity =
        CustomerIdentity(DocumentType.CitizenId, "1101700203450", BirthDate(1990, 5, 17), "0891235678")

    @Test
    fun requestOtpReturnsMaskedChallenge() =
        runTest {
            val otp = assertIs<AppResult.Success<*>>(repository.requestOtp(validIdentity)).data
            val current = assertNotNull(repository.currentOtpSession())
            assertEquals(otp, current)
            assertEquals("K7Q2", current.reference)
            assertEquals("08x-xxx-5678", current.maskedPhone)
            assertEquals(5.minutes, current.validFor)
            assertEquals(now + 45.seconds, current.resendAvailableAt)
            assertTrue(requests.single().headers.contains("Idempotency-Key"))
        }

    @Test
    fun attemptExceededIsMapped() =
        runTest {
            val failure = assertIs<AppResult.Failure>(repository.requestOtp(validIdentity.copy(mobile = "0800000000")))
            assertIs<AppError.AttemptExceeded>(failure.error)
            assertNull(repository.currentOtpSession())
        }

    @Test
    fun unknownCustomerIsApiError() =
        runTest {
            val failure = assertIs<AppResult.Failure>(repository.requestOtp(validIdentity.copy(mobile = "0899999999")))
            assertEquals(ApiErrorCode.CUSTOMER_NOT_FOUND, assertIs<AppError.Api>(failure.error).code)
        }

    @Test
    fun correctOtpStoresTokensAndRegisters() =
        runTest {
            repository.requestOtp(validIdentity)
            assertEquals(AppResult.Success(Unit), repository.verifyOtp("482913"))
            assertEquals(
                AuthTokens("mock-access-token", "mock-refresh-token", "C-0000123"),
                tokens.tokens,
            )
            assertEquals(SessionState.PinSetupPending, session.state.value)
            assertNull(repository.currentOtpSession())
        }

    @Test
    fun wrongOtpKeepsSessionAndStoresNothing() =
        runTest {
            repository.requestOtp(validIdentity)
            val failure = assertIs<AppResult.Failure>(repository.verifyOtp("000000"))
            assertEquals(ApiErrorCode.OTP_INVALID, assertIs<AppError.Api>(failure.error).code)
            assertNull(tokens.tokens)
            assertNotNull(repository.currentOtpSession())
        }

    @Test
    fun resendGivesNewReference() =
        runTest {
            repository.requestOtp(validIdentity)
            val resent = assertIs<AppResult.Success<*>>(repository.resendOtp())
            assertEquals("M3X9", repository.currentOtpSession()?.reference)
            assertNotNull(resent.data)
        }

    @Test
    fun verifyWithoutChallengeIsLocalError() =
        runTest {
            val failure = assertIs<AppResult.Failure>(repository.verifyOtp("482913"))
            assertIs<AppError.Local>(failure.error)
        }

    private fun HttpRequestData.idempotencyKey(): String? = headers["Idempotency-Key"]

    @Test
    fun retryAfterTransientFailureReusesTheIdempotencyKey() =
        runTest {
            failNext = 1
            val first = assertIs<AppResult.Failure>(repository.requestOtp(validIdentity))
            assertIs<AppError.Server>(first.error)
            assertIs<AppResult.Success<*>>(repository.requestOtp(validIdentity))
            assertEquals(2, requests.size)
            assertNotNull(requests[0].idempotencyKey())
            assertEquals(requests[0].idempotencyKey(), requests[1].idempotencyKey())
        }

    @Test
    fun answeredOrChangedSubmissionGetsANewIdempotencyKey() =
        runTest {
            // The backend answered (business error): the next tap is a new submission.
            repository.requestOtp(validIdentity.copy(mobile = "0899999999"))
            repository.requestOtp(validIdentity.copy(mobile = "0899999999"))
            // Transient failure, but the user changed the input before retrying.
            failNext = 1
            repository.requestOtp(validIdentity)
            repository.requestOtp(validIdentity.copy(mobile = "0891235679"))
            val keys = requests.map { it.idempotencyKey() }
            assertEquals(4, keys.toSet().size, "every request must carry its own key: $keys")
        }

    private fun credentials(authenticator: FakeBiometricAuthenticator) =
        CredentialRepositoryImpl(
            pinStore = pinStore,
            biometric = authenticator,
            biometricPreference = biometricPreference,
            session = session,
        )

    @Test
    fun biometricsAreNeverTurnedOnWithoutAPin() =
        runTest {
            val authenticator = FakeBiometricAuthenticator()
            val failure = assertIs<AppResult.Failure>(credentials(authenticator).enableBiometric(prompt))
            assertIs<AppError.Local>(failure.error)
            assertEquals(0, authenticator.prompts, "no system prompt without a PIN to fall back to")
            assertFalse(biometricPreference.isEnabled())
        }

    @Test
    fun savedPinThenScanTurnsBiometricsOnAndActivates() =
        runTest {
            val authenticator = FakeBiometricAuthenticator()
            val credentials = credentials(authenticator)
            assertEquals(AppResult.Success(Unit), credentials.savePin("135790"))
            credentials.completeOnboarding()
            assertEquals(SessionState.Active, session.state.value)
            assertEquals(AppResult.Success(Unit), credentials.enableBiometric(prompt))
            assertEquals(1, authenticator.prompts)
            assertTrue(biometricPreference.isEnabled())
        }

    @Test
    fun cancelledPromptLeavesBiometricsOff() =
        runTest {
            val authenticator = FakeBiometricAuthenticator(result = FakeBiometricAuthenticator.Cancelled)
            pinStore.pin = "135790"
            val failure = assertIs<AppResult.Failure>(credentials(authenticator).enableBiometric(prompt))
            assertEquals(BiometricFailure.Cancelled, assertIs<AppError.Biometric>(failure.error).reason)
            assertEquals(1, authenticator.prompts)
            assertFalse(biometricPreference.isEnabled())
        }

    private val prompt = BiometricPromptContent("title", "subtitle", "cancel")
}
