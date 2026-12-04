package org.tlife.electronicpolicy.core.network.mock

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.content.TextContent
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * A route of the in-app fake backend (debug builds only). Features register their own routes in
 * Koin with `bind MockRoute::class`, so core never knows feature URLs.
 */
fun interface MockRoute {
    /** Returns a reply when this route handles [request], or null to let the next route try. */
    suspend fun handle(request: HttpRequestData): MockReply?
}

data class MockReply(val status: HttpStatusCode, val body: String)

/** Builds a MockEngine that dispatches to [routes] with a small artificial latency. */
class MockBackend(
    private val routes: List<MockRoute>,
    private val latency: Duration = DEFAULT_LATENCY,
) {
    fun engine(): HttpClientEngine =
        MockEngine { request ->
            delay(latency)
            val reply =
                routes.firstNotNullOfOrNull { it.handle(request) }
                    ?: MockResponses.failure(HttpStatusCode.NotFound, code = "NOT_FOUND", message = "No mock route")
            respond(
                content = reply.body,
                status = reply.status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }

    private companion object {
        val DEFAULT_LATENCY = 600.milliseconds
    }
}

/** BaseResponse JSON in the exact shape API Core returns. */
object MockResponses {
    fun success(data: JsonElement, status: HttpStatusCode = HttpStatusCode.OK): MockReply =
        MockReply(
            status = status,
            body = envelope(status = "success", data = data, error = JsonNull).toString(),
        )

    fun failure(
        status: HttpStatusCode,
        code: String,
        message: String? = null,
        retryable: Boolean = false,
    ): MockReply {
        val error =
            buildJsonObject {
                put("code", code)
                put("message", message)
                put("retryCount", 0)
                put("retryable", retryable)
            }
        return MockReply(status, envelope(status = "failure", data = JsonNull, error = error).toString())
    }

    private fun envelope(status: String, data: JsonElement, error: JsonElement) =
        buildJsonObject {
            put("code", if (status == "success") "00000" else "00099")
            put("correlationId", randomCorrelationId())
            put("createdAt", Clock.System.now().toString())
            put("status", status)
            put("data", data)
            put("error", error)
        }

    @Suppress("MagicNumber")
    private fun randomCorrelationId(): String {
        val hex = Random.nextBytes(16).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
        return "${hex.take(
            8,
        )}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.takeLast(12)}"
    }
}

/** Decodes a JSON request body sent through ContentNegotiation. */
fun HttpRequestData.jsonBody(): JsonElement? {
    val text =
        when (val content = body) {
            is TextContent -> content.text
            is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
            else -> return null
        }
    return runCatching { Json.parseToJsonElement(text) }.getOrNull()
}
