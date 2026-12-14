package org.tlife.electronicpolicy.feature.contact.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.feature.contact.data.remote.dto.ContactChannelsDto

/**
 * Contact API (proposed route, to confirm with API Core; mock only for now). Public data: it is also used before
 * login, so it must work without a token.
 * - GET `contact/channels` -> {callCenter:{phone, hoursText?}, contactUrl, lineUrl, complaintUrl, regulatorPhone}.
 *   Every field is optional; a missing channel is hidden by the app.
 */
internal class ContactApi(private val client: HttpClient) {
    suspend fun channels(): AppResult<ContactChannelsDto> = safeApiCall { client.get(CHANNELS) }

    companion object {
        const val CHANNELS = "contact/channels"
    }
}
