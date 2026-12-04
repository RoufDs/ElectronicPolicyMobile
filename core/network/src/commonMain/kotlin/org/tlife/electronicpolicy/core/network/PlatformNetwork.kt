package org.tlife.electronicpolicy.core.network

import io.ktor.client.engine.HttpClientEngine

/**
 * OkHttp on Android, Darwin on iOS.
 * TODO: certificate pinning (OkHttp CertificatePinner / Darwin handleChallenge) once API Core provides pins.
 */
internal expect fun createPlatformEngine(): HttpClientEngine

/** "th" or "en" from the device locale; anything else falls back to Thai. */
internal expect fun deviceLanguage(): String
