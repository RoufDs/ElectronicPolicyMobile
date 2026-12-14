package org.tlife.electronicpolicy.di

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.dispatcher.DefaultDispatcherProvider
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.common.log.AppLogger
import org.tlife.electronicpolicy.core.common.log.PlatformLogger
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.database.di.databaseModule
import org.tlife.electronicpolicy.core.featureflag.FeatureFlagProvider
import org.tlife.electronicpolicy.core.featureflag.StaticFeatureFlagProvider
import org.tlife.electronicpolicy.core.lifecycle.di.lifecycleModule
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.media.di.mediaModule
import org.tlife.electronicpolicy.core.mvi.di.mviModule
import org.tlife.electronicpolicy.core.network.LanguageProvider
import org.tlife.electronicpolicy.core.network.SessionExpiryListener
import org.tlife.electronicpolicy.core.network.di.networkModule
import org.tlife.electronicpolicy.core.network.systemLanguageCode
import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.AppLocale
import org.tlife.electronicpolicy.core.resources.LanguageApplier
import org.tlife.electronicpolicy.core.resources.LanguageStore
import org.tlife.electronicpolicy.core.security.di.securityModule
import org.tlife.electronicpolicy.feature.auth.di.authModule
import org.tlife.electronicpolicy.feature.change.di.changeModule
import org.tlife.electronicpolicy.feature.claim.di.claimModule
import org.tlife.electronicpolicy.feature.consent.di.consentModule
import org.tlife.electronicpolicy.feature.contact.di.contactModule
import org.tlife.electronicpolicy.feature.home.di.homeModule
import org.tlife.electronicpolicy.feature.notification.di.notificationModule
import org.tlife.electronicpolicy.feature.payment.di.paymentModule
import org.tlife.electronicpolicy.feature.policy.di.policyModule
import org.tlife.electronicpolicy.feature.settings.di.settingsModule
import org.tlife.electronicpolicy.main.MainDependencies

/** The single place where every core and feature module is assembled (the "composeApp" role). */
fun appModules(config: AppConfig): List<Module> =
    listOf(
        module {
            single { config }
            single<DispatcherProvider> { DefaultDispatcherProvider }
            single<AppLogger> { PlatformLogger(debugEnabled = config.isDebug) }
            single<FeatureFlagProvider> { StaticFeatureFlagProvider() }
            single { AppMessages() }
            single {
                MainDependencies(
                    home = get(),
                    policy = get(),
                    notification = get(),
                    unreadCount = get(),
                    claim = get(),
                    change = get(),
                    payment = get(),
                    settings = get(),
                    contact = get(),
                    terms = get(),
                )
            }
            single<LanguageStore> { SecureLanguageStore(storage = get()) }
            single {
                AppLocale(
                    store = get(),
                    initial = AppLanguage.fromCode(systemLanguageCode()) ?: AppLanguage.Thai,
                    // Bound by the platform entry points (Android recreates the activity, iOS stores AppleLanguages).
                    applier = getOrNull<LanguageApplier>() ?: LanguageApplier {},
                )
            }
            // The API language follows the in-app choice, not only the phone's.
            single<LanguageProvider> { LanguageProvider { get<AppLocale>().language.value.code } }
            // A rejected refresh token ends the session; RootComponent then routes back to registration.
            single<SessionExpiryListener> { SessionExpiryListener { get<SessionManager>().endSession() } }
        },
        securityModule,
        databaseModule,
        lifecycleModule,
        networkModule,
        mviModule,
        consentModule,
        authModule,
        homeModule,
        policyModule,
        notificationModule,
        mediaModule,
        claimModule,
        changeModule,
        paymentModule,
        settingsModule,
        contactModule,
    )

/** Called exactly once per process: Application.onCreate on Android, app scope on iOS. */
fun initKoin(config: AppConfig, platformDeclaration: KoinAppDeclaration = {}): KoinApplication =
    startKoin {
        platformDeclaration()
        modules(appModules(config))
    }
