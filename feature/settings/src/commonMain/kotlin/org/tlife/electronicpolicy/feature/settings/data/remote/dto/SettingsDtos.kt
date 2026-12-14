package org.tlife.electronicpolicy.feature.settings.data.remote.dto

import kotlinx.serialization.Serializable

// Proposed shapes, pending API Core. Values that may be missing have defaults so a newer backend cannot break parsing.

@Serializable
internal data class NotificationsDto(
    val claim: Boolean = true,
    val change: Boolean = true,
    val pay: Boolean = true,
    val news: Boolean = false,
)

@Serializable
internal data class SettingsDto(
    val title: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val maskedPhone: String = "",
    val maskedEmail: String = "",
    val notifications: NotificationsDto = NotificationsDto(),
    val marketingConsent: Boolean = false,
    val termsVersion: String = "",
    val termsAcceptedAt: String = "",
)

@Serializable
internal data class MarketingConsentRequestDto(val accepted: Boolean)

@Serializable
internal data class CancelOtpDto(
    val refCode: String = "",
    val expiresInSeconds: Int = 0,
    val resendInSeconds: Int = 0,
)

@Serializable
internal data class CancelConfirmRequestDto(val code: String)
