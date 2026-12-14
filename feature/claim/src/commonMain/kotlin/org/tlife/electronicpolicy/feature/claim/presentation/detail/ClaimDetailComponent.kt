package org.tlife.electronicpolicy.feature.claim.presentation.detail

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ClaimNav

/** V6 25: claim detail. */
class ClaimDetailComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ClaimDetailStoreFactory,
    private val nav: ClaimNav,
    claimNo: String,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create(claimNo) }
    private val scope = coroutineScope()

    internal val state: StateFlow<ClaimDetailStore.State> = store.stateFlow(lifecycle)

    init {
        // Leaving goes through the Store so files that were chosen but never sent are deleted.
        backHandler.register(BackCallback { store.accept(ClaimDetailStore.Intent.Back) })
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    ClaimDetailStore.Label.Leave -> nav.back()
                }
            }
        }
    }

    internal fun onIntent(intent: ClaimDetailStore.Intent) = store.accept(intent)
}
