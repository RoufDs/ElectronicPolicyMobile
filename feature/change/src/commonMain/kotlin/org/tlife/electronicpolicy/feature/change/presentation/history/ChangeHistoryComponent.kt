package org.tlife.electronicpolicy.feature.change.presentation.history

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import org.tlife.electronicpolicy.core.navigation.ChangeNav

/** V6 29: change request history. */
class ChangeHistoryComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ChangeHistoryStoreFactory,
    private val nav: ChangeNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }

    internal val state: StateFlow<ChangeHistoryStore.State> = store.stateFlow(lifecycle)

    internal fun onIntent(intent: ChangeHistoryStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
