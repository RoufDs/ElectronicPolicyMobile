package org.tlife.electronicpolicy.core.cache

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import org.mobilenativefoundation.store.store5.Fetcher
import org.mobilenativefoundation.store.store5.MemoryPolicy
import org.mobilenativefoundation.store.store5.SourceOfTruth
import org.mobilenativefoundation.store.store5.Store
import org.mobilenativefoundation.store.store5.StoreBuilder
import org.mobilenativefoundation.store.store5.StoreReadResponse
import org.mobilenativefoundation.store.store5.Validator
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.toAppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.getOrThrow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Lifetime of cached data. Memory expires through Store5's MemoryPolicy; the SQLDelight source of
 * truth has no TTL, so freshness is decided by [isFresh] (e.g. a `fetched_at` column).
 */
data class CachePolicy<T>(
    val memoryTtl: Duration? = 10.minutes,
    val memoryMaxSize: Long = 50,
    val isFresh: (suspend (T) -> Boolean)? = null,
)

/**
 * Standard Store5 setup: network fetcher + SQLDelight source of truth. Data that is read often and
 * changes rarely only (profile, policies). Infinite lists use [Paginator]; mutations are not cached.
 * Keys of personal data must contain the customer id.
 */
object CachedResource {
    fun <K : Any, N : Any, T : Any> create(
        fetch: suspend (K) -> AppResult<N>,
        read: (K) -> Flow<T?>,
        write: suspend (K, N) -> Unit,
        delete: suspend (K) -> Unit,
        deleteAll: suspend () -> Unit,
        policy: CachePolicy<T> = CachePolicy(),
    ): Store<K, T> {
        val builder: StoreBuilder<K, T> =
            StoreBuilder.from(
                fetcher = Fetcher.of<K, N> { key -> fetch(key).getOrThrow() },
                sourceOfTruth =
                    SourceOfTruth.of<K, N, T>(
                        reader = read,
                        writer = write,
                        delete = delete,
                        deleteAll = deleteAll,
                    ),
            )
        val ttl = policy.memoryTtl
        if (ttl == null) {
            builder.disableCache()
        } else {
            builder.cachePolicy(
                MemoryPolicy
                    .builder<K, T>()
                    .setExpireAfterWrite(ttl)
                    .setMaxSize(policy.memoryMaxSize)
                    .build(),
            )
        }
        val isFresh = policy.isFresh
        if (isFresh != null) builder.validator(Validator.by<T> { isFresh(it) })
        return builder.build()
    }
}

/** Store5 responses -> AppResult. Loading / NoNewData / Initial are left to the MVI Store's own loading state. */
fun <T> Flow<StoreReadResponse<T>>.toAppResults(): Flow<AppResult<T>> =
    mapNotNull { response ->
        when (response) {
            is StoreReadResponse.Data -> {
                AppResult.Success(response.value)
            }

            is StoreReadResponse.Error.Exception -> {
                AppResult.Failure(response.error.toAppError())
            }

            is StoreReadResponse.Error -> {
                AppResult.Failure(
                    AppError.Server(code = "STORE", message = response.errorMessageOrNull(), correlationId = null),
                )
            }

            else -> {
                null
            }
        }
    }

/** Clears every key, e.g. on logout (Store5 5.1 has no clearAll()). */
suspend fun <K : Any, T : Any> Store<K, T>.clearAll() = clear()
