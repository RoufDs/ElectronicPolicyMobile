package org.tlife.electronicpolicy.feature.auth.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

/** Which identity document the customer registers with (V6 Register). */
enum class DocumentType { CitizenId, Passport }

/** Digits / letters only. Never logged unmasked. */
data class CustomerIdentity(
    val documentType: DocumentType,
    val documentNo: String,
    val birthDate: BirthDate,
    val mobile: String,
) {
    override fun toString(): String = "CustomerIdentity(****)"
}

/** An OTP challenge. Kept in memory only (never in navigation config or saved state). */
data class OtpSession(
    val reference: String,
    val maskedPhone: String,
    val validFor: Duration,
    val expiresAt: Instant,
    val resendAvailableAt: Instant,
)

/** Already-localized texts for the system biometric prompt. */
data class BiometricPromptContent(val title: String, val subtitle: String, val cancel: String)
