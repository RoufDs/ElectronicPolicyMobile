package org.tlife.electronicpolicy.core.security.biometric

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.result.AppResult
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAErrorAppCancel
import platform.LocalAuthentication.LAErrorBiometryLockout
import platform.LocalAuthentication.LAErrorBiometryNotAvailable
import platform.LocalAuthentication.LAErrorBiometryNotEnrolled
import platform.LocalAuthentication.LAErrorSystemCancel
import platform.LocalAuthentication.LAErrorUserCancel
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import kotlin.coroutines.resume

/** LocalAuthentication; Info.plist must contain NSFaceIDUsageDescription. */
@OptIn(ExperimentalForeignApi::class)
internal class IosBiometricAuthenticator : BiometricAuthenticator {
    override suspend fun availability(): BiometricAvailability {
        val context = LAContext()
        if (context.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, error = null)) {
            return BiometricAvailability.Available
        }
        // canEvaluatePolicy does not tell "not enrolled" apart without the NSError; treat both as unavailable.
        return BiometricAvailability.Unavailable
    }

    override suspend fun authenticate(prompt: BiometricPromptText): AppResult<Unit> =
        suspendCancellableCoroutine { continuation ->
            val context = LAContext()
            context.localizedCancelTitle = prompt.cancel
            continuation.invokeOnCancellation { context.invalidate() }
            context.evaluatePolicy(
                LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                localizedReason = prompt.subtitle.ifBlank { prompt.title },
            ) { success, error ->
                val result: AppResult<Unit> =
                    if (success) {
                        AppResult.Success(Unit)
                    } else {
                        AppResult.Failure(AppError.Biometric(error?.code.toFailure()))
                    }
                if (continuation.isActive) continuation.resume(result)
            }
        }

    private fun Long?.toFailure(): BiometricFailure =
        when (this) {
            LAErrorUserCancel, LAErrorAppCancel, LAErrorSystemCancel -> BiometricFailure.Cancelled
            LAErrorBiometryLockout -> BiometricFailure.Lockout
            LAErrorBiometryNotEnrolled -> BiometricFailure.NotEnrolled
            LAErrorBiometryNotAvailable -> BiometricFailure.NotAvailable
            else -> BiometricFailure.Failed
        }
}
