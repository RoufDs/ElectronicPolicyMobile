package org.tlife.electronicpolicy.feature.claim.presentation.done

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ClaimNav

/** V6 23: claim sent. There is no way back to the form: Back goes to Home. */
class ClaimDoneComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ClaimDoneStoreFactory,
    private val nav: ClaimNav,
    claimNo: String,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create(claimNo) }
    private val scope = coroutineScope()

    internal val state: StateFlow<ClaimDoneStore.State> = store.stateFlow(lifecycle)

    init {
        backHandler.register(BackCallback { nav.openHome() })
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    ClaimDoneStore.Label.OpenHistory -> nav.openHistory()
                    ClaimDoneStore.Label.OpenHome -> nav.openHome()
                }
            }
        }
    }

    internal fun onIntent(intent: ClaimDoneStore.Intent) = store.accept(intent)
}
