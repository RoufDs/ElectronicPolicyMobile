package org.tlife.electronicpolicy.feature.auth.data.repository

import org.tlife.electronicpolicy.core.security.storage.SecureStorage
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationGuard
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Keeps the lock and the failure count in [SecureStorage] so they survive leaving the screen or the app. */
internal class SecureRegistrationGuard(
    private val storage: SecureStorage,
    private val clock: Clock,
) : RegistrationGuard {
    override suspend fun lockedUntil(): Instant? =
        storage
            .get(LOCK_KEY)
            ?.toLongOrNull()
            ?.let(Instant::fromEpochSeconds)
            ?.takeIf { it > clock.now() }

    override suspend fun lock() {
        val until = clock.now() + RegistrationGuard.LOCK_MINUTES.minutes
        storage.put(LOCK_KEY, until.epochSeconds.toString())
    }

    override suspend fun failureCount(): Int = storage.get(FAIL_KEY)?.toIntOrNull() ?: 0

    override suspend fun recordFailure(): Int {
        val next = failureCount() + 1
        storage.put(FAIL_KEY, next.toString())
        return next
    }

    override suspend fun clearFailures() = storage.remove(FAIL_KEY)

    private companion object {
        const val LOCK_KEY = "auth.reg_lock_until"
        const val FAIL_KEY = "auth.reg_fail"
    }
}
