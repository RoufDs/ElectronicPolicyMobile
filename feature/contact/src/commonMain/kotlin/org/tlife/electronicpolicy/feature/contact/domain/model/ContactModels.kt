package org.tlife.electronicpolicy.feature.contact.domain.model

/** A phone channel: [display] is what the customer sees, [uri] is a validated `tel:` URI. */
internal data class PhoneChannel(val display: String, val uri: String, val hoursText: String? = null)

/** Contact channels from Back Office. A channel the backend omitted (or sent with a disallowed value) is null. */
internal data class ContactChannels(
    val callCenter: PhoneChannel? = null,
    /** Validated `https:` URLs. */
    val contactUrl: String? = null,
    val lineUrl: String? = null,
    val complaintUrl: String? = null,
    val regulatorPhone: PhoneChannel? = null,
) {
    val isEmpty: Boolean
        get() = callCenter == null && contactUrl == null && lineUrl == null && complaintUrl == null
}
