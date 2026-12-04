package org.tlife.electronicpolicy.core.security.biometric

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultLauncher
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.biometric.registerForAuthenticationResult
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.result.AppResult
import kotlin.coroutines.resume

/**
 * Uses biometric 1.4's activity-result API so MainActivity can stay a plain ComponentActivity.
 * MainActivity calls [attach] in onCreate (before STARTED); one launcher per activity serves every prompt.
 */
class AndroidBiometricAuthenticator internal constructor(
    private val context: Context,
) : BiometricAuthenticator {
    private var launcher: AuthenticationResultLauncher? = null
    private var pending: CancellableContinuation<AppResult<Unit>>? = null

    fun attach(activity: ComponentActivity) {
        val registered = activity.registerForAuthenticationResult { result -> deliver(result) }
        launcher = registered
        activity.lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_DESTROY && launcher === registered) launcher = null
            },
        )
    }

    override suspend fun availability(): BiometricAvailability =
        when (BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.Available
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NotEnrolled
            else -> BiometricAvailability.Unavailable
        }

    override suspend fun authenticate(prompt: BiometricPromptText): AppResult<Unit> =
        withContext(Dispatchers.Main) {
            val active =
                launcher ?: return@withContext AppResult.Failure(AppError.Biometric(BiometricFailure.NotAvailable))
            suspendCancellableCoroutine<AppResult<Unit>> { continuation ->
                pending = continuation
                continuation.invokeOnCancellation {
                    active.cancel()
                    pending = null
                }
                active.launch(
                    AuthenticationRequest.biometricRequest(
                        prompt.title,
                        // A custom cancel option reports CustomFallbackSelected
                        // (DefaultCancel was internal in the 1.4 betas).
                        AuthenticationRequest.Biometric.Fallback.CustomOption(prompt.cancel),
                    ) {
                        setSubtitle(prompt.subtitle)
                        setMinStrength(AuthenticationRequest.Biometric.Strength.Class3())
                    },
                )
            }
        }

    private fun deliver(result: AuthenticationResult) {
        val continuation = pending ?: return
        pending = null
        val outcome: AppResult<Unit> =
            when (result) {
                is AuthenticationResult.Success -> AppResult.Success(Unit)
                is AuthenticationResult.Error -> AppResult.Failure(AppError.Biometric(result.errorCode.toFailure()))
                else -> AppResult.Failure(AppError.Biometric(BiometricFailure.Cancelled))
            }
        if (continuation.isActive) continuation.resume(outcome)
    }

    private fun Int.toFailure(): BiometricFailure =
        when (this) {
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_CANCELED,
            -> BiometricFailure.Cancelled

            BiometricPrompt.ERROR_LOCKOUT, BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> BiometricFailure.Lockout

            BiometricPrompt.ERROR_NO_BIOMETRICS -> BiometricFailure.NotEnrolled

            BiometricPrompt.ERROR_HW_NOT_PRESENT, BiometricPrompt.ERROR_HW_UNAVAILABLE -> BiometricFailure.NotAvailable

            else -> BiometricFailure.Failed
        }
}
