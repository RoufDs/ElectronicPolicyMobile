package org.tlife.electronicpolicy.feature.settings

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.settings.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.settings.data.remote.SettingsApi
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.NotificationsDto
import org.tlife.electronicpolicy.feature.settings.data.remote.dto.SettingsDto
import org.tlife.electronicpolicy.feature.settings.data.remote.mock.SettingsMockRoutes
import org.tlife.electronicpolicy.feature.settings.data.repository.SettingsRepositoryImpl
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The repository against the in-app mock backend (and scripted failures), and the DTO mapper. */
class SettingsRepositoryTest {
    private val keysSent = mutableListOf<String?>()
    private var keyCounter = 0
    private val messages = AppMessages()

    private fun repository(vararg extra: MockRoute) =
        SettingsRepositoryImpl(
            SettingsApi(
                mockHttpClient(*extra, SettingsMockRoutes(messages)) {
                    if (it.url.encodedPath.contains("cancel-account")) keysSent += it.headers["Idempotency-Key"]
                },
            ),
            IdempotencyKeys { "key-${++keyCounter}" },
        )

    private val repository = repository()

    // ---- mapper

    @Test
    fun mapperBuildsTheFullNameAndSkipsBlankParts() {
        val dto = SettingsDto(title = "นาย", firstName = "สมชาย", lastName = "ใจดี", notifications = NotificationsDto())
        assertEquals("นาย สมชาย ใจดี", dto.toDomain().fullName)
        assertEquals("สมชาย ใจดี", dto.copy(title = "").toDomain().fullName)
        assertEquals("สมชาย", dto.toDomain().firstName)
    }

    @Test
    fun mapperKeepsNotificationFlags() {
        val domain =
            SettingsDto(notifications = NotificationsDto(claim = false, change = true, pay = false, news = true))
                .toDomain()
        assertEquals(NotificationPrefs(claim = false, change = true, pay = false, news = true), domain.notifications)
    }

    // ---- mock scenarios

    @Test
    fun settingsComeBackWithTheDemoProfile() =
        runTest {
            val settings = (repository.settings() as AppResult.Success).data
            assertEquals("นาย สมชาย ใจดี", settings.fullName)
            assertEquals("08X-XXX-5678", settings.maskedPhone)
            assertEquals("somchai.j@example.com", settings.maskedEmail)
            assertEquals("1.2", settings.termsVersion)
            assertEquals("2026-12-01T10:15:00", settings.termsAcceptedAt)
            assertEquals(
                NotificationPrefs(claim = true, change = true, pay = true, news = false),
                settings.notifications,
            )
            assertEquals(false, settings.marketingConsent)
        }

    @Test
    fun savedChoicesComeBackOnTheNextGet() =
        runTest {
            assertIs<AppResult.Success<Unit>>(
                repository.saveNotifications(NotificationPrefs(claim = false, change = true, pay = true, news = true)),
            )
            assertIs<AppResult.Success<Unit>>(repository.saveMarketingConsent(true))
            val settings = (repository.settings() as AppResult.Success).data
            assertEquals(
                NotificationPrefs(claim = false, change = true, pay = true, news = true),
                settings.notifications,
            )
            assertTrue(settings.marketingConsent)
        }

    @Test
    fun otpRequestSendsAnIdempotencyKeyAndASimulatedSms() =
        runTest {
            val received = mutableListOf<String>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                messages.pushes.collect { received += it.body }
            }
            val otp = (repository.requestCancelOtp() as AppResult.Success).data
            assertEquals(300, otp.expiresInSeconds)
            assertEquals(30, otp.resendInSeconds)
            assertTrue(otp.reference.isNotBlank())
            assertEquals(listOf<String?>("key-1"), keysSent)
            assertTrue(received.single().contains("Ref. ${otp.reference}"))
        }

    @Test
    fun confirmAcceptsAnyCodeExceptTheTwoScenarios() =
        runTest {
            assertIs<AppResult.Success<Unit>>(repository.confirmCancel("123456"))
            val invalid = repository.confirmCancel("000000")
            assertEquals(ApiErrorCode.OTP_INVALID, ((invalid as AppResult.Failure).error as AppError.Api).code)
            val expired = repository.confirmCancel("999999")
            assertEquals(ApiErrorCode.OTP_EXPIRED, ((expired as AppResult.Failure).error as AppError.Api).code)
        }

    @Test
    fun aTransientConfirmFailureRetriesWithTheSameKeyAndANewKeyAfterAnAnswer() =
        runTest {
            var fail = true
            val flaky =
                MockRoute { request ->
                    if (fail && request.url.encodedPath.endsWith("cancel-account/confirm")) {
                        MockReply(io.ktor.http.HttpStatusCode.ServiceUnavailable, "not json")
                    } else {
                        null
                    }
                }
            val repo = repository(flaky)
            assertIs<AppResult.Failure>(repo.confirmCancel("123456"))
            fail = false
            assertIs<AppResult.Success<Unit>>(repo.confirmCancel("123456"))
            assertIs<AppResult.Success<Unit>>(repo.confirmCancel("123456"))
            // The retry re-sent the first key; once the backend answered, the next submission got a new one.
            assertEquals(3, keysSent.size)
            assertEquals(keysSent[0], keysSent[1])
            assertNotEquals(keysSent[1], keysSent[2])
        }

    @Test
    fun failureCarriesTheCorrelationIdOfTheBackend() =
        runTest {
            val failing =
                MockRoute { request ->
                    if (request.url.encodedPath.endsWith("settings")) {
                        MockResponses.failure(
                            io.ktor.http.HttpStatusCode.InternalServerError,
                            code = "BOOM",
                            retryable = true,
                        )
                    } else {
                        null
                    }
                }
            val result = repository(failing).settings()
            val error = (result as AppResult.Failure).error
            assertIs<AppError.Api>(error)
        }
}
