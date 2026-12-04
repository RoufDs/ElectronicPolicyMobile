package org.tlife.electronicpolicy.core.security.di

import org.koin.core.module.Module
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.db.DatabaseKeyProvider
import org.tlife.electronicpolicy.core.security.pin.DefaultPinStore
import org.tlife.electronicpolicy.core.security.pin.PinHasher
import org.tlife.electronicpolicy.core.security.pin.PinStore
import org.tlife.electronicpolicy.core.security.token.DefaultTokenStore
import org.tlife.electronicpolicy.core.security.token.TokenStore

/** Requires a [DispatcherProvider] and the platform module ([securityPlatformModule]). */
val securityModule: Module =
    module {
        includes(securityPlatformModule())
        single { PinHasher() }
        single<PinStore> { DefaultPinStore(storage = get(), hasher = get(), cpu = get<DispatcherProvider>().default) }
        single<TokenStore> { DefaultTokenStore(storage = get()) }
        single { DatabaseKeyProvider(storage = get()) }
        single { BiometricPreference(storage = get()) }
    }

/** Binds SecureStorage and BiometricAuthenticator for the current platform. */
internal expect fun securityPlatformModule(): Module
