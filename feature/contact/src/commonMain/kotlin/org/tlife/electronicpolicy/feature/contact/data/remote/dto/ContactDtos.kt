package org.tlife.electronicpolicy.feature.contact.data.remote.dto

import kotlinx.serialization.Serializable

// Proposed shape, pending API Core. Every field may be missing: a channel the backend omits is hidden.

@Serializable
internal data class ContactChannelsDto(
    val callCenter: CallCenterDto? = null,
    val contactUrl: String? = null,
    val lineUrl: String? = null,
    val complaintUrl: String? = null,
    val regulatorPhone: String? = null,
)

@Serializable
internal data class CallCenterDto(val phone: String? = null, val hoursText: String? = null)
