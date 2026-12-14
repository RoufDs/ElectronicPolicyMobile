package org.tlife.electronicpolicy.core.navigation

import kotlinx.coroutines.flow.Flow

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

/** Tabs of the signed-in app. Contact and Settings are not tabs yet (they open [Destination]). */
enum class MainTab { Home, Policies, Inbox }

/** Screens of later stages. Until they exist, opening one shows a "coming soon" dialog. */
enum class Destination {
    Claim,
    ClaimHistory,
    ChangeInfo,
    ChangeHistory,
    Pay,
    PayHistory,
    History,
    Certificate,
    Hospitals,
    BuyOnline,
    News,
    Contact,
    Settings,
}

/** Exits of feature:home, feature:policy and feature:notification (the signed-in app). */
interface MainNav {
    fun openTab(tab: MainTab)

    /** The card menu of one policy (V6 12). */
    fun openPolicyCard(policyId: String)

    /** Policy information; [tab] is the index of the tab to show first. */
    fun openPolicyInfo(policyId: String, tab: Int = 0)

    /** A screen of a later stage, optionally for one policy. */
    fun open(destination: Destination, policyId: String? = null)

    /** One claim's detail (e.g. from the Home to-do "send more documents"). */
    fun openClaim(claimNo: String)

    fun back()
}

/** Exits of feature:claim (V6 17-25). */
interface ClaimNav {
    /** Start a new claim for one policy. */
    fun openWizard(policyId: String)

    /** Continue the saved draft. */
    fun resumeDraft()

    fun openDetail(claimNo: String)

    /** The claim was submitted: replaces the wizard so Back cannot return to a sent form. */
    fun claimSubmitted(claimNo: String)

    /** Claim history on top of Home. */
    fun openHistory()

    fun openHome()

    fun openContact()

    fun back()
}

/** Exits of feature:change (V6 26-29). */
interface ChangeNav {
    /** The address form; [policyId] null = the "all policies" choice of the select screen. */
    fun openAddress(policyId: String?)

    /** The request was sent: replaces the form so Back cannot return to a sent request. */
    fun changeSubmitted(refNo: String)

    /** Change-request history on top of Home. */
    fun openHistory()

    fun openHome()

    /** A change type whose form is not built yet: shows the coming-soon dialog. */
    fun comingSoon()

    fun back()
}

/** Exits of feature:settings (V6 35-37). Logout and cancelling the account end the session in the feature itself. */
interface SettingsNav {
    fun openChangePin()

    fun openCancelAccount()

    /** Personal data is read-only here: the way to edit it is the "change data" flow. */
    fun openChangeInfo()

    /** Read the accepted Terms & Conditions / Privacy Notice. */
    fun openTerms()

    fun back()
}

/** Exits of feature:contact (V6 34). Opening the phone dialer or a link goes through [ExternalLinkLauncher]. */
interface ContactNav {
    fun back()
}

/** Exits of feature:payment (V6 30-32). */
interface PayNav {
    /** The Bill Payment QR of one policy's due instalment. */
    fun openQr(policyNo: String)

    /** Payment history on top of Home. */
    fun openHistory()

    fun openHome()

    fun back()
}

/**
 * Number of unread notifications, provided by feature:notification and read by Home and the tab bar,
 * so those never import the notification feature.
 */
fun interface UnreadCountSource {
    fun observe(): Flow<Int>
}
