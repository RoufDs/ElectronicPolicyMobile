package org.tlife.electronicpolicy.feature.auth.domain.model

import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Registration abuse limits shared by the Register and OTP screens (V6): too many wrong or re-requested OTPs
 * lock registration for [LOCK_MINUTES]; three customer look-ups that find nobody show the Call Center hint.
 */
interface RegistrationGuard {
    suspend fun lockedUntil(): Instant?

    suspend fun lock()

    suspend fun failureCount(): Int

    suspend fun recordFailure(): Int

    suspend fun clearFailures()

    companion object {
        const val LOCK_MINUTES = 30
        const val FAILURES_BEFORE_HINT = 3
    }
}

/** Memory-only guard: the default for tests and previews. The app uses the persisted one. */
class InMemoryRegistrationGuard(private val clock: Clock = Clock.System) : RegistrationGuard {
    private var until: Instant? = null
    private var failures = 0

    override suspend fun lockedUntil(): Instant? = until?.takeIf { it > clock.now() }

    override suspend fun lock() {
        until = clock.now() + RegistrationGuard.LOCK_MINUTES.minutes
    }

    override suspend fun failureCount(): Int = failures

    override suspend fun recordFailure(): Int = ++failures

    override suspend fun clearFailures() {
        failures = 0
    }
}
