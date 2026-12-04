package org.tlife.electronicpolicy.core.testing

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import org.tlife.electronicpolicy.core.network.NetworkJson
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockRoute

/** An HttpClient configured like production (JSON, no expectSuccess) answering through [routes]. */
fun mockHttpClient(vararg routes: MockRoute, onRequest: (HttpRequestData) -> Unit = {}): HttpClient =
    HttpClient(
        MockEngine { request ->
            onRequest(request)
            val reply: MockReply =
                routes.firstNotNullOfOrNull { it.handle(request) }
                    ?: error("No mock route for ${request.method.value} ${request.url.encodedPath}")
            respond(
                reply.body,
                reply.status,
                headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        },
    ) {
        expectSuccess = false
        install(ContentNegotiation) { json(NetworkJson) }
    }
