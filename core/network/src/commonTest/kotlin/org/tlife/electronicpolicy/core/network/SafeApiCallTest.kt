package org.tlife.electronicpolicy.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SafeApiCallTest {
    @Serializable
    data class CustomerDto(val name: String)

    private fun client(status: HttpStatusCode = HttpStatusCode.OK, body: String) =
        HttpClient(
            MockEngine {
                respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            },
        ) {
            expectSuccess = false
            install(ContentNegotiation) { json(NetworkJson) }
        }

    private fun envelope(status: String, data: String = "null", error: String = "null") =
        """{"code":"00099","correlationId":"c3623b7c","createdAt":"2026-10-28T08:41:33.274544Z",""" +
            """"status":"$status","data":$data,"error":$error}"""

    @Test
    fun successWithDataIsSuccess() =
        runTest {
            val client = client(body = envelope("success", data = """{"name":"A"}"""))
            assertEquals(AppResult.Success(CustomerDto("A")), safeApiCall<CustomerDto> { client.get("x") })
        }

    @Test
    fun successWithoutDataIsEmptyData() =
        runTest {
            val client = client(body = envelope("success"))
            assertEquals(
                AppResult.Failure(AppError.EmptyData("c3623b7c")),
                safeApiCall<CustomerDto> { client.get("x") },
            )
        }

    @Test
    fun noDataEndpointTreatsNullDataAsSuccess() =
        runTest {
            val client = client(body = envelope("success"))
            assertEquals(AppResult.Success(Unit), safeApiCallNoData { client.get("x") })
        }

    @Test
    fun attemptExceededIsMapped() =
        runTest {
            val error =
                """{"code":"ATTEMP_EXCEED","message":"Request exceed the limitation",""" +
                    """"retryCount":0,"retryable":false}"""
            val client = client(HttpStatusCode.TooManyRequests, envelope("failure", error = error))
            val result = safeApiCall<CustomerDto> { client.get("x") }
            assertEquals(
                AppResult.Failure(AppError.AttemptExceeded("Request exceed the limitation", "c3623b7c")),
                result,
            )
        }

    @Test
    fun otherBusinessErrorKeepsRetryable() =
        runTest {
            val error = """{"code":"OTP_INVALID","retryCount":1,"retryable":true}"""
            val client = client(body = envelope("failure", error = error))
            val failure = assertIs<AppResult.Failure>(safeApiCall<CustomerDto> { client.get("x") })
            assertEquals(AppError.Api("OTP_INVALID", null, true, 1, "c3623b7c"), failure.error)
        }

    @Test
    fun unknownStatusIsTreatedAsFailure() =
        runTest {
            val client = client(body = envelope("weird"))
            val failure = assertIs<AppResult.Failure>(safeApiCall<CustomerDto> { client.get("x") })
            assertEquals(AppError.Server("00099", null, "c3623b7c"), failure.error)
        }

    @Test
    fun unauthorizedStatusIsUnauthorized() =
        runTest {
            val client = client(HttpStatusCode.Unauthorized, body = "")
            assertEquals(AppResult.Failure(AppError.Unauthorized), safeApiCall<CustomerDto> { client.get("x") })
        }

    @Test
    fun nonEnvelopeBodyIsServerError() =
        runTest {
            val client = client(HttpStatusCode.BadGateway, body = "<html>")
            val failure = assertIs<AppResult.Failure>(safeApiCall<CustomerDto> { client.get("x") })
            assertEquals(AppError.Server("HTTP_502", null, null), failure.error)
        }

    @Test
    fun undecodableDataKeepsTheCorrelationId() =
        runTest {
            val client = client(body = envelope("success", data = """{"unexpected":true}"""))
            val failure = assertIs<AppResult.Failure>(safeApiCall<CustomerDto> { client.get("x") })
            assertEquals(AppError.Server("00099", null, "c3623b7c"), failure.error)
        }

    @Test
    fun ioExceptionIsNoInternet() =
        runTest {
            val result = safeApiCall<CustomerDto> { throw IOException("offline") }
            assertEquals(AppResult.Failure(AppError.NoInternet), result)
        }
}
