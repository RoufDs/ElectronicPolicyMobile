package org.tlife.electronicpolicy.feature.auth.presentation.biometric

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.AuthNav

/**
 * 05b Face / fingerprint offer, shown once after the first PIN is saved (the session is already Active).
 * It is the root of its stack; system Back means "ไว้ทีหลัง" rather than closing the app.
 */
class BiometricSetupComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: BiometricSetupStoreFactory,
    private val nav: AuthNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<BiometricSetupStore.State> = store.stateFlow(lifecycle)

    init {
        backHandler.register(BackCallback { store.accept(BiometricSetupStore.Intent.Later) })
        // Coming back from the device settings: the store re-checks enrolment (it ignores resumes it did not cause).
        lifecycle.doOnResume { store.accept(BiometricSetupStore.Intent.ReturnedFromSettings) }
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    BiometricSetupStore.Label.Finished -> nav.finishOnboarding()
                }
            }
        }
    }

    fun onIntent(intent: BiometricSetupStore.Intent) = store.accept(intent)
}
