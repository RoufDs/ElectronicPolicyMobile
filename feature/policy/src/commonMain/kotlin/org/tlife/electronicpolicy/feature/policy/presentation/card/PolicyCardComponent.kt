package org.tlife.electronicpolicy.feature.policy.presentation.card

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.MainNav

class PolicyCardComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: PolicyCardStoreFactory,
    private val policyId: String,
    private val nav: MainNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<PolicyCardStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    PolicyCardStore.Label.OpenInfo -> nav.openPolicyInfo(policyId)
                    is PolicyCardStore.Label.OpenDestination -> nav.open(label.destination, policyId)
                }
            }
        }
    }

    fun onIntent(intent: PolicyCardStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
