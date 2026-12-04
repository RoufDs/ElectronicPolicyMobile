package org.tlife.electronicpolicy.core.security.biometric

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.security.storage.SecureKeys
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

enum class BiometricAvailability { Available, NotEnrolled, Unavailable }

/** Already-localized texts for the system prompt (resolved by the caller from core:resources). */
data class BiometricPromptText(val title: String, val subtitle: String, val cancel: String)

/**
 * Face / fingerprint authentication.
 * Android: BiometricPrompt via biometric 1.4 activity-result API (MainActivity stays ComponentActivity).
 * iOS: LocalAuthentication (needs NSFaceIDUsageDescription in Info.plist).
 */
interface BiometricAuthenticator {
    suspend fun availability(): BiometricAvailability

    /** Failure carries [org.tlife.electronicpolicy.core.common.error.AppError.Biometric]. */
    suspend fun authenticate(prompt: BiometricPromptText): AppResult<Unit>
}

/**
 * Whether the user turned on biometric unlock. Not a secret, but kept beside the PIN.
 *
 * This flag only records the user's choice; it is NOT an authentication factor. The Unlock screen
 * (outside onboarding) must bind biometric success to a key that only a successful scan can use
 * (Android: Keystore key with setUserAuthenticationRequired + BiometricPrompt CryptoObject;
 * iOS: Keychain item with SecAccessControl .biometryCurrentSet), and release the session from that key.
 * Otherwise a hooked "success" callback on a rooted / jailbroken device would bypass the PIN.
 */
class BiometricPreference(private val storage: SecureStorage) {
    suspend fun isEnabled(): Boolean = storage.get(SecureKeys.BIOMETRIC_ENABLED) == TRUE

    suspend fun setEnabled(enabled: Boolean) {
        if (enabled) storage.put(SecureKeys.BIOMETRIC_ENABLED, TRUE) else storage.remove(SecureKeys.BIOMETRIC_ENABLED)
    }

    private companion object {
        const val TRUE = "1"
    }
}
