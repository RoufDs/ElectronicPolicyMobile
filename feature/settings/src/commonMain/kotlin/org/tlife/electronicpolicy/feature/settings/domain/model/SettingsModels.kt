package org.tlife.electronicpolicy.feature.settings.domain.model

import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability

/** The four notification kinds the customer may switch. Security alerts are always on and are not stored here. */
internal data class NotificationPrefs(
    val claim: Boolean = true,
    val change: Boolean = true,
    val pay: Boolean = true,
    val news: Boolean = false,
)

internal enum class NotificationKind { Claim, Change, Pay, News }

internal fun NotificationPrefs.with(kind: NotificationKind, on: Boolean): NotificationPrefs =
    when (kind) {
        NotificationKind.Claim -> copy(claim = on)
        NotificationKind.Change -> copy(change = on)
        NotificationKind.Pay -> copy(pay = on)
        NotificationKind.News -> copy(news = on)
    }

/** Profile (already masked by the backend), preferences and the accepted terms of the signed-in customer. */
internal data class UserSettings(
    val firstName: String,
    val fullName: String,
    val maskedPhone: String,
    val maskedEmail: String,
    val notifications: NotificationPrefs,
    val marketingConsent: Boolean,
    val termsVersion: String,
    /** ISO date-time the terms were accepted. */
    val termsAcceptedAt: String,
)

/** What the device offers and what the customer chose. Not an authentication factor (see BiometricPreference). */
internal data class BiometricState(val availability: BiometricAvailability, val enabled: Boolean) {
    /** The row is hidden when the device has no biometric feature at all. */
    val visible: Boolean get() = availability != BiometricAvailability.Unavailable

    /** On only while the choice is stored and the device can still use it (the face may have been removed). */
    val switchOn: Boolean get() = enabled && availability == BiometricAvailability.Available
}

/** A one-time code sent to confirm cancelling the account. */
internal data class CancelOtp(
    val reference: String,
    val expiresInSeconds: Int,
    val resendInSeconds: Int,
)
