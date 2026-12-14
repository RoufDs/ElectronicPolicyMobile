package org.tlife.electronicpolicy.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import kotlin.coroutines.cancellation.CancellationException

/**
 * Uploads a file straight to a pre-signed storage URL (Azure Blob SAS). The URL belongs to another host than
 * API Core and already carries its own signature, so this client has no bearer token and no default base URL:
 * the customer's access token must never be sent to the storage account.
 */
interface BlobUploader {
    suspend fun put(url: String, bytes: ByteArray, mimeType: String): AppResult<Unit>
}

class KtorBlobUploader(engine: HttpClientEngine, timeoutMs: Long) : BlobUploader {
    private val client =
        HttpClient(engine) {
            expectSuccess = false
            install(HttpTimeout) {
                connectTimeoutMillis = timeoutMs
                requestTimeoutMillis = timeoutMs
                socketTimeoutMillis = timeoutMs
            }
        }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    override suspend fun put(url: String, bytes: ByteArray, mimeType: String): AppResult<Unit> =
        try {
            val response =
                client.put(url) {
                    header(BLOB_TYPE_HEADER, BLOCK_BLOB)
                    contentType(ContentType.parse(mimeType))
                    setBody(bytes)
                }
            if (response.status.isSuccess()) {
                AppResult.Success(Unit)
            } else {
                AppResult.Failure(
                    AppError.Server(code = "HTTP_${response.status.value}", message = null, correlationId = null),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpRequestTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (e: ConnectTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (e: SocketTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (e: IOException) {
            AppResult.Failure(AppError.NoInternet)
        }

    private companion object {
        const val BLOB_TYPE_HEADER = "x-ms-blob-type"
        const val BLOCK_BLOB = "BlockBlob"
    }
}
