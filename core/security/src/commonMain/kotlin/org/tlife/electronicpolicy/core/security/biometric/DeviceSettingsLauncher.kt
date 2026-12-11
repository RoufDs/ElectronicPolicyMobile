package org.tlife.electronicpolicy.core.security.biometric

/**
 * Sends the user to the operating system screen where they can enrol a face or fingerprint.
 *
 * Android opens the biometric enrolment screen (falls back to security settings). iOS cannot deep-link
 * into Face ID / Touch ID settings, so it opens this app's page in Settings, one tap away from them.
 */
interface DeviceSettingsLauncher {
    /** @return true when some settings screen was started, false when the device has none to open. */
    fun openBiometricSettings(): Boolean
}
