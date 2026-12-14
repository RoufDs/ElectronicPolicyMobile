package org.tlife.electronicpolicy.feature.contact.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.contact.data.remote.dto.CallCenterDto
import org.tlife.electronicpolicy.feature.contact.data.remote.dto.ContactChannelsDto

/** Fake contact backend for debug builds. All values are placeholders (fake number, example.com URLs). */
internal class ContactMockRoutes : MockRoute {
    override suspend fun handle(request: HttpRequestData): MockReply? =
        if (request.method == HttpMethod.Get && request.url.encodedPath.endsWith("/contact/channels")) {
            MockResponses.success(Json.encodeToJsonElement(ContactChannelsDto.serializer(), SEED))
        } else {
            null
        }

    companion object {
        val SEED =
            ContactChannelsDto(
                callCenter = CallCenterDto(phone = "02-000-0000"),
                contactUrl = "https://example.com/contact",
                lineUrl = "https://example.com/line",
                complaintUrl = "https://example.com/complaint",
                regulatorPhone = "1186",
            )
    }
}
