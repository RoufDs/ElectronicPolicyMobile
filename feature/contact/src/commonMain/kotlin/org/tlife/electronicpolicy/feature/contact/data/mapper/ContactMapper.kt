package org.tlife.electronicpolicy.feature.contact.data.mapper

import org.tlife.electronicpolicy.feature.contact.data.remote.dto.CallCenterDto
import org.tlife.electronicpolicy.feature.contact.data.remote.dto.ContactChannelsDto
import org.tlife.electronicpolicy.feature.contact.domain.model.ContactChannels
import org.tlife.electronicpolicy.feature.contact.domain.model.PhoneChannel

private const val HTTPS_PREFIX = "https://"
private val PHONE_CHARS = Regex("[0-9+*#()\\-\\s.]+")

internal fun ContactChannelsDto.toDomain() =
    ContactChannels(
        callCenter = callCenter?.toPhoneChannel(),
        contactUrl = contactUrl.safeHttpsUrl(),
        lineUrl = lineUrl.safeHttpsUrl(),
        complaintUrl = complaintUrl.safeHttpsUrl(),
        regulatorPhone = regulatorPhone.toPhoneChannel(hoursText = null),
    )

private fun CallCenterDto.toPhoneChannel() = phone.toPhoneChannel(hoursText?.trim()?.takeIf { it.isNotEmpty() })

/**
 * Only `https:` links may be opened: anything else (javascript:, intent:, file:, http:, a custom scheme) is dropped,
 * so a bad backend value cannot open an arbitrary URI.
 */
internal fun String?.safeHttpsUrl(): String? {
    val url = this?.trim() ?: return null
    val valid =
        url.length > HTTPS_PREFIX.length &&
            url.startsWith(HTTPS_PREFIX, ignoreCase = true) &&
            url.none { it.isWhitespace() || it.isISOControl() }
    return url.takeIf { valid }
}

/**
 * Accepts a plain number ("02-000-0000", "1186") or a `tel:` URI; any other scheme or stray character drops the
 * channel. The dialled URI keeps digits, `+`, `*` and `#` only.
 */
internal fun String?.toPhoneChannel(hoursText: String? = null): PhoneChannel? {
    val raw = this?.trim().orEmpty()
    val number = if (raw.startsWith("tel:", ignoreCase = true)) raw.substring("tel:".length).trim() else raw
    if (number.isEmpty() || !PHONE_CHARS.matches(number)) return null
    val dial = number.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
    if (dial.none { it.isDigit() }) return null
    return PhoneChannel(display = number, uri = "tel:$dial", hoursText = hoursText)
}
