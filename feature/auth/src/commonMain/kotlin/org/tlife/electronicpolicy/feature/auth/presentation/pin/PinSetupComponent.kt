package org.tlife.electronicpolicy.feature.auth.presentation.pin

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.AuthNav

/**
 * 05 PIN setup. It is the root of its stack (OTP was consumed), so there is no back action.
 * The PIN is mandatory; once it is saved the face / fingerprint offer (05b) follows if the device
 * has biometrics enrolled, otherwise Main.
 */
class PinSetupComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: PinSetupStoreFactory,
    private val nav: AuthNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<PinSetupStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    PinSetupStore.Label.Finished -> nav.finishOnboarding()
                    PinSetupStore.Label.OfferBiometric -> nav.openBiometricSetup()
                }
            }
        }
    }

    fun onIntent(intent: PinSetupStore.Intent) = store.accept(intent)
}
