package org.tlife.electronicpolicy.feature.consent.presentation.consent

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ConsentNav

/** 02 Consent: reads and accepts each pending T&C document, then hands over via [ConsentNav]. */
class ConsentComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ConsentStoreFactory,
    private val nav: ConsentNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<ConsentStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    ConsentStore.Label.AllAccepted -> nav.onConsentsAccepted()
                }
            }
        }
    }

    fun onIntent(intent: ConsentStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}

/** Exposed to :shared through Koin, so Root never touches the feature's internal classes. */
fun interface ConsentComponentFactory {
    fun create(componentContext: ComponentContext, nav: ConsentNav): ConsentComponent
}
