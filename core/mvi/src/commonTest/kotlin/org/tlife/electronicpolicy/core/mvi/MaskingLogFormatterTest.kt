package org.tlife.electronicpolicy.core.mvi

import com.arkivanov.mvikotlin.core.store.StoreEventType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MaskingLogFormatterTest {
    private data class RegisterState(val citizenId: String, val phone: String)

    private data class EnterDigit(val digit: Int)

    private data class ChangeMobile(val value: String)

    private fun log(eventType: StoreEventType, value: Any): String =
        assertNotNull(MaskingLogFormatter().format(storeName = "Store", eventType = eventType, value = value))

    @Test
    fun personalDigitsNeverReachTheLog() {
        val line = log(StoreEventType.STATE, RegisterState(citizenId = "1101700203450", phone = "0891235678"))
        assertFalse(line.contains("1101700203450"))
        assertFalse(line.contains("0891235678"))
        assertTrue(line.contains("citizenId="))
    }

    @Test
    fun pinTypedDigitByDigitCannotBeRebuilt() {
        val lines = "482913".map { log(StoreEventType.INTENT, EnterDigit(it - '0')) }
        lines.forEach { line -> assertFalse(line.any(Char::isDigit), line) }
    }

    @Test
    fun formattedNumbersAreFullyMasked() {
        val line = log(StoreEventType.INTENT, ChangeMobile("089-123-5678"))
        assertFalse(line.any(Char::isDigit), line)
    }
}
