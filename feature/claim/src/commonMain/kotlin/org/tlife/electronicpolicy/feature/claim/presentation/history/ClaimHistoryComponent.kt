package org.tlife.electronicpolicy.feature.claim.presentation.history

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ClaimNav

/** V6 24: claim history. */
class ClaimHistoryComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ClaimHistoryStoreFactory,
    private val nav: ClaimNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<ClaimHistoryStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is ClaimHistoryStore.Label.OpenDetail -> nav.openDetail(label.claimNo)
                }
            }
        }
    }

    internal fun onIntent(intent: ClaimHistoryStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
