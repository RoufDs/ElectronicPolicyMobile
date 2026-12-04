package org.tlife.electronicpolicy.core.network

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult

/**
 * One Idempotency-Key per logical submission. POSTs are never retried automatically, so the only
 * repeat is the user tapping again: after a transient failure (the first attempt may have reached the
 * backend) the same key is re-sent so API Core can drop the duplicate. A new key is minted once the
 * backend has answered, or when the input ([fingerprint]) changes. Kept in memory only.
 */
class IdempotencyKeys(private val newKey: () -> String = ::newIdempotencyKey) {
    private val mutex = Mutex()
    private val pending = mutableMapOf<String, Pair<String, String>>() // operation -> (fingerprint, key)

    suspend fun <T> submit(
        operation: String,
        fingerprint: String,
        call: suspend (idempotencyKey: String) -> AppResult<T>,
    ): AppResult<T> {
        val key =
            mutex.withLock {
                pending[operation]?.takeIf { it.first == fingerprint }?.second
                    ?: newKey().also { pending[operation] = fingerprint to it }
            }
        val result = call(key)
        val keepForRetry = result is AppResult.Failure && result.error.isTransient
        if (!keepForRetry) {
            mutex.withLock { if (pending[operation]?.second == key) pending.remove(operation) }
        }
        return result
    }
}

/**
 * The request may or may not have been processed: no business answer was received. Only these errors
 * are worth retrying with the same input (business errors follow [AppError.Api.retryable]).
 */
val AppError.isTransient: Boolean
    get() = this is AppError.NoInternet || this is AppError.Timeout || this is AppError.Server
