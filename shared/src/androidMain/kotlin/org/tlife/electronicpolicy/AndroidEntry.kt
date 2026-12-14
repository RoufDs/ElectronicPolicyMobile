package org.tlife.electronicpolicy

import android.app.Application
import androidx.activity.ComponentActivity
import com.arkivanov.decompose.defaultComponentContext
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.media.AndroidFilePicker
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher
import org.tlife.electronicpolicy.core.resources.LanguageApplier
import org.tlife.electronicpolicy.core.security.biometric.AndroidBiometricAuthenticator
import org.tlife.electronicpolicy.di.initKoin
import org.tlife.electronicpolicy.root.RootComponent
import org.tlife.electronicpolicy.root.createRootComponent

/** Call once from Application.onCreate. */
fun Application.startTLife(config: AppConfig) {
    initKoin(config) {
        androidContext(this@startTLife)
        modules(
            module {
                single<ExternalLinkLauncher> { AndroidExternalLinkLauncher(this@startTLife) }
                single<LanguageApplier> {
                    AndroidLanguageApplier(this@startTLife).also { registerActivityLifecycleCallbacks(it) }
                }
            },
        )
    }
}

/**
 * Call once from Activity.onCreate, before setContent: registers the biometric and file-picker result launchers
 * (must happen before STARTED) and creates the root with the activity's ComponentContext.
 */
fun ComponentActivity.createTLifeRoot(): RootComponent {
    KoinPlatform.getKoin().get<AndroidBiometricAuthenticator>().attach(this)
    KoinPlatform.getKoin().get<AndroidFilePicker>().attach(this)
    return createRootComponent(defaultComponentContext())
}
