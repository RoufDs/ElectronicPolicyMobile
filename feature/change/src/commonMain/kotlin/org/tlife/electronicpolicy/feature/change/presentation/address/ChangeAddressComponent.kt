package org.tlife.electronicpolicy.feature.change.presentation.address

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ChangeNav

/** The address change form (V6 27). Back, the top bar arrow and the system gesture all go through the Store. */
class ChangeAddressComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ChangeAddressStoreFactory,
    private val nav: ChangeNav,
    policyId: String?,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create(policyId) }
    private val scope = coroutineScope()

    internal val state: StateFlow<ChangeAddressStore.State> = store.stateFlow(lifecycle)

    init {
        // The Store drops the files picked so far before it leaves.
        backHandler.register(BackCallback { store.accept(ChangeAddressStore.Intent.Back) })
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    ChangeAddressStore.Label.Leave -> nav.back()
                    is ChangeAddressStore.Label.Submitted -> nav.changeSubmitted(label.refNo)
                }
            }
        }
    }

    internal fun onIntent(intent: ChangeAddressStore.Intent) = store.accept(intent)
}
