package org.tlife.electronicpolicy.core.resources

import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.correlationId

/**
 * Error as a UI model: the message, the "รหัสอ้างอิง" (correlationId) when there is one, and whether
 * repeating the same action can succeed ([retryable] follows AppError.Api.retryable for business errors).
 */
data class ErrorUi(
    val message: StringResource,
    val reference: String? = null,
    val retryable: Boolean = true,
)

fun AppError.toErrorUi(message: StringResource = messageRes()): ErrorUi = ErrorUi(message, correlationId, isRetryable)

/** Whether the user may repeat the same action. Business errors decide through their `retryable` flag. */
val AppError.isRetryable: Boolean
    get() =
        when (this) {
            is AppError.Api -> retryable
            is AppError.AttemptExceeded, is AppError.Validation -> false
            AppError.FileTooLarge, AppError.FileTypeNotSupported -> false
            else -> true
        }
