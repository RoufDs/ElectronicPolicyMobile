package org.tlife.electronicpolicy.feature.notification.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.idempotencyKey
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.core.network.safeApiCallNoData
import org.tlife.electronicpolicy.feature.notification.data.remote.dto.NoticeListDto

/** POSTs are never retried automatically; each carries an Idempotency-Key. */
internal class NotificationApi(private val client: HttpClient) {
    suspend fun list(): AppResult<NoticeListDto> = safeApiCall { client.get(LIST) }

    suspend fun markRead(id: Long, idempotencyKey: String): AppResult<Unit> =
        safeApiCallNoData { client.post("$LIST/$id/read") { idempotencyKey(idempotencyKey) } }

    suspend fun markAllRead(idempotencyKey: String): AppResult<Unit> =
        safeApiCallNoData { client.post(READ_ALL) { idempotencyKey(idempotencyKey) } }

    companion object {
        // Proposed routes, to confirm with API Core.
        const val LIST = "notifications"
        const val READ_ALL = "notifications/read-all"
    }
}
