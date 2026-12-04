package org.tlife.electronicpolicy.core.security.pin

import org.tlife.electronicpolicy.core.security.crypto.constantTimeEquals
import org.tlife.electronicpolicy.core.security.crypto.hexToBytes
import org.tlife.electronicpolicy.core.security.crypto.pbkdf2HmacSha256
import org.tlife.electronicpolicy.core.security.crypto.secureRandomBytes
import org.tlife.electronicpolicy.core.security.crypto.toHex

/** Hashes PINs with PBKDF2-HMAC-SHA256 + a random salt. Only the hash is ever stored. */
class PinHasher(private val iterations: Int = DEFAULT_ITERATIONS) {
    fun hash(pin: String): PinHash {
        val salt = secureRandomBytes(SALT_BYTES)
        return PinHash(salt = salt, hash = derive(pin, salt, iterations), iterations = iterations)
    }

    fun verify(pin: String, stored: PinHash): Boolean =
        constantTimeEquals(derive(pin, stored.salt, stored.iterations), stored.hash)

    private fun derive(pin: String, salt: ByteArray, rounds: Int): ByteArray =
        pbkdf2HmacSha256(pin.encodeToByteArray(), salt, rounds, KEY_BYTES)

    companion object {
        const val DEFAULT_ITERATIONS = 100_000
        private const val SALT_BYTES = 16
        private const val KEY_BYTES = 32
    }
}

/** Stored as `v1:<iterations>:<saltHex>:<hashHex>`. */
class PinHash(val salt: ByteArray, val hash: ByteArray, val iterations: Int) {
    fun encode(): String = "$VERSION:$iterations:${salt.toHex()}:${hash.toHex()}"

    override fun toString(): String = "PinHash(****)"

    companion object {
        private const val VERSION = "v1"
        private const val PARTS = 4
        private const val ROUNDS_INDEX = 1
        private const val SALT_INDEX = 2
        private const val HASH_INDEX = 3

        fun decode(value: String): PinHash? {
            val parts = value.split(':')
            if (parts.size != PARTS || parts[0] != VERSION) return null
            val rounds = parts[ROUNDS_INDEX].toIntOrNull() ?: return null
            return runCatching {
                PinHash(parts[SALT_INDEX].hexToBytes(), parts[HASH_INDEX].hexToBytes(), rounds)
            }.getOrNull()
        }
    }
}
