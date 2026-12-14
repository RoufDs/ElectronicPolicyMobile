package org.tlife.electronicpolicy

import com.arkivanov.mvikotlin.core.store.StoreFactory
import io.ktor.client.HttpClient
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.database.DatabaseProvider
import org.tlife.electronicpolicy.core.database.SqlDriverFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWork
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.security.biometric.BiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.pin.PinStore
import org.tlife.electronicpolicy.core.security.storage.SecureStorage
import org.tlife.electronicpolicy.core.security.token.TokenStore
import org.tlife.electronicpolicy.core.testing.FakeBiometricAuthenticator
import org.tlife.electronicpolicy.core.testing.FakeDeviceSettingsLauncher
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.di.appModules
import org.tlife.electronicpolicy.feature.auth.presentation.AuthComponentFactory
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponentFactory
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every dependency RootComponent and the features need resolves from the real module list. */
class AppGraphTest {
    private val config = AppConfig(isDebug = true, useMockBackend = true, baseUrl = "https://api.example.invalid/")

    // Platform services (Keystore, BiometricPrompt, SQLCipher driver, main dispatcher) replaced by
    // fakes on the JVM host, where no Android Context exists.
    private val platformFakes =
        module {
            single<DispatcherProvider> { TestDispatcherProvider() }
            single<SecureStorage> { FakeSecureStorage() }
            single<BiometricAuthenticator> { FakeBiometricAuthenticator() }
            single<DeviceSettingsLauncher> { FakeDeviceSettingsLauncher() }
            single<ExternalLinkLauncher> { ExternalLinkLauncher {} }
            single<SqlDriverFactory> { UnopenedDriverFactory }
        }

    @Test
    fun graphResolves() {
        val app =
            koinApplication {
                allowOverride(true)
                modules(appModules(config) + platformFakes)
            }
        try {
            val koin = app.koin
            koin.get<SessionManager>()
            koin.get<TokenStore>()
            koin.get<PinStore>()
            koin.get<DatabaseProvider>()
            koin.get<UnitOfWork>()
            koin.get<StoreFactory>()
            koin.get<HttpClient>()
            koin.get<AuthComponentFactory>()
            koin.get<ConsentComponentFactory>()
            assertTrue(koin.getAll<MockRoute>().isNotEmpty(), "feature mock routes are registered")
        } finally {
            app.close()
        }
    }
}
