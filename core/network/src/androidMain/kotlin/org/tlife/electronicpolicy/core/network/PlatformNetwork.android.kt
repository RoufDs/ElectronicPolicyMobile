package org.tlife.electronicpolicy.core.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.util.Locale

internal actual fun createPlatformEngine(): HttpClientEngine =
    OkHttp.create {
        config {
            // OkHttp would otherwise silently re-send POSTs on connection failures. Only Ktor's
            // HttpRequestRetry decides retries (idempotent methods only; POSTs use an Idempotency-Key).
            retryOnConnectionFailure(false)
        }
    }

internal actual fun deviceLanguage(): String = if (Locale.getDefault().language == "en") "en" else "th"
