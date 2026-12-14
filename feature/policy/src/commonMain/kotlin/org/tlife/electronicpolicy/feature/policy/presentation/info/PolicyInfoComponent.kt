package org.tlife.electronicpolicy.feature.policy.presentation.info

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
import org.tlife.electronicpolicy.core.resources.download_saved

class PolicyInfoComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: PolicyInfoStoreFactory,
    private val nav: MainNav,
    private val messages: AppMessages,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<PolicyInfoStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    PolicyInfoStore.Label.FileSaved -> messages.toast(getString(Res.string.download_saved))
                }
            }
        }
    }

    fun onIntent(intent: PolicyInfoStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
