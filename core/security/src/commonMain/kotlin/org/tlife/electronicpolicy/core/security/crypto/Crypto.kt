package org.tlife.electronicpolicy.core.security.crypto

/** Cryptographically secure random bytes (SecureRandom / SecRandomCopyBytes). */
internal expect fun secureRandomBytes(size: Int): ByteArray

/** Returns an HMAC-SHA256 function keyed with [key] (key setup happens once). */
internal expect fun hmacSha256(key: ByteArray): (ByteArray) -> ByteArray

private const val HMAC_SHA256_LENGTH = 32
private const val BYTE_MASK = 0xFF

/**
 * PBKDF2-HMAC-SHA256 (RFC 8018). Implemented on top of HMAC because Android below API 26 has no
 * PBKDF2WithHmacSHA256 (minSdk is 24).
 */
internal fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, keyLength: Int): ByteArray {
    require(iterations > 0) { "iterations must be > 0" }
    require(keyLength > 0) { "keyLength must be > 0" }
    val prf = hmacSha256(password)
    val blocks = (keyLength + HMAC_SHA256_LENGTH - 1) / HMAC_SHA256_LENGTH
    val output = ByteArray(blocks * HMAC_SHA256_LENGTH)
    for (blockIndex in 1..blocks) {
        var u = prf(salt + blockIndex.toBigEndianBytes())
        val t = u.copyOf()
        repeat(iterations - 1) {
            u = prf(u)
            for (j in t.indices) t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
        }
        t.copyInto(output, destinationOffset = (blockIndex - 1) * HMAC_SHA256_LENGTH)
    }
    return output.copyOf(keyLength)
}

/** Compares in time independent of where the first difference is. */
internal fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
    if (a.size != b.size) return false
    var diff = 0
    for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
    return diff == 0
}

@Suppress("MagicNumber")
private fun Int.toBigEndianBytes(): ByteArray =
    byteArrayOf(
        (this ushr 24).toByte(),
        (this ushr 16).toByte(),
        (this ushr 8).toByte(),
        this.toByte(),
    )

private const val HEX = "0123456789abcdef"
private const val HEX_RADIX = 16
private const val NIBBLE_BITS = 4
private const val NIBBLE_MASK = 0x0F

internal fun ByteArray.toHex(): String =
    buildString(size * 2) {
        for (b in this@toHex) {
            val v = b.toInt() and BYTE_MASK
            append(HEX[v ushr NIBBLE_BITS])
            append(HEX[v and NIBBLE_MASK])
        }
    }

internal fun String.hexToBytes(): ByteArray {
    require(length % 2 == 0) { "hex length must be even" }
    return ByteArray(length / 2) { i -> substring(i * 2, i * 2 + 2).toInt(HEX_RADIX).toByte() }
}
