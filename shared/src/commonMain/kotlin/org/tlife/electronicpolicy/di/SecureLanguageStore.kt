package org.tlife.electronicpolicy.di

import org.tlife.electronicpolicy.core.resources.LanguageStore
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

/** Keeps the chosen UI language in [SecureStorage] (key `app.language`). */
internal class SecureLanguageStore(private val storage: SecureStorage) : LanguageStore {
    override suspend fun load(): String? = storage.get(KEY)

    override suspend fun save(code: String) = storage.put(KEY, code)

    private companion object {
        const val KEY = "app.language"
    }
}
