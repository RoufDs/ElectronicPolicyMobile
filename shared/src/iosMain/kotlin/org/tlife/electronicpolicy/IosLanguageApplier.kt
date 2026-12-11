package org.tlife.electronicpolicy

import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.LanguageApplier
import platform.Foundation.NSUserDefaults

/** iOS reads `AppleLanguages` at launch: the choice applies the next time the app starts. */
internal object IosLanguageApplier : LanguageApplier {
    override fun apply(language: AppLanguage) {
        NSUserDefaults.standardUserDefaults.setObject(listOf(language.code), forKey = "AppleLanguages")
    }
}
