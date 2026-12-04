package org.tlife.electronicpolicy.core.security

import org.tlife.electronicpolicy.core.security.crypto.pbkdf2HmacSha256
import org.tlife.electronicpolicy.core.security.crypto.toHex
import org.tlife.electronicpolicy.core.security.pin.PinHash
import org.tlife.electronicpolicy.core.security.pin.PinHasher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PinHasherTest {
    @Test
    fun pbkdf2MatchesRfc7914Vector() {
        // RFC 7914 section 11: PBKDF2-HMAC-SHA256 (P="passwd", S="salt", c=1, dkLen=64)
        val expected =
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc" +
                "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783"
        val actual = pbkdf2HmacSha256("passwd".encodeToByteArray(), "salt".encodeToByteArray(), 1, 64)
        assertEquals(expected, actual.toHex())
    }

    @Test
    fun verifyAcceptsSamePinAndRejectsOther() {
        val hasher = PinHasher(iterations = 1_000)
        val hash = hasher.hash("482913")
        assertTrue(hasher.verify("482913", hash))
        assertFalse(hasher.verify("482914", hash))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val hasher = PinHasher(iterations = 1_000)
        val decoded = assertNotNull(PinHash.decode(hasher.hash("135790").encode()))
        assertTrue(hasher.verify("135790", decoded))
    }

    @Test
    fun saltMakesHashesDifferent() {
        val hasher = PinHasher(iterations = 1_000)
        assertFalse(hasher.hash("111222").encode() == hasher.hash("111222").encode())
    }
}
