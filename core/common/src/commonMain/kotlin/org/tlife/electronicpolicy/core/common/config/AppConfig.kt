package org.tlife.electronicpolicy.core.common.config

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Values that differ per build. The AGP 9 KMP library plugin has no BuildConfig, so the platform
 * entry points (androidApp BuildConfig, iOS Platform.isDebugBinary) create this and pass it to Koin.
 */
data class AppConfig(
    val isDebug: Boolean,
    val useMockBackend: Boolean,
    val baseUrl: String,
    /** Shown on Welcome ("เวอร์ชัน x.y.z"); blank hides it. */
    val versionName: String = "",
    /** Auto-lock after the app stays in background this long. TODO: confirm with the security team. */
    val lockAfter: Duration = 5.minutes,
    val connectTimeoutMs: Long = 15_000,
    val requestTimeoutMs: Long = 30_000,
)
