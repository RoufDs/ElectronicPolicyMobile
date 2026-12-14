package org.tlife.electronicpolicy.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.log.AppLogger
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.security.token.TokenStore

/**
 * Called when the backend rejects the refresh token: the whole session ends (tokens, PIN,
 * biometric flag and per-customer data are cleared) and the user has to register again.
 */
fun interface SessionExpiryListener {
    suspend fun onSessionExpired()
}

/** Device language sent as Accept-Language (th / en). */
fun interface LanguageProvider {
    fun current(): String
}

val NetworkJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = true
    }

class HttpClientFactory(
    private val config: AppConfig,
    private val engine: HttpClientEngine,
    private val tokens: TokenStore,
    private val language: LanguageProvider,
    private val sessionExpiry: SessionExpiryListener,
    private val logger: AppLogger,
) {
    fun create(): HttpClient =
        HttpClient(engine) {
            expectSuccess = false // safeApiCall maps status + BaseResponse itself

            install(ContentNegotiation) { json(NetworkJson) }

            install(HttpTimeout) {
                connectTimeoutMillis = config.connectTimeoutMs
                requestTimeoutMillis = config.requestTimeoutMs
                socketTimeoutMillis = config.requestTimeoutMs
            }

            // Retry idempotent requests only, never timeouts. Business retries follow AppError.Api.retryable;
            // POSTs are never retried automatically (they carry an Idempotency-Key instead).
            install(HttpRequestRetry) {
                retryIf(maxRetries = MAX_RETRIES) { request, response ->
                    request.method in IDEMPOTENT && response.status.value >= SERVER_ERROR
                }
                retryOnExceptionIf(maxRetries = MAX_RETRIES) { request, cause ->
                    request.method in IDEMPOTENT && cause is IOException && cause !is HttpRequestTimeoutException
                }
                exponentialDelay()
            }

            installBearerAuth()
            if (config.isDebug) installDebugLogging()

            defaultRequest {
                url(config.baseUrl)
                header(HttpHeaders.AcceptLanguage, language.current())
            }
        }

    private fun HttpClientConfig<*>.installBearerAuth() {
        install(Auth) {
            bearer {
                loadTokens { tokens.load()?.let { BearerTokens(it.accessToken, it.refreshToken) } }
                refreshTokens {
                    val refresh = oldTokens?.refreshToken ?: return@refreshTokens null
                    val result =
                        safeApiCall<TokenPairDto> {
                            client.post(REFRESH_PATH) {
                                markAsRefreshTokenRequest()
                                contentType(ContentType.Application.Json)
                                setBody(RefreshRequestDto(refresh))
                            }
                        }
                    when (result) {
                        is AppResult.Success -> {
                            val renewed =
                                AuthTokens(
                                    result.data.accessToken,
                                    result.data.refreshToken,
                                    tokens.load()?.customerId.orEmpty(),
                                )
                            tokens.save(renewed)
                            BearerTokens(renewed.accessToken, renewed.refreshToken)
                        }

                        is AppResult.Failure -> {
                            // Offline, timeout, busy, rate-limited...: the refresh token may still be valid.
                            // Keep it and fail only the original call (safeApiCall unwraps AppException).
                            if (!result.error.rejectsRefreshToken) throw AppException(result.error)
                            // The backend rejected the refresh token: the whole session ends.
                            sessionExpiry.onSessionExpired()
                            null
                        }
                    }
                }
                // Read tokens from SecureStorage on every request, so tokens cleared at session end are
                // never re-sent from an in-memory cache.
                cacheTokens = false
                // Onboarding endpoints are called before any token exists.
                sendWithoutRequest { request -> PUBLIC_PATHS.none { request.url.encodedPath.endsWith(it) } }
            }
        }
    }

    private fun HttpClientConfig<*>.installDebugLogging() {
        install(Logging) {
            logger =
                object : Logger {
                    override fun log(message: String) = this@HttpClientFactory.logger.d("HTTP", message)
                }
            level = LogLevel.HEADERS // never BODY: bodies carry citizen id, phone, OTP and tokens
            sanitizeHeader { name ->
                name.equals(HttpHeaders.Authorization, ignoreCase = true) ||
                    name.equals(HttpHeaders.Cookie, ignoreCase = true) ||
                    name.equals(HttpHeaders.SetCookie, ignoreCase = true)
            }
        }
    }

    internal companion object {
        const val MAX_RETRIES = 2
        const val SERVER_ERROR = 500
        const val REFRESH_PATH = "auth/token/refresh"
        val IDEMPOTENT = setOf(HttpMethod.Get, HttpMethod.Head, HttpMethod.Options)
        val PUBLIC_PATHS = listOf("/customers/verify", "/auth/otp/verify", "/auth/otp/resend", "/$REFRESH_PATH")
    }
}

@Serializable
internal data class RefreshRequestDto(val refreshToken: String)

@Serializable
internal data class TokenPairDto(val accessToken: String, val refreshToken: String)

/**
 * Header that lets the backend drop duplicate POSTs (POSTs are never auto-retried). Get the key from
 * [IdempotencyKeys] so a manual retry of the same submission re-sends the same key.
 */
fun io.ktor.client.request.HttpRequestBuilder.idempotencyKey(key: String) {
    header("Idempotency-Key", key)
}

/** Random 128-bit key, one per user action. Not a secret, so kotlin.random is enough. */
@Suppress("MagicNumber")
fun newIdempotencyKey(): String =
    kotlin.random.Random
        .nextBytes(16)
        .joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

/**
 * Only an explicit answer ends the session on refresh: 401, or a business error the backend marks as
 * final (retryable = false). Retryable business errors, 429, 5xx and network failures keep the tokens.
 */
private val AppError.rejectsRefreshToken: Boolean
    get() = this is AppError.Unauthorized || (this is AppError.Api && !retryable)
