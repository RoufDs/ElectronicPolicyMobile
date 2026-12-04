package org.tlife.electronicpolicy.core.security.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Values are encrypted with a non-exportable AES-256-GCM key in AndroidKeyStore and stored as
 * Base64(iv + ciphertext) in a private SharedPreferences file (excluded from backup in the manifest).
 * EncryptedSharedPreferences is deprecated, so the platform APIs are used directly.
 * If the key is invalidated or the data cannot be decrypted, everything is wiped (fail closed).
 */
internal class AndroidSecureStorage(
    context: Context,
    private val io: CoroutineDispatcher,
) : SecureStorage {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    // Fail closed: data that can no longer be decrypted (key invalidated, tampered) is wiped, not reported.
    @Suppress("SwallowedException")
    override suspend fun get(key: String): String? =
        locked {
            val stored = prefs.getString(key, null) ?: return@locked null
            try {
                decrypt(stored)
            } catch (e: GeneralSecurityException) {
                wipe()
                null
            } catch (e: IllegalArgumentException) {
                wipe()
                null
            }
        }

    override suspend fun put(key: String, value: String) =
        locked {
            prefs.edit().putString(key, encrypt(value)).commit()
            Unit
        }

    override suspend fun remove(key: String) =
        locked {
            prefs.edit().remove(key).commit()
            Unit
        }

    override suspend fun clear() = locked { wipe() }

    private suspend fun <T> locked(block: () -> T): T = withContext(io) { mutex.withLock { block() } }

    private fun wipe() {
        prefs.edit().clear().commit()
        runCatching { keyStore().deleteEntry(KEY_ALIAS) }
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val payload = cipher.iv + cipher.doFinal(plain.encodeToByteArray())
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = payload.copyOfRange(0, IV_BYTES)
        val cipher =
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
            }
        return cipher.doFinal(payload, IV_BYTES, payload.size - IV_BYTES).decodeToString()
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun secretKey(): SecretKey {
        (keyStore().getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply {
                init(
                    KeyGenParameterSpec
                        .Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(KEY_BITS)
                        .build(),
                )
            }.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "secure_store"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "org.tlife.electronicpolicy.secure_store"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val KEY_BITS = 256
    }
}
