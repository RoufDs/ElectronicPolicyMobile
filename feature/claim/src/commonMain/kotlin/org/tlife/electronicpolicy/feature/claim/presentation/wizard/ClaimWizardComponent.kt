package org.tlife.electronicpolicy.feature.claim.presentation.wizard

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ClaimNav

/** The claim form (V6 18-22). Back, the top bar arrow and the system gesture all go through the Store. */
class ClaimWizardComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ClaimWizardStoreFactory,
    private val nav: ClaimNav,
    policyId: String?,
    resume: Boolean,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create(policyId, resume) }
    private val scope = coroutineScope()

    internal val state: StateFlow<ClaimWizardStore.State> = store.stateFlow(lifecycle)

    init {
        // Without this the system back would pop the whole form instead of going to the previous step.
        backHandler.register(BackCallback { store.accept(ClaimWizardStore.Intent.Back) })
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    ClaimWizardStore.Label.Leave -> nav.back()
                    is ClaimWizardStore.Label.Submitted -> nav.claimSubmitted(label.claimNo)
                    ClaimWizardStore.Label.OpenContact -> nav.openContact()
                }
            }
        }
    }

    internal fun onIntent(intent: ClaimWizardStore.Intent) = store.accept(intent)
}
