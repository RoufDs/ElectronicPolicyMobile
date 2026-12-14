package org.tlife.electronicpolicy.feature.contact

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.feature.contact.domain.model.ContactChannels
import org.tlife.electronicpolicy.feature.contact.domain.model.PhoneChannel
import org.tlife.electronicpolicy.feature.contact.domain.repository.ContactRepository
import kotlin.time.Duration.Companion.minutes

/** No tokens: the screen is also used before login. */
internal fun testSession() =
    SessionManager(
        FakeTokenStore(),
        FakePinStore(),
        BiometricPreference(FakeSecureStorage()),
        UserDataCleaner {},
        kotlin.time.Clock.System,
        5.minutes,
    )

internal val CHANNELS =
    ContactChannels(
        callCenter = PhoneChannel("02-000-0000", "tel:020000000", "08:30-17:30"),
        contactUrl = "https://example.com/contact",
        lineUrl = "https://example.com/line",
        complaintUrl = "https://example.com/complaint",
        regulatorPhone = PhoneChannel("1186", "tel:1186"),
    )

internal class FakeContactRepository : ContactRepository {
    var result: AppResult<ContactChannels> = AppResult.Success(CHANNELS)
    var calls = 0

    override suspend fun channels(): AppResult<ContactChannels> = result.also { calls++ }
}

internal class RecordingLauncher : ExternalLinkLauncher {
    val urls = mutableListOf<String>()

    override fun open(url: String) {
        urls += url
    }
}

internal val NO_INTERNET = AppResult.Failure(AppError.NoInternet)
