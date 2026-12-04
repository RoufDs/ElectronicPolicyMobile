package org.tlife.electronicpolicy.core.lifecycle

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.security.token.TokenStore
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SessionManagerTest {
    private class MutableClock(var now: Instant = Instant.fromEpochSeconds(1_000)) : Clock {
        override fun now(): Instant = now
    }

    private val clock = MutableClock()
    private val tokens = FakeTokenStore()
    private val pins = FakePinStore()
    private val biometric = BiometricPreference(FakeSecureStorage())
    private var userDataCleared = 0
    private val session =
        SessionManager(
            tokens = tokens,
            pinStore = pins,
            biometricPreference = biometric,
            userData = UserDataCleaner { userDataCleared++ },
            clock = clock,
            lockAfter = 5.minutes,
        )

    @Test
    fun startsInitializing() {
        assertEquals(SessionState.Initializing, session.state.value)
    }

    @Test
    fun noTokensMeansNotRegistered() =
        runTest {
            session.restore()
            assertEquals(SessionState.NotRegistered, session.state.value)
        }

    @Test
    fun leftoverPinWithoutTokensIsDiscarded() =
        runTest {
            pins.pin = "135790"
            biometric.setEnabled(true)
            session.restore()
            assertEquals(SessionState.NotRegistered, session.state.value)
            assertNull(pins.pin)
            assertFalse(biometric.isEnabled())
        }

    @Test
    fun tokensWithoutPinAskForPinAgain() =
        runTest {
            tokens.tokens = AuthTokens("a", "r")
            session.restore()
            assertEquals(SessionState.PinSetupPending, session.state.value)
        }

    @Test
    fun pinSetupStartsWithBiometricsOff() =
        runTest {
            // A biometric flag left over without a PIN is never kept.
            tokens.tokens = AuthTokens("a", "r")
            biometric.setEnabled(true)
            session.restore()
            assertEquals(SessionState.PinSetupPending, session.state.value)
            assertFalse(biometric.isEnabled())
            assertTrue(session.hasSession)
        }

    @Test
    fun noSessionBeforeRegistrationOrAfterExpiry() =
        runTest {
            session.restore()
            assertFalse(session.hasSession)
            tokens.tokens = AuthTokens("a", "r")
            session.endSession()
            assertFalse(session.hasSession)
        }

    @Test
    fun tokensWithPinStartLocked() =
        runTest {
            tokens.tokens = AuthTokens("a", "r")
            pins.pin = "135790"
            session.restore()
            assertEquals(SessionState.Locked, session.state.value)
        }

    @Test
    fun newRegistrationNeverInheritsThePreviousPin() =
        runTest {
            pins.pin = "135790"
            biometric.setEnabled(true)
            session.markPinSet()
            session.onRegistered()
            assertEquals(SessionState.PinSetupPending, session.state.value)
            assertNull(pins.pin)
            assertFalse(biometric.isEnabled())
            // Finishing onboarding now must not auto-lock on the old PIN.
            session.activate()
            session.onBackground()
            clock.now += 30.minutes
            session.onForeground()
            assertEquals(SessionState.Active, session.state.value)
        }

    @Test
    fun endSessionWipesEverythingOfTheCustomer() =
        runTest {
            tokens.tokens = AuthTokens("a", "r")
            pins.pin = "135790"
            biometric.setEnabled(true)
            session.endSession()
            assertEquals(SessionState.Expired, session.state.value)
            assertNull(tokens.tokens)
            assertNull(pins.pin)
            assertFalse(biometric.isEnabled())
            assertEquals(1, userDataCleared)
        }

    @Test
    fun autoLocksAfterLongBackgroundWhenPinSet() {
        session.markPinSet()
        session.activate()
        session.onBackground()
        clock.now += 6.minutes
        session.onForeground()
        assertEquals(SessionState.Locked, session.state.value)
    }

    @Test
    fun shortBackgroundDoesNotLock() {
        session.markPinSet()
        session.activate()
        session.onBackground()
        clock.now += 1.minutes
        session.onForeground()
        assertEquals(SessionState.Active, session.state.value)
    }

    @Test
    fun clockSetBackWhileInBackgroundLocks() {
        session.markPinSet()
        session.activate()
        session.onBackground()
        clock.now -= 2.minutes
        session.onForeground()
        assertEquals(SessionState.Locked, session.state.value)
    }

    @Test
    fun endSessionFinishesEvenWhenTheCallerIsCancelled() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            // Clearing tokens is the slow step (e.g. Keychain / Keystore busy).
            val slowTokens =
                object : TokenStore {
                    override suspend fun load(): AuthTokens? = tokens.load()

                    override suspend fun save(tokens: AuthTokens) = this@SessionManagerTest.tokens.save(tokens)

                    override suspend fun clear() {
                        gate.await()
                        tokens.clear()
                    }
                }
            val slowSession =
                SessionManager(
                    tokens = slowTokens,
                    pinStore = pins,
                    biometricPreference = biometric,
                    userData = UserDataCleaner { userDataCleared++ },
                    clock = clock,
                    lockAfter = 5.minutes,
                )
            tokens.tokens = AuthTokens("a", "r")
            pins.pin = "135790"
            // The screen that triggered the wipe is destroyed halfway through it.
            val job = launch { slowSession.endSession() }
            runCurrent()
            job.cancel()
            gate.complete(Unit)
            job.join()
            assertEquals(SessionState.Expired, slowSession.state.value)
            assertNull(tokens.tokens, "tokens must be cleared even though the caller was cancelled")
            assertNull(pins.pin)
            assertEquals(1, userDataCleared)
        }

    @Test
    fun withoutPinNeverAutoLocks() {
        session.activate()
        session.onBackground()
        clock.now += 30.minutes
        session.onForeground()
        assertEquals(SessionState.Active, session.state.value)
    }

    @Test
    fun resetClearsCredentials() =
        runTest {
            tokens.tokens = AuthTokens("a", "r")
            pins.pin = "135790"
            session.reset()
            assertEquals(SessionState.NotRegistered, session.state.value)
            assertNull(tokens.tokens)
            assertNull(pins.pin)
            assertTrue(userDataCleared > 0)
        }
}
