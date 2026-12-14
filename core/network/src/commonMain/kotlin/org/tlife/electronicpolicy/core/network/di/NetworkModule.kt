package org.tlife.electronicpolicy.core.network.di

import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.log.AppLogger
import org.tlife.electronicpolicy.core.network.BlobUploader
import org.tlife.electronicpolicy.core.network.HttpClientFactory
import org.tlife.electronicpolicy.core.network.KtorBlobUploader
import org.tlife.electronicpolicy.core.network.LanguageProvider
import org.tlife.electronicpolicy.core.network.NetworkDiagnostics
import org.tlife.electronicpolicy.core.network.createPlatformEngine
import org.tlife.electronicpolicy.core.network.deviceLanguage
import org.tlife.electronicpolicy.core.network.mock.MockBackend
import org.tlife.electronicpolicy.core.network.mock.MockRoute

/**
 * Needs AppConfig, AppLogger, TokenStore and a SessionExpiryListener (bound in :shared).
 * With AppConfig.useMockBackend the client talks to the in-app MockBackend built from every
 * MockRoute registered by the features.
 */
val networkModule: Module =
    module {
        single<LanguageProvider> { LanguageProvider { deviceLanguage() } }
        // Uploads to pre-signed storage URLs: its own client, never carrying the access token.
        single<BlobUploader> {
            val config = get<AppConfig>()
            val engine =
                if (config.useMockBackend) {
                    MockBackend(
                        routes = getAll<MockRoute>(),
                    ).engine()
                } else {
                    createPlatformEngine()
                }
            KtorBlobUploader(engine = engine, timeoutMs = config.requestTimeoutMs)
        }
        single<HttpClient> {
            val config = get<AppConfig>()
            val logger = get<AppLogger>()
            NetworkDiagnostics.logger = logger
            val engine =
                if (config.useMockBackend) {
                    MockBackend(routes = getAll<MockRoute>()).engine()
                } else {
                    createPlatformEngine()
                }
            HttpClientFactory(
                config = config,
                engine = engine,
                tokens = get(),
                language = get(),
                sessionExpiry = get(),
                logger = logger,
            ).create()
        }
    }
