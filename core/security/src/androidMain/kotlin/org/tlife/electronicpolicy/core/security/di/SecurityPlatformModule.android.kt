package org.tlife.electronicpolicy.core.security.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.security.biometric.AndroidBiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.AndroidDeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.biometric.BiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.storage.AndroidSecureStorage
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

internal actual fun securityPlatformModule(): Module =
    module {
        single<SecureStorage> { AndroidSecureStorage(context = get(), io = get<DispatcherProvider>().io) }
        single { AndroidBiometricAuthenticator(context = get()) } bind BiometricAuthenticator::class
        single<DeviceSettingsLauncher> { AndroidDeviceSettingsLauncher(context = get()) }
    }
