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
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.core.testing.FakeBiometricAuthenticator
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.DocumentType
import org.tlife.electronicpolicy.feature.auth.domain.model.InMemoryRegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.repository.AuthRepository
import org.tlife.electronicpolicy.feature.auth.domain.repository.CredentialRepository
import org.tlife.electronicpolicy.feature.auth.domain.usecase.CompleteOnboardingUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricSupportUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricUnlockUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetOtpSessionUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.OpenBiometricSettingsUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResendOtpUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResetRegistrationUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.SetPinUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.UnlockUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.UnlockWithBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyCustomerUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyOtpUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyPinUseCase
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStore
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginStore
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginStoreFactory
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

@Suppress("LargeClass") // one scenario-per-test file for the onboarding stores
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
        var availability = BiometricAvailability.Available
        var biometricSupported: Boolean
            get() = availability == BiometricAvailability.Available
            set(value) {
                availability = if (value) BiometricAvailability.Available else BiometricAvailability.Unavailable
            }
        var pinMatches = true
        var unlocked = false
        var sessionEnded = false
        var biometricResult: AppResult<Unit> = AppResult.Success(Unit)
        var prompts = 0
        var promptCancelled = false

        /** When set, enableBiometric suspends here, like a system prompt waiting for the user. */
        var enableGate: CompletableDeferred<Unit>? = null

        override suspend fun savePin(pin: String): AppResult<Unit> {
            if (saveResult is AppResult.Success) savedPin = pin
            return saveResult
        }

        override suspend fun biometricAvailability(): BiometricAvailability = availability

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

        override suspend fun verifyPin(pin: String): AppResult<Boolean> = AppResult.Success(pinMatches)

        override suspend fun isBiometricUnlockUsable(): Boolean = biometricSupported

        override suspend fun authenticateBiometric(prompt: BiometricPromptContent): AppResult<Unit> = biometricResult

        override fun unlock() {
            unlocked = true
        }

        override suspend fun endSession() {
            sessionEnded = true
        }
    }

    private class FakeSettingsLauncher : DeviceSettingsLauncher {
        var opened = 0
        var result = true

        override fun openBiometricSettings(): Boolean {
            opened++
            return result
        }
    }

    private fun TestScope.registerStore(
        repo: FakeAuthRepository,
        guard: RegistrationGuard = InMemoryRegistrationGuard(clock),
    ): RegisterStore =
        RegisterStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            clock = clock,
            verifyCustomer = VerifyCustomerUseCase(repo, clock, StandardTestDispatcher(testScheduler)),
            guard = guard,
        ).create()

    private fun TestScope.otpStore(
        repo: FakeAuthRepository,
        guard: RegistrationGuard = InMemoryRegistrationGuard(clock),
    ): OtpStore {
        val io = StandardTestDispatcher(testScheduler)
        return OtpStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            clock = clock,
            getOtpSession = GetOtpSessionUseCase(repo, io),
            verifyOtp = VerifyOtpUseCase(repo, io),
            resendOtp = ResendOtpUseCase(repo, io),
            guard = guard,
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

    private fun TestScope.biometricStore(
        repo: FakeCredentialRepository,
        launcher: FakeSettingsLauncher = FakeSettingsLauncher(),
    ): BiometricSetupStore {
        val io = StandardTestDispatcher(testScheduler)
        return BiometricSetupStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            enableBiometric = EnableBiometricUseCase(repo, io),
            getBiometricSupport = GetBiometricSupportUseCase(repo, io),
            openBiometricSettings = OpenBiometricSettingsUseCase(launcher, io),
            promptProvider = { BiometricPromptContent("title", "subtitle", "cancel") },
        ).create()
    }

    private fun TestScope.loginStore(repo: FakeCredentialRepository): LoginStore {
        val io = StandardTestDispatcher(testScheduler)
        return LoginStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session = session,
            mainContext = StandardTestDispatcher(testScheduler),
            verifyPin = VerifyPinUseCase(repo, io),
            unlock = UnlockUseCase(repo, io),
            getBiometricUnlock = GetBiometricUnlockUseCase(repo, io),
            unlockWithBiometric = UnlockWithBiometricUseCase(repo, io),
            resetRegistration = ResetRegistrationUseCase(repo, io),
            promptProvider = { BiometricPromptContent("title", "subtitle", "cancel") },
        ).create()
    }

    private fun LoginStore.type(pin: String) = pin.forEach { accept(LoginStore.Intent.EnterDigit(it - '0')) }

    private fun PinSetupStore.type(pin: String) = pin.forEach { accept(PinSetupStore.Intent.EnterDigit(it - '0')) }

    // ---------- Register ----------

    @Test
    fun registerValidFormRequestsOtp() =
        runStoreTest {
            val repo = FakeAuthRepository(clock)
            val store = registerStore(repo)
            store.labels.test {
                store.accept(RegisterStore.Intent.ChangeDocumentNo("1-1017-00203-45-0"))
                store.accept(RegisterStore.Intent.ChangeBirthDate(BIRTH_DATE))
                store.accept(RegisterStore.Intent.ChangeMobile("089-123-5678"))
                store.accept(RegisterStore.Intent.Submit)
                advanceUntilIdle()
                assertEquals(RegisterStore.Label.OtpRequested, awaitItem())
            }
            assertEquals(
                CustomerIdentity(DocumentType.CitizenId, "1101700203450", BIRTH_DATE, "0891235678"),
                repo.requested.single(),
            )
        }

    @Test
    fun registerBadChecksumNeverCallsApi() =
        runStoreTest {
            val repo = FakeAuthRepository(clock)
            val store = registerStore(repo)
            store.accept(RegisterStore.Intent.ChangeDocumentNo("1101700203451"))
            store.accept(RegisterStore.Intent.ChangeBirthDate(BIRTH_DATE))
            store.accept(RegisterStore.Intent.ChangeMobile("0891235678"))
            store.accept(RegisterStore.Intent.Submit)
            advanceUntilIdle()
            assertNotNull(store.state.documentNoError)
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
            store.accept(RegisterStore.Intent.ChangeDocumentNo("1101700203450"))
            store.accept(RegisterStore.Intent.ChangeBirthDate(BIRTH_DATE))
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
            store.accept(RegisterStore.Intent.ChangeDocumentNo("1101700203450"))
            store.accept(RegisterStore.Intent.ChangeBirthDate(BIRTH_DATE))
            store.accept(RegisterStore.Intent.ChangeMobile("0891235678"))
            store.accept(RegisterStore.Intent.Submit)
            advanceUntilIdle()
            assertFalse(store.state.isSubmitting)
            assertNotNull(store.state.error)
        }

    @Test
    fun registerRestoresAPersistedLockAndTheCallCenterHint() =
        runStoreTest {
            val guard = InMemoryRegistrationGuard(clock)
            guard.lock()
            repeat(3) { guard.recordFailure() }
            val store = registerStore(FakeAuthRepository(clock), guard)
            runCurrent()
            assertTrue(store.state.isLocked)
            assertTrue(store.state.showCallCenterHint)
            assertFalse(store.state.canSubmit)
        }

    @Test
    fun registerAttemptExceededPersistsTheLock() =
        runStoreTest {
            val guard = InMemoryRegistrationGuard(clock)
            val repo =
                FakeAuthRepository(clock).apply {
                    requestResult = AppResult.Failure(AppError.AttemptExceeded("limit", "c3623b7c"))
                }
            val store = registerStore(repo, guard)
            store.accept(RegisterStore.Intent.ChangeDocumentNo("1101700203450"))
            store.accept(RegisterStore.Intent.ChangeBirthDate(BIRTH_DATE))
            store.accept(RegisterStore.Intent.ChangeMobile("0800000000"))
            store.accept(RegisterStore.Intent.Submit)
            advanceUntilIdle()
            assertNotNull(guard.lockedUntil())
        }

    @Test
    fun otpAttemptExceededLocksRegistration() =
        runStoreTest {
            val guard = InMemoryRegistrationGuard(clock)
            val repo =
                FakeAuthRepository(clock).apply {
                    session = challenge()
                    verifyResult = AppResult.Failure(AppError.AttemptExceeded("limit", "c3623b7c"))
                }
            val store = otpStore(repo, guard)
            runCurrent()
            store.accept(OtpStore.Intent.ChangeCode("482913"))
            runCurrent()
            assertTrue(store.state.isLocked)
            assertNotNull(guard.lockedUntil())
        }

    @Test
    fun otpShowsTheExpiryCountdown() =
        runStoreTest {
            val repo = FakeAuthRepository(clock).apply { session = challenge() }
            val store = otpStore(repo)
            runCurrent()
            assertEquals("05:00", store.state.expiryCountdown)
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

    @Test
    fun registerPassportRequestsOtpWithPassportNumber() =
        runStoreTest {
            val repo = FakeAuthRepository(clock)
            val store = registerStore(repo)
            store.labels.test {
                store.accept(RegisterStore.Intent.ChangeDocumentType(DocumentType.Passport))
                store.accept(RegisterStore.Intent.ChangeDocumentNo("ab-123456"))
                store.accept(RegisterStore.Intent.ChangeBirthDate(BIRTH_DATE))
                store.accept(RegisterStore.Intent.ChangeMobile("0891235678"))
                store.accept(RegisterStore.Intent.Submit)
                advanceUntilIdle()
                assertEquals(RegisterStore.Label.OtpRequested, awaitItem())
            }
            assertEquals(DocumentType.Passport, repo.requested.single().documentType)
            assertEquals("AB123456", repo.requested.single().documentNo)
        }

    @Test
    fun registerFutureBirthDateBlocksSubmit() =
        runStoreTest {
            val repo = FakeAuthRepository(clock)
            val store = registerStore(repo)
            store.accept(RegisterStore.Intent.ChangeDocumentNo("1101700203450"))
            store.accept(RegisterStore.Intent.ChangeBirthDate(BirthDate(2999, 1, 1)))
            store.accept(RegisterStore.Intent.ChangeMobile("0891235678"))
            store.accept(RegisterStore.Intent.Submit)
            advanceUntilIdle()
            assertNotNull(store.state.birthDateError)
            assertFalse(store.state.canSubmit)
            assertTrue(repo.requested.isEmpty())
        }

    // ---------- Biometric offer when nothing is enrolled ----------

    @Test
    fun pinSaveOffersBiometricWhenNotEnrolledYet() =
        runStoreTest {
            val repo = FakeCredentialRepository().apply { availability = BiometricAvailability.NotEnrolled }
            val store = pinStore(repo)
            store.labels.test {
                runCurrent()
                store.type("135790")
                store.type("135790")
                runCurrent()
                assertEquals(PinSetupStore.Label.OfferBiometric, awaitItem())
            }
        }

    @Test
    fun biometricNotEnrolledAsksThenOpensSettingsAndPromptsOnReturn() =
        runStoreTest {
            val repo = FakeCredentialRepository().apply { availability = BiometricAvailability.NotEnrolled }
            val launcher = FakeSettingsLauncher()
            val store = biometricStore(repo, launcher)
            store.labels.test {
                store.accept(BiometricSetupStore.Intent.Enable)
                runCurrent()
                assertTrue(store.state.showSettingsDialog)
                assertFalse(store.state.isEnabling)
                assertEquals(0, repo.prompts)
                assertEquals(0, launcher.opened)

                store.accept(BiometricSetupStore.Intent.ConfirmOpenSettings)
                runCurrent()
                assertEquals(1, launcher.opened)
                assertTrue(store.state.isAwaitingSettings)
                assertFalse(store.state.showSettingsDialog)

                // Back from the settings without enrolling anything: stay on the offer.
                store.accept(BiometricSetupStore.Intent.ReturnedFromSettings)
                runCurrent()
                assertFalse(store.state.isAwaitingSettings)
                assertEquals(0, repo.prompts)
                expectNoEvents()

                // Sent away again, enrols this time, comes back: the prompt runs.
                store.accept(BiometricSetupStore.Intent.Enable)
                runCurrent()
                store.accept(BiometricSetupStore.Intent.ConfirmOpenSettings)
                runCurrent()
                repo.availability = BiometricAvailability.Available
                store.accept(BiometricSetupStore.Intent.ReturnedFromSettings)
                runCurrent()
                assertEquals(1, repo.prompts)
                assertEquals(BiometricSetupStore.Label.Finished, awaitItem())
            }
        }

    @Test
    fun biometricResumeWithoutLeavingToSettingsIsIgnored() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = biometricStore(repo)
            store.labels.test {
                store.accept(BiometricSetupStore.Intent.ReturnedFromSettings)
                runCurrent()
                assertEquals(0, repo.prompts)
                expectNoEvents()
            }
        }

    @Test
    fun biometricDialogCancelStaysOnTheOffer() =
        runStoreTest {
            val repo = FakeCredentialRepository().apply { availability = BiometricAvailability.NotEnrolled }
            val launcher = FakeSettingsLauncher()
            val store = biometricStore(repo, launcher)
            store.accept(BiometricSetupStore.Intent.Enable)
            runCurrent()
            store.accept(BiometricSetupStore.Intent.DismissSettingsDialog)
            runCurrent()
            assertFalse(store.state.showSettingsDialog)
            assertEquals(0, launcher.opened)
        }

    @Test
    fun biometricSettingsNotOpenableFinishes() =
        runStoreTest {
            val repo = FakeCredentialRepository().apply { availability = BiometricAvailability.NotEnrolled }
            val store = biometricStore(repo, FakeSettingsLauncher().apply { result = false })
            store.labels.test {
                store.accept(BiometricSetupStore.Intent.Enable)
                runCurrent()
                store.accept(BiometricSetupStore.Intent.ConfirmOpenSettings)
                runCurrent()
                assertEquals(BiometricSetupStore.Label.Finished, awaitItem())
            }
        }

    // ---------- Login ----------

    @Test
    fun loginCorrectPinUnlocks() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = loginStore(repo)
            store.labels.test {
                runCurrent()
                store.type("135790")
                runCurrent()
                assertEquals(LoginStore.Label.Unlocked, awaitItem())
            }
            assertTrue(repo.unlocked)
        }

    @Test
    fun loginWrongPinCountsDownAndFifthLocksOutUntilConfirmed() =
        runStoreTest {
            val repo = FakeCredentialRepository().apply { pinMatches = false }
            val store = loginStore(repo)
            runCurrent()
            repeat(4) { attempt ->
                store.type("135790")
                runCurrent()
                assertEquals(4 - attempt, store.state.attemptsLeft)
                assertEquals(0, store.state.enteredCount)
            }
            assertFalse(repo.sessionEnded)
            store.type("135790")
            runCurrent()
            // The V6 lockout dialog comes first; the registration is only reset once it is confirmed.
            assertTrue(store.state.lockedOut)
            assertFalse(store.state.inputEnabled)
            assertFalse(repo.sessionEnded)
            store.accept(LoginStore.Intent.ConfirmLockout)
            runCurrent()
            assertTrue(repo.sessionEnded)
            assertFalse(repo.unlocked)
        }

    @Test
    fun loginBiometricKeyOnlyWhenUsableAndUnlocks() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = loginStore(repo)
            store.labels.test {
                runCurrent()
                assertTrue(store.state.biometricUsable)
                store.accept(LoginStore.Intent.UseBiometric)
                runCurrent()
                assertEquals(LoginStore.Label.Unlocked, awaitItem())
            }
        }

    @Test
    fun loginBiometricFailureAsksForThePin() =
        runStoreTest {
            val repo = FakeCredentialRepository().apply { biometricResult = FakeBiometricAuthenticator.Cancelled }
            val store = loginStore(repo)
            runCurrent()
            store.accept(LoginStore.Intent.UseBiometric)
            runCurrent()
            assertTrue(store.state.biometricFailed)
            assertFalse(store.state.isVerifying)
            assertFalse(repo.unlocked)
        }

    @Test
    fun loginForgotPinEndsTheSession() =
        runStoreTest {
            val repo = FakeCredentialRepository()
            val store = loginStore(repo)
            runCurrent()
            store.accept(LoginStore.Intent.ForgotPin)
            runCurrent()
            assertTrue(repo.sessionEnded)
        }

    private companion object {
        val BIRTH_DATE = BirthDate(1990, 5, 17)
    }
}
