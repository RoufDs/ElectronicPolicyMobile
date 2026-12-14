package org.tlife.electronicpolicy.feature.contact

import org.tlife.electronicpolicy.feature.contact.data.mapper.safeHttpsUrl
import org.tlife.electronicpolicy.feature.contact.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.contact.data.mapper.toPhoneChannel
import org.tlife.electronicpolicy.feature.contact.data.remote.dto.CallCenterDto
import org.tlife.electronicpolicy.feature.contact.data.remote.dto.ContactChannelsDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContactMapperTest {
    @Test
    fun httpsIsAllowed() {
        assertEquals("https://example.com/a?b=1", "  https://example.com/a?b=1 ".safeHttpsUrl())
    }

    @Test
    fun otherSchemesAreDropped() {
        listOf(
            "javascript:alert(1)",
            "intent://scan/#Intent;scheme=zxing;end",
            "file:///etc/passwd",
            "http://example.com",
            "tel:1186",
            "line://ti/p/@abc",
            "https://",
            "https://exa mple.com",
            "",
            null,
        ).forEach { assertNull(it.safeHttpsUrl(), "should drop $it") }
    }

    @Test
    fun phoneNumbersBecomeTelUris() {
        val call = "02-000-0000".toPhoneChannel()
        assertEquals("02-000-0000", call?.display)
        assertEquals("tel:020000000", call?.uri)
        assertEquals("tel:1186", "1186".toPhoneChannel()?.uri)
        assertEquals("tel:+6620000000", "tel:+66 2 000 0000".toPhoneChannel()?.uri)
    }

    @Test
    fun badPhonesAreDropped() {
        listOf("javascript:alert(1)", "intent:1186", "file:1186", "abc", "--", "", "  ", null)
            .forEach { assertNull(it.toPhoneChannel(), "should drop $it") }
    }

    @Test
    fun missingChannelsAreHidden() {
        val channels =
            ContactChannelsDto(
                callCenter = CallCenterDto(phone = "1xxx", hoursText = " "),
                contactUrl = "javascript:alert(1)",
                lineUrl = "https://example.com/line",
                complaintUrl = null,
                regulatorPhone = "1186",
            ).toDomain()
        assertNull(channels.callCenter)
        assertNull(channels.contactUrl)
        assertEquals("https://example.com/line", channels.lineUrl)
        assertNull(channels.complaintUrl)
        assertEquals("tel:1186", channels.regulatorPhone?.uri)
        assertTrue(ContactChannelsDto().toDomain().isEmpty)
    }

    @Test
    fun hoursTextIsKeptTrimmed() {
        val channels = ContactChannelsDto(callCenter = CallCenterDto("02-000-0000", " 24 ชม. ")).toDomain()
        assertEquals("24 ชม.", channels.callCenter?.hoursText)
    }
}
