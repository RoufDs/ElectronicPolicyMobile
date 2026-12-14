package org.tlife.electronicpolicy.core.lifecycle.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.pin.PinStore
import org.tlife.electronicpolicy.core.security.token.TokenStore
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

sealed interface SessionState {
    /** Reading tokens / PIN from secure storage. */
    data object Initializing : SessionState

    /** No tokens: onboarding (Welcome -> Consent -> Register -> OTP). */
    data object NotRegistered : SessionState

    /** Registered, no PIN saved yet (the app was closed before one was saved): ask for the PIN. */
    data object PinSetupPending : SessionState

    /** PIN set: unlock with PIN / biometrics. */
    data object Locked : SessionState

    data object Active : SessionState

    /** The backend ended the session (refresh token rejected): everything was cleared, start over. */
    data object Expired : SessionState
}

/**
 * Single source of truth for where the user stands. RootComponent picks its stack from this state;
 * in-flow navigation (Welcome -> Consent -> ...) goes through the navigation contracts instead.
 *
 * Credentials always belong to one customer: a session never starts with a PIN, biometric flag or
 * per-customer data left over from a previous one.
 */
@Suppress("TooManyFunctions") // one place for the whole session lifecycle (lock, unlock, expiry, customer id)
class SessionManager(
    private val tokens: TokenStore,
    private val pinStore: PinStore,
    private val biometricPreference: BiometricPreference,
    private val userData: UserDataCleaner,
    private val clock: Clock,
    private val lockAfter: Duration,
) {
    private val mutableState = MutableStateFlow<SessionState>(SessionState.Initializing)
    val state: StateFlow<SessionState> = mutableState.asStateFlow()

    /** Tokens exist (PIN setup, locked or active). Before registration there is no session to end. */
    val hasSession: Boolean
        get() =
            when (state.value) {
                SessionState.PinSetupPending, SessionState.Locked, SessionState.Active -> true
                SessionState.Initializing, SessionState.NotRegistered, SessionState.Expired -> false
            }

    private var hasPin = false
    private var backgroundAt: Instant? = null

    /** Derives the launch state from secure storage. Storage failures fall back to onboarding. */
    @Suppress("TooGenericExceptionCaught", "SwallowedException") // unreadable storage = start over
    suspend fun restore() {
        val next =
            try {
                if (tokens.load() == null) {
                    // A PIN or biometric flag without tokens belongs to nobody: never reuse it.
                    clearCredentials()
                    SessionState.NotRegistered
                } else {
                    hasPin = pinStore.isSet()
                    if (hasPin) {
                        SessionState.Locked
                    } else {
                        // Face / fingerprint unlock needs a PIN to fall back to: PIN setup starts clean.
                        clearCredentials()
                        SessionState.PinSetupPending
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SessionState.NotRegistered
            }
        mutableState.value = next
    }

    /** Owner of the signed-in tokens: part of every per-customer cache key. Null before registration. */
    @Suppress("TooGenericExceptionCaught", "SwallowedException") // unreadable storage = no customer
    suspend fun customerId(): String? =
        try {
            tokens.load()?.customerId?.takeIf { it.isNotEmpty() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    fun onBackground() {
        backgroundAt = clock.now()
    }

    fun onForeground() {
        val since = backgroundAt ?: return
        backgroundAt = null
        val away = clock.now() - since
        // A negative time away means the device clock was set back while in the background: lock rather
        // than trust it.
        val lockDue = away >= lockAfter || away.isNegative()
        // Without a PIN there is nothing to unlock with, so only lock when one is set.
        if (hasPin && state.value == SessionState.Active && lockDue) {
            mutableState.value = SessionState.Locked
        }
    }

    /**
     * OTP verified and the new customer's tokens are saved. Any PIN / biometric flag still stored
     * belongs to a previous customer, so it is cleared before PIN setup.
     */
    suspend fun onRegistered() =
        withContext(NonCancellable) {
            clearCredentials()
            mutableState.value = SessionState.PinSetupPending
        }

    fun markPinSet() {
        hasPin = true
    }

    /** Asks for the PIN now (right after registration the customer signs in once, as in the V6 flow). */
    fun lock() {
        if (hasPin && state.value == SessionState.Active) mutableState.value = SessionState.Locked
    }

    /** PIN saved (onboarding done) or unlocked. */
    fun activate() {
        mutableState.value = SessionState.Active
    }

    /**
     * The backend ended the session (refresh token rejected / 401): clears tokens, PIN, biometric
     * flag and every per-customer table, then asks for registration from the start (consent included).
     */
    suspend fun endSession() =
        withContext(NonCancellable) {
            wipe()
            mutableState.value = SessionState.Expired
        }

    /** Debug only: same wipe as [endSession], back to first launch. */
    suspend fun reset() =
        withContext(NonCancellable) {
            wipe()
            mutableState.value = SessionState.NotRegistered
        }

    // Wipes and the state change that follows run in NonCancellable: the caller's scope (a screen's Store)
    // may be destroyed midway, and a half-done wipe must never be left behind. Inside it, runCatching only
    // ever sees real storage failures, never cancellation.
    private suspend fun wipe() {
        // Best effort, each step on its own: one failure must not keep the others' data around.
        runCatching { tokens.clear() }
        clearCredentials()
        runCatching { userData.clearUserData() }
        backgroundAt = null
    }

    private suspend fun clearCredentials() =
        withContext(NonCancellable) {
            runCatching { pinStore.clear() }
            runCatching { biometricPreference.setEnabled(false) }
            hasPin = false
        }
}
