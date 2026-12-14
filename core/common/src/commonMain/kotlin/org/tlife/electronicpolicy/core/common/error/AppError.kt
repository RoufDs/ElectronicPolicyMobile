package org.tlife.electronicpolicy.core.common.error

/**
 * Every error the app can show. New kinds are added here, never as error classes inside a feature.
 */
sealed interface AppError {
    data object NoInternet : AppError

    data object Timeout : AppError

    /** HTTP 401 that could not be refreshed. BaseExecutor turns it into SessionManager.endSession(). */
    data object Unauthorized : AppError

    /** Body was not a BaseResponse, or a failure carried no error object. */
    data class Server(val code: String, val message: String?, val correlationId: String?) : AppError

    /** Business error from BaseResponse.error. Retry only when [retryable]. */
    data class Api(
        val code: String,
        val message: String?,
        val retryable: Boolean,
        val retryCount: Int,
        val correlationId: String,
    ) : AppError

    /** error.code = ATTEMP_EXCEED: never retry, disable the repeated action. */
    data class AttemptExceeded(val message: String?, val correlationId: String) : AppError

    /** status = success but data = null on an endpoint that must return data. */
    data class EmptyData(val correlationId: String) : AppError

    data class Validation(val fields: Map<String, String>) : AppError

    /** An attachment is larger than the allowed size. */
    data object FileTooLarge : AppError

    /** An attachment is neither an image nor a PDF. */
    data object FileTypeNotSupported : AppError

    data class Biometric(val reason: BiometricFailure) : AppError

    /** Local storage / crypto failure (secure storage, database). */
    data class Local(val reason: String) : AppError

    data class Unknown(val cause: Throwable) : AppError
}

enum class BiometricFailure { NotAvailable, NotEnrolled, Cancelled, Lockout, Failed }

/** The id shown as "รหัสอ้างอิง" on error screens, when the backend gave one. */
val AppError.correlationId: String?
    get() =
        when (this) {
            is AppError.Server -> correlationId
            is AppError.Api -> correlationId
            is AppError.AttemptExceeded -> correlationId
            is AppError.EmptyData -> correlationId
            else -> null
        }

/** Carries an [AppError] through code that can only throw (Store5 fetchers, UnitOfWork blocks). */
class AppException(val error: AppError) : Exception(error.toString())

fun Throwable.toAppError(): AppError =
    when (this) {
        is AppException -> error
        else -> AppError.Unknown(this)
    }
