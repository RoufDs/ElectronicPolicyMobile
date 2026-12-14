package org.tlife.electronicpolicy.feature.notification.presentation.inbox

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.navigation.MainNav
import org.tlife.electronicpolicy.core.navigation.MainTab
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeTarget

/** The Inbox tab. */
class InboxComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: InboxStoreFactory,
    private val nav: MainNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    val state: StateFlow<InboxStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is InboxStore.Label.OpenTarget -> open(label.target)
                }
            }
        }
    }

    fun onIntent(intent: InboxStore.Intent) = store.accept(intent)

    private fun open(target: NoticeTarget?) {
        when (target) {
            NoticeTarget.Policies -> nav.openTab(MainTab.Policies)
            NoticeTarget.PayList -> nav.open(Destination.Pay)
            NoticeTarget.ClaimHistory -> nav.open(Destination.ClaimHistory)
            NoticeTarget.ChangeHistory -> nav.open(Destination.ChangeHistory)
            NoticeTarget.News -> nav.open(Destination.News)
            null -> Unit
        }
    }
}
