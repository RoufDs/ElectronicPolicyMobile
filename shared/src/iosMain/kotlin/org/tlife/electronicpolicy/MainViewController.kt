package org.tlife.electronicpolicy

import androidx.compose.ui.window.ComposeUIViewController
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.ApplicationLifecycle
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher
import org.tlife.electronicpolicy.core.resources.LanguageApplier
import org.tlife.electronicpolicy.di.initKoin
import org.tlife.electronicpolicy.root.RootComponent
import org.tlife.electronicpolicy.root.createRootComponent
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi

/**
 * App-scoped: Koin is started once and the root is created once (ApplicationLifecycle follows
 * UIApplication and must not be created per view controller).
 */
@OptIn(ExperimentalNativeApi::class)
private object IosApp {
    private val isDebug = Platform.isDebugBinary

    val root: RootComponent by lazy {
        initKoin(
            AppConfig(
                isDebug = isDebug,
                useMockBackend = isDebug,
                // TODO: real API Core base URL per environment. Debug builds use the in-app mock backend.
                baseUrl = "https://api.example.invalid/",
                versionName =
                    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "",
            ),
        ) {
            modules(
                module {
                    single<LanguageApplier> { IosLanguageApplier }
                    single<ExternalLinkLauncher> { IosExternalLinkLauncher }
                },
            )
        }
        createRootComponent(DefaultComponentContext(lifecycle = ApplicationLifecycle()))
    }
}

@Suppress("FunctionName") // called from Swift as MainViewControllerKt.MainViewController()
fun MainViewController(): UIViewController = ComposeUIViewController { App(IosApp.root) }
