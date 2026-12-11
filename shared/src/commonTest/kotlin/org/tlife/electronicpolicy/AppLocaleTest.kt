package org.tlife.electronicpolicy

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.AppLocale
import org.tlife.electronicpolicy.core.resources.LanguageApplier
import org.tlife.electronicpolicy.core.resources.LanguageStore
import kotlin.test.Test
import kotlin.test.assertEquals

class AppLocaleTest {
    private class Store(var code: String? = null) : LanguageStore {
        override suspend fun load() = code

        override suspend fun save(code: String) {
            this.code = code
        }
    }

    @Test
    fun startsWithTheDeviceLanguageWhenNothingIsSaved() =
        runTest {
            val locale = AppLocale(Store(), initial = AppLanguage.English)
            locale.restore()
            assertEquals(AppLanguage.English, locale.language.value)
        }

    @Test
    fun savedChoiceWinsOverTheDeviceLanguage() =
        runTest {
            val locale = AppLocale(Store("th"), initial = AppLanguage.English)
            locale.restore()
            assertEquals(AppLanguage.Thai, locale.language.value)
        }

    @Test
    fun selectingStoresAndAppliesTheLanguageOnce() =
        runTest {
            val store = Store()
            val applied = mutableListOf<AppLanguage>()
            val locale = AppLocale(store, AppLanguage.Thai, LanguageApplier { applied += it })
            locale.select(AppLanguage.English)
            locale.select(AppLanguage.English)
            assertEquals("en", store.code)
            assertEquals(listOf(AppLanguage.English), applied)
        }
}
