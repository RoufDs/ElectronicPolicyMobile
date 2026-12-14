package org.tlife.electronicpolicy.feature.settings.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.settings.data.remote.SettingsApi
import org.tlife.electronicpolicy.feature.settings.data.remote.mock.SettingsMockRoutes
import org.tlife.electronicpolicy.feature.settings.data.repository.SecurityRepositoryImpl
import org.tlife.electronicpolicy.feature.settings.data.repository.SettingsRepositoryImpl
import org.tlife.electronicpolicy.feature.settings.domain.repository.SecurityRepository
import org.tlife.electronicpolicy.feature.settings.domain.repository.SettingsRepository
import org.tlife.electronicpolicy.feature.settings.domain.usecase.ConfirmCancelUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.DisableBiometricUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.GetBiometricStateUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.GetSettingsUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.OpenBiometricSettingsUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.RequestCancelOtpUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SaveMarketingConsentUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SaveNotificationsUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SavePinUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.VerifyPinUseCase
import org.tlife.electronicpolicy.feature.settings.presentation.DefaultSettingsComponentFactory
import org.tlife.electronicpolicy.feature.settings.presentation.SettingsComponentFactory
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountStoreFactory
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinStoreFactory
import org.tlife.electronicpolicy.feature.settings.presentation.common.ResourceBiometricPromptProvider
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsStoreFactory
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsUseCases
import kotlin.time.Clock

/**
 * Needs StoreFactory, DispatcherProvider, HttpClient, SessionManager, PinStore, BiometricAuthenticator,
 * BiometricPreference, DeviceSettingsLauncher, AppLocale, AppConfig and AppMessages from the graph.
 */
val settingsModule: Module =
    module {
        single { SettingsApi(client = get()) }
        single<SettingsRepository> { SettingsRepositoryImpl(api = get()) }
        single<SecurityRepository> {
            SecurityRepositoryImpl(
                authenticator = get(),
                preference = get(),
                launcher = get(),
                pinStore = get(),
            )
        }
        // Only used when AppConfig.useMockBackend.
        single { SettingsMockRoutes(messages = get()) } bind MockRoute::class

        factory { GetSettingsUseCase(get<SettingsRepository>(), get<DispatcherProvider>().io) }
        factory { SaveNotificationsUseCase(get<SettingsRepository>(), get<DispatcherProvider>().io) }
        factory { SaveMarketingConsentUseCase(get<SettingsRepository>(), get<DispatcherProvider>().io) }
        factory { RequestCancelOtpUseCase(get<SettingsRepository>(), get<DispatcherProvider>().io) }
        factory { ConfirmCancelUseCase(get<SettingsRepository>(), get<DispatcherProvider>().io) }
        factory { GetBiometricStateUseCase(get<SecurityRepository>(), get<DispatcherProvider>().io) }
        factory { EnableBiometricUseCase(get<SecurityRepository>(), get<DispatcherProvider>().main) }
        factory { DisableBiometricUseCase(get<SecurityRepository>(), get<DispatcherProvider>().io) }
        factory { OpenBiometricSettingsUseCase(get<SecurityRepository>(), get<DispatcherProvider>().main) }
        factory { VerifyPinUseCase(get<SecurityRepository>(), get<DispatcherProvider>().io) }
        factory { SavePinUseCase(get<SecurityRepository>(), get<DispatcherProvider>().io) }

        single<SettingsComponentFactory> {
            val main = get<DispatcherProvider>().main
            val config = get<AppConfig>()
            DefaultSettingsComponentFactory(
                settings =
                    SettingsStoreFactory(
                        storeFactory = get(),
                        session = get(),
                        mainContext = main,
                        useCases =
                            SettingsUseCases(
                                getSettings = get(),
                                saveNotifications = get(),
                                saveMarketing = get(),
                                getBiometricState = get(),
                                enableBiometric = get(),
                                disableBiometric = get(),
                                openBiometricSettings = get(),
                            ),
                        promptProvider = ResourceBiometricPromptProvider,
                    ),
                changePin = ChangePinStoreFactory(get(), get(), main, get(), get()),
                cancelAccount = CancelAccountStoreFactory(get(), get(), main, Clock.System, get(), get()),
                locale = get(),
                messages = get(),
                versionName = config.versionName,
                isDemo = config.useMockBackend,
            )
        }
    }
