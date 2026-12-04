package org.tlife.electronicpolicy.core.security.db

import org.tlife.electronicpolicy.core.security.crypto.secureRandomBytes
import org.tlife.electronicpolicy.core.security.crypto.toHex
import org.tlife.electronicpolicy.core.security.storage.SecureKeys
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

/** [isNew] = generated just now, so it cannot decrypt any database file left from before. */
class DatabaseKey(val passphrase: String, val isNew: Boolean) {
    override fun toString(): String = "DatabaseKey(****, isNew=$isNew)"
}

/**
 * SQLCipher passphrase: 32 random bytes generated on first launch, kept only in [SecureStorage].
 * Never derived from the PIN (a PIN change would force a rekey) and never shipped in the binary.
 */
class DatabaseKeyProvider(private val storage: SecureStorage) {
    suspend fun getOrCreate(): DatabaseKey {
        storage.get(SecureKeys.DB_PASSPHRASE)?.let { return DatabaseKey(it, isNew = false) }
        return rotate()
    }

    /** Replaces the passphrase, e.g. after the old database had to be deleted. */
    suspend fun rotate(): DatabaseKey {
        val passphrase = secureRandomBytes(KEY_BYTES).toHex()
        storage.put(SecureKeys.DB_PASSPHRASE, passphrase)
        return DatabaseKey(passphrase, isNew = true)
    }

    private companion object {
        const val KEY_BYTES = 32
    }
}
