package org.tlife.electronicpolicy.core.security.storage

/**
 * The only place tokens, PIN hashes and keys may be stored.
 * Android: AES-256-GCM key in AndroidKeyStore + private SharedPreferences.
 * iOS: Keychain (kSecAttrAccessibleWhenUnlockedThisDeviceOnly).
 */
interface SecureStorage {
    suspend fun get(key: String): String?

    suspend fun put(key: String, value: String)

    suspend fun remove(key: String)

    suspend fun clear()
}

object SecureKeys {
    const val ACCESS_TOKEN = "auth.access_token"
    const val REFRESH_TOKEN = "auth.refresh_token"
    const val CUSTOMER_ID = "auth.customer_id"
    const val PIN_HASH = "auth.pin_hash"
    const val BIOMETRIC_ENABLED = "auth.biometric_enabled"
    const val DB_PASSPHRASE = "db.passphrase"
}
