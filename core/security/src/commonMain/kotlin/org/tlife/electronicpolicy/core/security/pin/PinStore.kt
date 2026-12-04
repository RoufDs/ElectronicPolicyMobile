package org.tlife.electronicpolicy.core.security.pin

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.security.storage.SecureKeys
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

/** PIN hash persistence. Hashing runs on [cpu] because PBKDF2 is deliberately slow. */
interface PinStore {
    suspend fun isSet(): Boolean

    suspend fun save(pin: String)

    suspend fun verify(pin: String): Boolean

    suspend fun clear()
}

class DefaultPinStore(
    private val storage: SecureStorage,
    private val hasher: PinHasher,
    private val cpu: CoroutineDispatcher,
) : PinStore {
    override suspend fun isSet(): Boolean = storage.get(SecureKeys.PIN_HASH) != null

    override suspend fun save(pin: String) {
        val encoded = withContext(cpu) { hasher.hash(pin).encode() }
        storage.put(SecureKeys.PIN_HASH, encoded)
    }

    override suspend fun verify(pin: String): Boolean {
        val stored = storage.get(SecureKeys.PIN_HASH)?.let(PinHash::decode) ?: return false
        return withContext(cpu) { hasher.verify(pin, stored) }
    }

    override suspend fun clear() = storage.remove(SecureKeys.PIN_HASH)
}
