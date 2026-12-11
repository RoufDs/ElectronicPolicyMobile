package org.tlife.electronicpolicy.feature.auth.presentation.login

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.AuthNav

/** Login: unlocks a registered app (cold start, or back after the auto-lock). Root of its stack. */
class LoginComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: LoginStoreFactory,
    private val nav: AuthNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<LoginStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    LoginStore.Label.Unlocked -> nav.enterApp()
                }
            }
        }
    }

    fun onIntent(intent: LoginStore.Intent) = store.accept(intent)

    /** Demo parity: the hero back arrow opens Welcome (registered state). */
    fun onBack() = nav.openWelcome()
}
