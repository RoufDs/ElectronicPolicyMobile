package org.tlife.electronicpolicy.feature.auth.presentation.register

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.AuthNav

/** 03 Register: citizen id + mobile, then API #1 sends the OTP. */
class RegisterComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: RegisterStoreFactory,
    private val nav: AuthNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<RegisterStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    RegisterStore.Label.OtpRequested -> nav.openOtp()
                }
            }
        }
    }

    fun onIntent(intent: RegisterStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()

    fun onContact() = nav.openContact()
}
