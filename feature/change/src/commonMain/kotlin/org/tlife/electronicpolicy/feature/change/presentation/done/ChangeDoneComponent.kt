package org.tlife.electronicpolicy.feature.change.presentation.done

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ChangeNav

/** V6 28: request sent. There is no way back to the form: Back goes to Home. */
class ChangeDoneComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ChangeDoneStoreFactory,
    private val nav: ChangeNav,
    refNo: String,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create(refNo) }
    private val scope = coroutineScope()

    internal val state: StateFlow<ChangeDoneStore.State> = store.stateFlow(lifecycle)

    init {
        backHandler.register(BackCallback { nav.openHome() })
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    ChangeDoneStore.Label.OpenHistory -> nav.openHistory()
                    ChangeDoneStore.Label.OpenHome -> nav.openHome()
                }
            }
        }
    }

    internal fun onIntent(intent: ChangeDoneStore.Intent) = store.accept(intent)
}
