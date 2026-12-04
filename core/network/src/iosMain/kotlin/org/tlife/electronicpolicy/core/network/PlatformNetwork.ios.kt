package org.tlife.electronicpolicy.core.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

internal actual fun createPlatformEngine(): HttpClientEngine = Darwin.create()

internal actual fun deviceLanguage(): String {
    val preferred = NSLocale.preferredLanguages.firstOrNull() as? String
    return if (preferred?.startsWith("en") == true) "en" else "th"
}
