package org.tlife.electronicpolicy.core.resources

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The two UI languages. Thai is the default (resources without a qualifier); English lives in `values-en`. */
enum class AppLanguage(val code: String) {
    Thai("th"),
    English("en"),
    ;

    companion object {
        fun fromCode(code: String?): AppLanguage? = entries.firstOrNull { it.code == code }
    }
}

/** Where the chosen language survives a restart (SecureStorage in the app, a fake in tests). */
interface LanguageStore {
    suspend fun load(): String?

    suspend fun save(code: String)
}

/**
 * Makes the platform show strings in the chosen language. Compose Resources has no public way to override the
 * language per composition, so each platform does it its own way: Android switches the activity's locale and
 * recreates it (state survives through Decompose); iOS stores `AppleLanguages`, which applies on the next launch.
 */
fun interface LanguageApplier {
    fun apply(language: AppLanguage)
}

/**
 * The in-app language choice, independent of the phone's language. [initial] is the device language until the
 * saved choice is [restore]d at launch.
 */
class AppLocale(
    private val store: LanguageStore,
    initial: AppLanguage = AppLanguage.Thai,
    private val applier: LanguageApplier = LanguageApplier {},
) {
    private val mutable = MutableStateFlow(initial)
    val language: StateFlow<AppLanguage> = mutable.asStateFlow()

    suspend fun restore() {
        AppLanguage.fromCode(store.load())?.let { mutable.value = it }
    }

    suspend fun select(language: AppLanguage) {
        if (language == mutable.value) return
        mutable.value = language
        store.save(language.code)
        applier.apply(language)
    }
}
