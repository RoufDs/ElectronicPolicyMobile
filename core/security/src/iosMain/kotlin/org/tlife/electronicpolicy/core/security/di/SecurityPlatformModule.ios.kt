package org.tlife.electronicpolicy.core.security.di

import org.koin.core.module.Module
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.security.biometric.BiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.biometric.IosBiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.IosDeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.storage.IosKeychainStorage
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

internal actual fun securityPlatformModule(): Module =
    module {
        single<SecureStorage> {
            IosKeychainStorage(service = "org.tlife.electronicpolicy.secure", io = get<DispatcherProvider>().io)
        }
        single<BiometricAuthenticator> { IosBiometricAuthenticator() }
        single<DeviceSettingsLauncher> { IosDeviceSettingsLauncher() }
    }
