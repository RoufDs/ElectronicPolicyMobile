package org.tlife.electronicpolicy.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.log.NoOpLogger
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.security.token.TokenStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What the refresh answer does to the session: only an explicit rejection may end it. */
class TokenRefreshTest {
    @Serializable
    data class PolicyDto(val name: String)

    private class InMemoryTokens(var tokens: AuthTokens?) : TokenStore {
        override suspend fun load(): AuthTokens? = tokens

        override suspend fun save(tokens: AuthTokens) {
            this.tokens = tokens
        }

        override suspend fun clear() {
            tokens = null
        }
    }

    private val expired = AuthTokens("old-access", "refresh-1")
    private val tokens = InMemoryTokens(expired)
    private var sessionEnded = 0

    /** `policies` accepts only the renewed access token; [refreshReply] answers the refresh call. */
    private fun client(refreshReply: MockReply) =
        HttpClientFactory(
            config = AppConfig(isDebug = false, useMockBackend = false, baseUrl = "https://api.test/"),
            engine =
                MockEngine { request ->
                    val reply =
                        when {
                            request.url.encodedPath.endsWith(HttpClientFactory.REFRESH_PATH) -> {
                                refreshReply
                            }

                            request.headers[HttpHeaders.Authorization] == "Bearer new-access" -> {
                                MockResponses.success(buildJsonObject { put("name", "A") })
                            }

                            else -> {
                                MockReply(HttpStatusCode.Unauthorized, "")
                            }
                        }
                    respond(
                        reply.body,
                        reply.status,
                        headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                },
            tokens = tokens,
            language = { "th" },
            sessionExpiry = SessionExpiryListener { sessionEnded++ },
            logger = NoOpLogger,
        ).create()

    private suspend fun callPolicies(refreshReply: MockReply): AppResult<PolicyDto> {
        val client = client(refreshReply)
        return safeApiCall<PolicyDto> { client.get("policies") }
    }

    @Test
    fun renewedTokensAreSavedAndTheCallSucceeds() =
        runTest {
            val renewed =
                MockResponses.success(
                    buildJsonObject {
                        put("accessToken", "new-access")
                        put("refreshToken", "refresh-2")
                    },
                )
            assertEquals(AppResult.Success(PolicyDto("A")), callPolicies(renewed))
            assertEquals(AuthTokens("new-access", "refresh-2"), tokens.tokens)
            assertEquals(0, sessionEnded)
        }

    @Test
    fun retryableBusinessErrorKeepsTheSession() =
        runTest {
            val busy = MockResponses.failure(HttpStatusCode.ServiceUnavailable, code = "SYSTEM_BUSY", retryable = true)
            val failure = assertIs<AppResult.Failure>(callPolicies(busy))
            val error = assertIs<AppError.Api>(failure.error)
            assertTrue(error.retryable)
            assertEquals(0, sessionEnded)
            assertEquals(expired, tokens.tokens)
        }

    @Test
    fun networkFailureDuringRefreshKeepsTheSession() =
        runTest {
            val gatewayDown = MockReply(HttpStatusCode.BadGateway, "<html>bad gateway</html>")
            val failure = assertIs<AppResult.Failure>(callPolicies(gatewayDown))
            assertIs<AppError.Server>(failure.error)
            assertEquals(0, sessionEnded)
            assertEquals(expired, tokens.tokens)
        }

    @Test
    fun rejectedRefreshTokenEndsTheSession() =
        runTest {
            val failure = assertIs<AppResult.Failure>(callPolicies(MockReply(HttpStatusCode.Unauthorized, "")))
            assertIs<AppError.Unauthorized>(failure.error)
            assertEquals(1, sessionEnded)
        }

    @Test
    fun finalBusinessErrorEndsTheSession() =
        runTest {
            val revoked = MockResponses.failure(HttpStatusCode.BadRequest, code = "TOKEN_REVOKED", retryable = false)
            callPolicies(revoked)
            assertEquals(1, sessionEnded)
        }
}
