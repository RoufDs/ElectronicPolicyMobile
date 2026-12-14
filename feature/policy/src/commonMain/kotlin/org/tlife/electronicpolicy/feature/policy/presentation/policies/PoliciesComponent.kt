package org.tlife.electronicpolicy.feature.policy.presentation.policies

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.navigation.MainNav
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.policies_ended_toast

/** The Policies tab. */
class PoliciesComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: PoliciesStoreFactory,
    private val nav: MainNav,
    private val messages: AppMessages,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<PoliciesStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is PoliciesStore.Label.OpenCard -> nav.openPolicyCard(label.id)
                    PoliciesStore.Label.EndedPolicyTapped -> messages.toast(getString(Res.string.policies_ended_toast))
                }
            }
        }
    }

    fun onIntent(intent: PoliciesStore.Intent) = store.accept(intent)
}
