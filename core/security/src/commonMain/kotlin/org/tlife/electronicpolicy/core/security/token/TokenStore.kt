package org.tlife.electronicpolicy.core.security.token

import org.tlife.electronicpolicy.core.security.storage.SecureKeys
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

/** [customerId] is the owner of the tokens: the key part of every per-customer cache. Empty = unknown. */
data class AuthTokens(val accessToken: String, val refreshToken: String, val customerId: String = "") {
    override fun toString(): String = "AuthTokens(****)"
}

/** Access/refresh tokens, kept only in [SecureStorage]. */
interface TokenStore {
    suspend fun load(): AuthTokens?

    suspend fun save(tokens: AuthTokens)

    suspend fun clear()
}

class DefaultTokenStore(private val storage: SecureStorage) : TokenStore {
    override suspend fun load(): AuthTokens? {
        val access = storage.get(SecureKeys.ACCESS_TOKEN) ?: return null
        val refresh = storage.get(SecureKeys.REFRESH_TOKEN) ?: return null
        return AuthTokens(access, refresh, storage.get(SecureKeys.CUSTOMER_ID).orEmpty())
    }

    override suspend fun save(tokens: AuthTokens) {
        storage.put(SecureKeys.ACCESS_TOKEN, tokens.accessToken)
        storage.put(SecureKeys.REFRESH_TOKEN, tokens.refreshToken)
        storage.put(SecureKeys.CUSTOMER_ID, tokens.customerId)
    }

    override suspend fun clear() {
        storage.remove(SecureKeys.ACCESS_TOKEN)
        storage.remove(SecureKeys.REFRESH_TOKEN)
        storage.remove(SecureKeys.CUSTOMER_ID)
    }
}
