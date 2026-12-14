package org.tlife.electronicpolicy.feature.settings.data.mapper

import org.tlife.electronicpolicy.feature.settings.data.remote.dto.CancelOtpDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.NotificationsDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.SettingsDto
import org.tlife.electronicpolicy.feature.settings.domain.model.CancelOtp
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import org.tlife.electronicpolicy.feature.settings.domain.model.UserSettings

internal fun NotificationsDto.toDomain() = NotificationPrefs(claim, change, pay, news)

internal fun NotificationPrefs.toDto() = NotificationsDto(claim, change, pay, news)

internal fun SettingsDto.toDomain() =
    UserSettings(
        firstName = firstName,
        fullName = listOf(title, firstName, lastName).filter { it.isNotBlank() }.joinToString(" "),
        maskedPhone = maskedPhone,
        maskedEmail = maskedEmail,
        notifications = notifications.toDomain(),
        marketingConsent = marketingConsent,
        termsVersion = termsVersion,
        termsAcceptedAt = termsAcceptedAt,
    )

internal fun CancelOtpDto.toDomain() = CancelOtp(refCode, expiresInSeconds, resendInSeconds)
