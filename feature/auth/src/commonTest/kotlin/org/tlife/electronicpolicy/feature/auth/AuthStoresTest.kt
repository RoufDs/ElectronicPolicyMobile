package org.tlife.electronicpolicy.feature.auth

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.testing.FakeBiometricAuthenticator
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession
import org.tlife.electronicpolicy.feature.auth.domain.repository.AuthRepository
import org.tlife.electronicpolicy.feature.auth.domain.repository.CredentialRepository
import org.tlife.electronicpolicy.feature.auth.domain.usecase.CompleteOnboardingUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricSupportUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetOtpSessionUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResendOtpUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.SetPinUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyCustomerUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyOtpUseCase
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStore
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpStore
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupStore
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterStore
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterStoreFactory
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class AuthStoresTest {
    private var now = Instant.fromEpochSeconds(1_800_000_000)
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val session =
        SessionManager(
            FakeTokenStore(),
            FakePinStore(),
            BiometricPreference(FakeSecureStorage()),
            UserDataCleaner {
            },
            clock,
            5.minutes,
        )

    private class FakeAuthRepository(private val clock: Clock) : AuthRepository {
        var requestResult: AppResult<OtpSession>? = null
        var verifyResult: AppResult<Unit> = AppResult.Success(Unit)
        var session: OtpSession? = null

        /** When set, resendOtp suspends until it completes (a resend in flight). */
        var resendGate: CompletableDeferred<Unit>? = null
        val requested = mutableListOf<CustomerIdentity>()
        val verifiedCodes = mutableListOf<String>()

        fun challenge(reference: String = "K7Q2") =
            OtpSession(
                reference = reference,
                maskedPhone = "08x-xxx-5678",
                validFor = 5.minutes,
                expiresAt = clock.now() + 5.minutes,
                resendAvailableAt = clock.now() + 45.seconds,
            )

        override suspend fun requestOtp(identity: CustomerIdentity): AppResult<OtpSession> {
            requested += identity
            return requestResult ?: AppResult.Success(challenge()).also { session = it.data }
        }

        override suspend fun resendOtp(): AppResult<OtpSession> =
            AppResult.Success(challenge("M3X9").also { resendGate?.await() }).also {
                session =
                    it.data
            }

        override suspend fun verifyOtp(code: String): AppResult<Unit> {
            verifiedCodes += code
            return verifyResult
        }

        override fun currentOtpSession(): OtpSession? = session
    }

    private class FakeCredentialRepository : CredentialRepository {
        var savedPin: String? = null
        var saveResult: AppResult<Unit> = AppResult.Success(Unit)
        var completed = false
        var biometricSupported = true
        var biometricResult: AppResult<Unit> = AppResult.Success(Unit)
        var prompts = 0
        var promptCancelled = false

        /** When set, enableBiometric suspends here, like a system prompt waiting for the user. */
        var enableGate: CompletableDeferred<Unit>? = null

        override suspend fun savePin(pin: String): AppResult<Unit> {
            if (saveResult is AppResult.Success) savedPin = pin
            return saveResult
        }

        override suspend fun isBiometricSupported(): Boolean = biometricSupported

        override suspend fun enableBiometric(prompt: BiometricPromptContent): AppResult<Unit> {
            prompts++
            try {
                enableGate?.await()
            } catch (e: CancellationException) {
                promptCancelled = true
                throw e
            }
            return biometricResult
        }

        override fun completeOnboarding() {
            completed = true
        }
    }

    private fun TestScope.registerStore(repo: FakeAuthRepository): RegisterStore =
        RegisterStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            verifyCustomer = VerifyCustomerUseCase(repo, StandardTestDispatcher(testScheduler)),
        ).create()

    private fun TestScope.otpStore(repo: FakeAuthRepository): OtpStore {
        val io = StandardTestDispatcher(testScheduler)
        return OtpStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            clock = clock,
            getOtpSession = GetOtpSessionUseCase(repo, io),
            verifyOtp = VerifyOtpUseCase(repo, io),
            resendOtp = ResendOtpUseCase(repo, io),
        ).create()
    }

    private fun TestScope.pinStore(repo: FakeCredentialRepository): PinSetupStore {
        val io = StandardTestDispatcher(testScheduler)
        return PinSetupStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            setPin = SetPinUseCase(repo, io),
            completeOnboarding = CompleteOnboardingUseCase(repo, io),
            getBiometricSupport = GetBiometricSupportUseCase(repo, io),
        ).create()
    }

    private fun TestScope.biometricStore(repo: FakeCredentialRepository): BiometricSetupStore =
        BiometricSetupStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            enableBiometric = EnableBiometricUseCase(repo, StandardTestDispatcher(testScheduler)),
            promptProvider = { BiometricPromptContent("title", "subtitle", "cancel") },
        ).create()

    private fun PinSetupStore.type(pin: String) = pin.forEach { accept(PinSetupStore.Intent.EnterDigit(it - '0')) }

    // ---------- Register ----------

    @Test
    fun registerValidFormRequestsOtp() =
        runStoreTest {
            val repo = FakeAuthRepository(clock)
            val store = registerStore(repo)
            store.labels.test {
                store.accept(RegisterStore.Intent.ChangeCitizenId("1-1017-00203-45-0"))
                store.accept(RegisterStore.Intent.ChangeMobile("089-123-5678"))
                store.accept(RegisterStore.Intent.Submit)
                advanceUntilIdle()
                assertEquals(RegisterStore.Label.OtpRequested, awaitItem())
            }
            assertEquals(CustomerIdentity("1101700203450", "0891235678"), repo.requested.single())
        }

    @Test
    fun registerBadChecksumNeverCallsApi() =
        runStoreTest {
            val repo = FakeAuthRepository(clock)
            val store = registerStore(repo)
            store.accept(RegisterStore.Intent.ChangeCitizenId("1101700203451"))
            store.accept(RegisterStore.Intent.ChangeMobile("0891235678"))
            store.accept(RegisterStore.Intent.Submit)
            advanceUntilIdle()
            assertNotNull(store.state.citizenIdError)
            assertTrue(repo.requested.isEmpty())
        }

    @Test
    fun registerAttemptExceededLocksTheButton() =
        runStoreTest {
            val repo =
                FakeAuthRepository(clock).apply {
                    requestResult = AppResult.Failure(AppError.AttemptExceeded("limit", "c3623b7c"))
                }
            val store = registerStore(repo)
            store.accept(RegisterStore.Intent.ChangeCitizenId("1101700203450"))
            store.accept(RegisterStore.Intent.ChangeMobile("0800000000"))
            store.accept(RegisterStore.Intent.Submit)
            advanceUntilIdle()
            assertTrue(store.state.isLocked)
            assertFalse(store.state.canSubmit)
            assertEquals("c3623b7c", store.state.error?.reference)
        }

    @Test
    fun registerUnauthorizedBeforeRegistrationIsAScreenError() =
        runStoreTest {
            // No session yet (not registered): a 401 from an onboarding endpoint must not leave the
            // button spinning while waiting for a session end that never navigates anywhere.
            val repo = FakeAuthRepository(clock).apply { requestResult = AppResult.Failure(AppError.Unauthorized) }
            val store = registerStore(repo)
            store.accept(RegisterStore.Intent.ChangeCitizenId("1101700203450"))
            store.accept(RegisterStore.Intent.ChangeMobile("0891235678"))
            store.accept(RegisterStore.Intent.Submit)
            advanceUntilIdle()
            assertFalse(store.state.isSubmitting)
            assertNotNull(store.state.error)
        }

    // ---------- OTP ----------

    @Test
    fun otpCountdownCatchesUpAfterTheAppWasSuspended() =
        runStoreTest {
            val repo = FakeAuthRepository(clock).apply { session = challenge() }
            val store = otpStore(repo)
            runCurrent()
            assertEquals(45, store.state.resendSecondsLeft)
            // 30 s pass on the wall clock while delay() is frozen (iOS background / deep sleep).
            now += 30.seconds
            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals(15, store.state.resendSecondsLeft)
            assertEquals("00:15", store.state.resendCountdown)
        }

    @Test
    fun otpInputIsIgnoredWhileAResendIsInFlight() =
        runStoreTest {
            val gate = CompletableDeferred<Unit>()
            val repo =
                FakeAuthRepository(clock).apply {
                    session = challenge()
                    resendGate = gate
                }
            val store = otpStore(repo)
            runCurrent()
            advanceTimeBy(46.seconds)
            runCurrent()
            store.accept(OtpStore.Intent.Resend)
            runCurrent()
            assertTrue(store.state.isResending)

            store.accept(OtpStore.Intent.ChangeCode("482913"))
            runCurrent()
            assertTrue(repo.verifiedCodes.isEmpty(), "the old challenge must not be verified")
            assertEquals("", store.state.code)

            gate.complete(Unit)
            runCurrent()
            assertEquals("M3X9", store.state.reference)
        }

    @Test
    fun otpCountdownEnablesResendAfter45Seconds() =
        runStoreTest {
            val repo = FakeAuthRepository(clock).apply { session = challenge() }
            val store = otpStore(repo)
            runCurrent()
            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals("K7Q2", store.state.reference)
            assertFalse(store.state.canResend)

            advanceTimeBy(45.seconds)
            runCurrent()
            assertEquals(0, store.state.resendSecondsLeft)
            assertTrue(store.state.canResend)
        }

    @Test
    fun otpSixthDigitAutoSubmits() =
        runStoreTest {
            val repo = FakeAuthRepository(clock).apply { session = challenge() }
            val store = otpStore(repo)
            store.labels.test {
                runCurrent()
                store.accept(OtpStore.Intent.ChangeCode("48291"))
                store.accept(OtpStore.Intent.ChangeCode("482913"))
                runCurrent()
                assertEquals(OtpStore.Label.Verified, awaitItem())
            }
            assertEquals(listOf("482913"), repo.verifiedCodes)
        }

    @Test
    fun otpWrongCodeClearsAndShowsError() =
        runStoreTest {
            val repo =
                FakeAuthRepository(clock).apply {
                    session = challenge()
                    verifyResult = AppResult.Failure(AppError.Api(ApiErrorCode.OTP_INVALID, null, false, 0, "c3623b7c"))
                }
            val store = otpStore(repo)
            runCurrent()
            store.accept(OtpStore.Intent.ChangeCode("000000"))
            runCurrent()
            assertEquals("", store.state.code)
            assertNotNull(store.state.error)
            assertFalse(store.state.isVerifying)
        }

    @Test
    fun otpWithoutSessionShowsEmptyState() =
        runStoreTest {
            val store = otpStore(FakeAuthRepository(clock))
            runCurrent()
            assertTrue(store.state.sessionMissing)
            assertFalse(store.state.isLoading)
        }

    // ---------- PIN ----------

    @Test
    fun pinSavedWithoutBiometricsFinishesOnboarding() =
        runStoreTest {
            val repo = FakeCredentialRepository().apply { biometricSupported = false }
            val store = pinStore(repo)
            store.labels.test {
                runCurrent()
                store.type("135790")
                assertEquals(PinSetupStore.Phase.Confirm, store.state.phase)
                store.type("135790")
                runCurrent()
                assertEquals(PinSetupStore.Label.Finished, awaitItem())
            }
            assertEquals("135790", repo.savedPin)
            assertTrue(repo.completed)
        }

    @Test
    fun pinSavedWithBiometricsActivatesThenOffersThem() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = pinStore(repo)
            store.labels.test {
                runCurrent()
                store.type("135790")
                store.type("135790")
                runCurrent()
                assertEquals(PinSetupStore.Label.OfferBiometric, awaitItem())
            }
            // Onboarding is already finished when 05b opens (auto-lock applies there).
            assertTrue(repo.completed)
        }

    @Test
    fun pinSaveFailureNeverFinishesOrOffers() {
        for (supported in listOf(false, true)) {
            runStoreTest {
                val repo =
                    FakeCredentialRepository().apply {
                        biometricSupported = supported
                        saveResult = AppResult.Failure(AppError.Local("storage"))
                    }
                val store = pinStore(repo)
                store.labels.test {
                    runCurrent()
                    store.type("135790")
                    store.type("135790")
                    runCurrent()
                    expectNoEvents()
                }
                assertEquals(PinSetupStore.Phase.Enter, store.state.phase)
                assertNotNull(store.state.error)
                assertFalse(store.state.isSaving)
                assertFalse(repo.completed, "biometricSupported=$supported")
            }
        }
    }

    @Test
    fun pinWeakIsRejectedBeforeConfirm() =
        runStoreTest {
            val store = pinStore(FakeCredentialRepository())
            runCurrent()
            store.type("123456")
            assertEquals(PinSetupStore.Phase.Enter, store.state.phase)
            assertEquals(0, store.state.enteredCount)
            assertNotNull(store.state.error)
        }

    @Test
    fun pinMismatchStartsOver() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = pinStore(repo)
            runCurrent()
            store.type("135790")
            store.type("135791")
            runCurrent()
            assertEquals(PinSetupStore.Phase.Enter, store.state.phase)
            assertNotNull(store.state.error)
            assertEquals(null, repo.savedPin)
        }

    // ---------- 05b Face / fingerprint offer ----------

    @Test
    fun biometricEnableSuccessFinishes() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = biometricStore(repo)
            store.labels.test {
                store.accept(BiometricSetupStore.Intent.Enable)
                runCurrent()
                assertEquals(BiometricSetupStore.Label.Finished, awaitItem())
            }
            assertEquals(1, repo.prompts)
        }

    @Test
    fun biometricCancelOrFailureStillFinishes() {
        val failures =
            listOf(
                FakeBiometricAuthenticator.Cancelled,
                AppResult.Failure(AppError.Biometric(BiometricFailure.Lockout)),
                AppResult.Failure(AppError.Local("storage")),
            )
        for (failure in failures) {
            runStoreTest {
                val repo = FakeCredentialRepository().apply { biometricResult = failure }
                val store = biometricStore(repo)
                store.labels.test {
                    store.accept(BiometricSetupStore.Intent.Enable)
                    runCurrent()
                    assertEquals(BiometricSetupStore.Label.Finished, awaitItem())
                }
                assertEquals(1, repo.prompts)
            }
        }
    }

    @Test
    fun biometricLaterFinishesWithoutPrompt() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = biometricStore(repo)
            store.labels.test {
                store.accept(BiometricSetupStore.Intent.Later)
                runCurrent()
                assertEquals(BiometricSetupStore.Label.Finished, awaitItem())
            }
            assertEquals(0, repo.prompts)
        }

    @Test
    fun biometricSecondEnableWhilePromptIsOpenIsIgnored() =
        runStoreTest {
            val gate = CompletableDeferred<Unit>()
            val repo = FakeCredentialRepository().apply { enableGate = gate }
            val store = biometricStore(repo)
            store.labels.test {
                store.accept(BiometricSetupStore.Intent.Enable)
                runCurrent()
                assertTrue(store.state.isEnabling)
                store.accept(BiometricSetupStore.Intent.Enable)
                runCurrent()
                expectNoEvents()
                assertEquals(1, repo.prompts)

                gate.complete(Unit)
                runCurrent()
                assertEquals(BiometricSetupStore.Label.Finished, awaitItem())
                expectNoEvents()
            }
        }

    @Test
    fun biometricLaterLeavesEvenIfThePromptNeverAnswers() =
        runStoreTest {
            // The system dropped the request (activity recreated while stopped): the prompt never returns.
            val repo = FakeCredentialRepository().apply { enableGate = CompletableDeferred() }
            val store = biometricStore(repo)
            store.labels.test {
                store.accept(BiometricSetupStore.Intent.Enable)
                runCurrent()
                assertTrue(store.state.isEnabling)
                store.accept(BiometricSetupStore.Intent.Later)
                runCurrent()
                assertEquals(BiometricSetupStore.Label.Finished, awaitItem())
                expectNoEvents()
            }
            assertTrue(repo.promptCancelled, "the pending prompt is cancelled, not left running")
        }
}
