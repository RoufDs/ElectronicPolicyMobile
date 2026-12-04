package org.tlife.electronicpolicy.core.security

import org.tlife.electronicpolicy.core.security.crypto.pbkdf2HmacSha256
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals

/** Cross-checks the HMAC-based PBKDF2 against the JDK's PBKDF2WithHmacSHA256 on the host JVM. */
class Pbkdf2JdkOracleTest {
    @Test
    fun matchesJdkImplementation() {
        val random = Random(42)
        repeat(5) { round ->
            val pin = (0 until 6).joinToString("") { random.nextInt(10).toString() }
            val salt = random.nextBytes(16)
            val iterations = 1_000 + round * 250
            val jdk =
                SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(PBEKeySpec(pin.toCharArray(), salt, iterations, 256))
                    .encoded
            assertContentEquals(jdk, pbkdf2HmacSha256(pin.encodeToByteArray(), salt, iterations, 32))
        }
    }
}
