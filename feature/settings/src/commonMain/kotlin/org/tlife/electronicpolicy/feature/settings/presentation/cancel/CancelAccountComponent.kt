package org.tlife.electronicpolicy.feature.settings.presentation.cancel

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.SettingsNav

/**
 * V6 37: cancel account. On success the session ends and the root routes back to Welcome by itself, so there is
 * no navigation here after the OTP.
 */
class CancelAccountComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: CancelAccountStoreFactory,
    private val nav: SettingsNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<CancelAccountStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    CancelAccountStore.Label.Close -> nav.back()
                }
            }
        }
    }

    internal fun onIntent(intent: CancelAccountStore.Intent) = store.accept(intent)

    /** Back arrow and system back share one path: the OTP step goes back to the acknowledgement first. */
    fun onBack() = store.accept(CancelAccountStore.Intent.Back)
}
