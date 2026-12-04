package org.tlife.electronicpolicy.core.network.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Envelope every API Core endpoint returns; only [data] changes per endpoint. */
@Serializable
data class BaseResponse<T>(
    val code: String,
    val correlationId: String,
    /** ISO-8601 with micro-seconds, e.g. 2026-10-28T08:41:33.274544Z. Used as "ข้อมูล ณ ..." for cached data. */
    val createdAt: Instant,
    val status: ResponseStatus = ResponseStatus.UNKNOWN,
    val data: T? = null,
    val error: ApiErrorDto? = null,
)

@Serializable
enum class ResponseStatus {
    @SerialName("success")
    SUCCESS,

    @SerialName("failure")
    FAILURE,

    /** Unknown value (coerceInputValues) -> treated as failure. */
    UNKNOWN,
}

@Serializable
data class ApiErrorDto(
    val code: String,
    val message: String? = null,
    val retryCount: Int = 0,
    val retryable: Boolean = false,
)
