package org.tlife.electronicpolicy.feature.claim.presentation.select

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ClaimNav

/** V6 17: choose the policy to claim on. */
class ClaimSelectComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ClaimSelectStoreFactory,
    private val nav: ClaimNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<ClaimSelectStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is ClaimSelectStore.Label.OpenWizard -> nav.openWizard(label.policyId)
                    ClaimSelectStore.Label.ResumeDraft -> nav.resumeDraft()
                }
            }
        }
    }

    internal fun onIntent(intent: ClaimSelectStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
