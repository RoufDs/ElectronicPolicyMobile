package org.tlife.electronicpolicy.feature.change.presentation.select

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ChangeNav

/** V6 26: choose the policy and what to change. */
class ChangeSelectComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ChangeSelectStoreFactory,
    private val nav: ChangeNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<ChangeSelectStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is ChangeSelectStore.Label.OpenAddress -> nav.openAddress(label.policyId)
                    ChangeSelectStore.Label.ComingSoon -> nav.comingSoon()
                }
            }
        }
    }

    internal fun onIntent(intent: ChangeSelectStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
