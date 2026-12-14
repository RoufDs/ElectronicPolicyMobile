package org.tlife.electronicpolicy.core.resources

import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure

/**
 * Generic message for an [AppError]. Features map the codes they handle differently
 * (e.g. OTP_INVALID) first and fall back to this.
 */
@Suppress("CyclomaticComplexMethod") // one message per error type
fun AppError.messageRes(): StringResource =
    when (this) {
        AppError.NoInternet -> {
            Res.string.error_no_internet
        }

        AppError.Timeout -> {
            Res.string.error_timeout
        }

        AppError.Unauthorized -> {
            Res.string.error_session_expired
        }

        is AppError.AttemptExceeded -> {
            Res.string.error_attempt_exceeded
        }

        is AppError.Server, is AppError.EmptyData -> {
            Res.string.error_server
        }

        // retryable=false: trying again cannot help, so do not say "try again".
        is AppError.Api -> {
            if (retryable) Res.string.error_server else Res.string.error_not_retryable
        }

        is AppError.Local -> {
            Res.string.error_storage
        }

        is AppError.Biometric -> {
            when (reason) {
                BiometricFailure.Lockout -> Res.string.error_biometric_lockout
                BiometricFailure.NotAvailable, BiometricFailure.NotEnrolled -> Res.string.error_biometric_unavailable
                BiometricFailure.Cancelled, BiometricFailure.Failed -> Res.string.error_biometric_failed
            }
        }

        AppError.FileTooLarge -> {
            Res.string.error_file_too_large
        }

        AppError.FileTypeNotSupported -> {
            Res.string.error_file_type
        }

        is AppError.Validation, is AppError.Unknown -> {
            Res.string.error_unknown
        }
    }
