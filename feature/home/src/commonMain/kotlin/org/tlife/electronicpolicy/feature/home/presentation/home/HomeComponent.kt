package org.tlife.electronicpolicy.feature.home.presentation.home

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.MainNav

/** The Home tab. */
class HomeComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: HomeStoreFactory,
    private val nav: MainNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<HomeStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is HomeStore.Label.OpenTab -> nav.openTab(label.tab)
                    is HomeStore.Label.OpenDestination -> nav.open(label.destination)
                }
            }
        }
    }

    fun onIntent(intent: HomeStore.Intent) = store.accept(intent)
}
