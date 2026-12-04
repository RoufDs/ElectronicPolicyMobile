package org.tlife.electronicpolicy.core.security.crypto

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CCHmac
import platform.CoreCrypto.kCCHmacAlgSHA256
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

private const val SHA256_BYTES = 32

@OptIn(ExperimentalForeignApi::class)
internal actual fun secureRandomBytes(size: Int): ByteArray {
    val bytes = ByteArray(size)
    if (size == 0) return bytes
    val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
    check(status == errSecSuccess) { "SecRandomCopyBytes failed: $status" }
    return bytes
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun hmacSha256(key: ByteArray): (ByteArray) -> ByteArray = { data ->
    val out = ByteArray(SHA256_BYTES)
    // addressOf(0) is invalid on an empty array, so use a 1-byte buffer and still pass length 0.
    val safeKey = if (key.isEmpty()) ByteArray(1) else key
    val safeData = if (data.isEmpty()) ByteArray(1) else data
    safeKey.usePinned { k ->
        safeData.usePinned { d ->
            out.usePinned { o ->
                CCHmac(
                    kCCHmacAlgSHA256,
                    k.addressOf(0),
                    key.size.convert(),
                    d.addressOf(0),
                    data.size.convert(),
                    o.addressOf(0),
                )
            }
        }
    }
    out
}
