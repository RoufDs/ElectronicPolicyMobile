package org.tlife.electronicpolicy.feature.home.presentation.hub

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.MainNav

/** V6 33: transaction history hub. */
class HistoryHubComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: HistoryHubStoreFactory,
    private val nav: MainNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<HistoryHubStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is HistoryHubStore.Label.OpenDestination -> nav.open(label.destination)
                }
            }
        }
    }

    internal fun onIntent(intent: HistoryHubStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
