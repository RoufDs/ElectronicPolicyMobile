package org.tlife.electronicpolicy.core.navigation

// Navigation contracts crossing feature boundaries. Features call these; only :shared
// (RootComponent) implements them, so no feature ever imports another feature.

/** Exits of feature:auth (Welcome, Register, OTP, PIN setup, face / fingerprint offer). */
interface AuthNav {
    fun openConsent()

    fun openContact()

    fun openOtp()

    /** OTP verified: replaces the onboarding stack so Back cannot return to OTP. */
    fun openPinSetup()

    /**
     * PIN saved and the session is already Active, on a device with biometrics enrolled: offer them (05b).
     * Replaces the PIN screen, so Back cannot return to it.
     */
    fun openBiometricSetup()

    /** Onboarding is over (PIN saved, biometric offer answered or not shown): show "ลงทะเบียนสำเร็จ". */
    fun finishOnboarding()

    /** Registration done: lock the fresh session and show the PIN login screen. */
    fun openLogin()

    /** Welcome on top of the stack (e.g. from the Login back arrow); Back returns to where it was opened. */
    fun openWelcome()

    /** Login finished: the session is active, go to Main. */
    fun enterApp()

    fun back()
}

/** Exits of feature:consent. */
interface ConsentNav {
    fun onConsentsAccepted()

    fun back()
}

/** Opens a URL in the in-app browser (Custom Tabs / SFSafariViewController) or an external one. */
fun interface ExternalLinkLauncher {
    fun open(url: String)
}
