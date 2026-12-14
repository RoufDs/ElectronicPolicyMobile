package org.tlife.electronicpolicy.feature.settings

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.pin.PinStore
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.feature.settings.domain.model.CancelOtp
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import org.tlife.electronicpolicy.feature.settings.domain.model.UserSettings
import org.tlife.electronicpolicy.feature.settings.domain.repository.SettingsRepository
import kotlin.time.Duration.Companion.minutes

/** A signed-in, unlocked session; [wipes] counts how often the per-customer data was cleared (endSession). */
internal class TestSession {
    val tokens = FakeTokenStore(AuthTokens("a", "r", "C-1"))
    val pin = FakePinStore("135790")
    var wipes = 0
        private set

    val manager =
        SessionManager(
            tokens,
            pin,
            BiometricPreference(FakeSecureStorage()),
            UserDataCleaner { wipes++ },
            kotlin.time.Clock.System,
            5.minutes,
        ).also {
            it.markPinSet()
            it.activate()
        }
}

internal val SETTINGS =
    UserSettings(
        firstName = "สมชาย",
        fullName = "นาย สมชาย ใจดี",
        maskedPhone = "08X-XXX-5678",
        maskedEmail = "somchai.j@example.com",
        notifications = NotificationPrefs(claim = true, change = true, pay = true, news = false),
        marketingConsent = false,
        termsVersion = "1.2",
        termsAcceptedAt = "2026-12-01T10:15:00",
    )

internal val NO_INTERNET = AppResult.Failure(AppError.NoInternet)

/** A scripted repository: every call returns the configured result and is recorded. */
internal class FakeSettingsRepository : SettingsRepository {
    var settings: AppResult<UserSettings> = AppResult.Success(SETTINGS)
    var notifications: AppResult<Unit> = AppResult.Success(Unit)
    var marketing: AppResult<Unit> = AppResult.Success(Unit)
    var otp: AppResult<CancelOtp> = AppResult.Success(CancelOtp("R5M8", 300, 30))
    var confirm: AppResult<Unit> = AppResult.Success(Unit)

    val savedNotifications = mutableListOf<NotificationPrefs>()
    val savedMarketing = mutableListOf<Boolean>()
    var otpRequests = 0
    val confirmedCodes = mutableListOf<String>()

    override suspend fun settings() = settings

    override suspend fun saveNotifications(prefs: NotificationPrefs): AppResult<Unit> =
        notifications.also { savedNotifications += prefs }

    override suspend fun saveMarketingConsent(accepted: Boolean): AppResult<Unit> =
        marketing.also { savedMarketing += accepted }

    override suspend fun requestCancelOtp(): AppResult<CancelOtp> = otp.also { otpRequests++ }

    override suspend fun confirmCancel(code: String): AppResult<Unit> = confirm.also { confirmedCodes += code }
}

/** Counts how often a new PIN was written; everything else goes to [delegate]. */
internal class CountingPinStore(private val delegate: PinStore) : PinStore by delegate {
    var saves = 0
        private set

    override suspend fun save(pin: String) {
        saves++
        delegate.save(pin)
    }
}
