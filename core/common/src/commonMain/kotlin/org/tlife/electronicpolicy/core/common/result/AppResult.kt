package org.tlife.electronicpolicy.core.common.result

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException

/** Type-safe result returned by every layer instead of throwing across layers. */
sealed interface AppResult<out T> {
    data class Success<out T>(val data: T) : AppResult<T>

    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> =
    when (this) {
        is AppResult.Success -> AppResult.Success(transform(data))
        is AppResult.Failure -> this
    }

inline fun <T, R> AppResult<T>.flatMap(transform: (T) -> AppResult<R>): AppResult<R> =
    when (this) {
        is AppResult.Success -> transform(data)
        is AppResult.Failure -> this
    }

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onFailure(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Failure) action(error)
    return this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.data

/**
 * Unwraps the value or throws [AppException]. Only for code that is itself wrapped by a boundary
 * that converts back to [AppResult] (UnitOfWork, Store5 fetchers, UseCase).
 */
fun <T> AppResult<T>.getOrThrow(): T =
    when (this) {
        is AppResult.Success -> data
        is AppResult.Failure -> throw AppException(error)
    }
