package org.tlife.electronicpolicy.feature.contact

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.contact.data.remote.ContactApi
import org.tlife.electronicpolicy.feature.contact.data.remote.mock.ContactMockRoutes
import org.tlife.electronicpolicy.feature.contact.data.repository.ContactRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ContactRepositoryTest {
    @Test
    fun mockBackendGivesAllFourChannels() =
        runTest {
            val repo = ContactRepositoryImpl(ContactApi(mockHttpClient(ContactMockRoutes())))
            val channels = (repo.channels() as AppResult.Success).data
            assertEquals("tel:020000000", channels.callCenter?.uri)
            assertEquals("https://example.com/contact", channels.contactUrl)
            assertEquals("https://example.com/line", channels.lineUrl)
            assertEquals("https://example.com/complaint", channels.complaintUrl)
            assertEquals("tel:1186", channels.regulatorPhone?.uri)
        }

    @Test
    fun backendErrorsBecomeFailures() =
        runTest {
            val failing =
                object : MockRoute {
                    override suspend fun handle(request: io.ktor.client.request.HttpRequestData): MockReply =
                        MockResponses.failure(
                            HttpStatusCode.InternalServerError,
                            code = "SERVER_ERROR",
                            retryable = true,
                        )
                }
            val repo = ContactRepositoryImpl(ContactApi(mockHttpClient(failing)))
            assertIs<AppResult.Failure>(repo.channels())
        }
}
