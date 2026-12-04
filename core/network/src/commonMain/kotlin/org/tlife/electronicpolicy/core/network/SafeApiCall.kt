package org.tlife.electronicpolicy.core.network

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.HttpStatusCode
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.error.correlationId
import org.tlife.electronicpolicy.core.common.log.AppLogger
import org.tlife.electronicpolicy.core.common.log.NoOpLogger
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.network.response.ApiErrorDto
import org.tlife.electronicpolicy.core.network.response.BaseResponse
import org.tlife.electronicpolicy.core.network.response.ResponseStatus
import kotlin.coroutines.cancellation.CancellationException

/**
 * Calls an API Core endpoint and unwraps [BaseResponse.data] into [AppResult].
 * Callers state only the type of `data`: `safeApiCall<CustomerDto> { client.get("customers/me") }`.
 * Repositories and above never see HttpResponse or BaseResponse.
 *
 * ThrowsCount is suppressed: every throw is a CancellationException rethrow (cooperative cancellation).
 */
@Suppress("TooGenericExceptionCaught", "SwallowedException", "ReturnCount", "ThrowsCount")
suspend inline fun <reified T> safeApiCall(crossinline call: suspend () -> HttpResponse): AppResult<T> {
    val response =
        try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (e: AppException) {
            // Raised by the token refresh when it failed without ending the session.
            return reportFailure(e.error, path = null)
        } catch (e: IOException) {
            return reportFailure(if (e.isTimeout) AppError.Timeout else AppError.NoInternet, path = null)
        }

    val path = response.request.url.encodedPath
    val text =
        try {
            response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return reportFailure(AppError.NoInternet, path)
        }

    if (response.status == HttpStatusCode.Unauthorized) {
        return reportFailure(AppError.Unauthorized, path, envelopeHeader(text)?.correlationId)
    }

    // API Core may send a failure body with 200 or with 4xx/5xx, so always read BaseResponse.
    val body =
        try {
            NetworkJson.decodeFromString<BaseResponse<T>>(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keep the envelope's correlationId when only `data` does not match the DTO.
            val header = envelopeHeader(text)
            val error =
                AppError.Server(
                    code = header?.code ?: "HTTP_${response.status.value}",
                    message = null,
                    correlationId = header?.correlationId,
                )
            return reportFailure(error, path)
        }

    return when (val result = body.toAppResult()) {
        is AppResult.Success -> result
        is AppResult.Failure -> reportFailure(result.error, path)
    }
}

/** For endpoints whose success has no data (data = null is not an error there). */
suspend inline fun safeApiCallNoData(crossinline call: suspend () -> HttpResponse): AppResult<Unit> =
    when (val result = safeApiCall<JsonElement>(call)) {
        is AppResult.Success -> AppResult.Success(Unit)
        is AppResult.Failure -> if (result.error is AppError.EmptyData) AppResult.Success(Unit) else result
    }

fun <T> BaseResponse<T>.toAppResult(): AppResult<T> {
    val payload = data
    return when {
        status == ResponseStatus.SUCCESS && payload != null -> AppResult.Success(payload)
        status == ResponseStatus.SUCCESS -> AppResult.Failure(AppError.EmptyData(correlationId))
        else -> AppResult.Failure(error.toAppError(fallbackCode = code, correlationId = correlationId))
    }
}

fun ApiErrorDto?.toAppError(fallbackCode: String, correlationId: String): AppError =
    when (this?.code) {
        null -> AppError.Server(code = fallbackCode, message = null, correlationId = correlationId)
        ApiErrorCode.ATTEMPT_EXCEED -> AppError.AttemptExceeded(message, correlationId)
        else -> AppError.Api(code, message, retryable, retryCount, correlationId)
    }

/** Just the envelope fields needed to trace a response whose `data` could not be decoded. */
@Serializable
@PublishedApi
internal data class EnvelopeHeader(val code: String? = null, val correlationId: String? = null)

@PublishedApi
internal fun envelopeHeader(text: String): EnvelopeHeader? =
    runCatching { NetworkJson.decodeFromString<EnvelopeHeader>(text) }.getOrNull()

/** Where safeApiCall reports failures; set once by the network Koin module. */
object NetworkDiagnostics {
    var logger: AppLogger = NoOpLogger
}

/** Logs every failure with its correlationId (CLAUDE.md network rule), then returns it. */
@PublishedApi
internal fun reportFailure(
    error: AppError,
    path: String?,
    correlationId: String? = error.correlationId,
): AppResult.Failure {
    NetworkDiagnostics.logger.w(
        "Api",
        "Request failed path=${path ?: "-"} error=${error.kind()} correlationId=${correlationId ?: "-"}",
    )
    return AppResult.Failure(error)
}

private fun AppError.kind(): String =
    when (this) {
        is AppError.Api -> "Api($code)"
        is AppError.Server -> "Server($code)"
        else -> this::class.simpleName ?: "AppError"
    }

/** Ktor's timeout exceptions are IOExceptions too: tell them apart from "no connection". */
@PublishedApi
internal val IOException.isTimeout: Boolean
    get() = this is HttpRequestTimeoutException || this is ConnectTimeoutException || this is SocketTimeoutException
