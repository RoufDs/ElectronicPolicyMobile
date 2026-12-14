package org.tlife.electronicpolicy.feature.contact.presentation.contact

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.ContactNav
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher

/** V6 34: contact us. Opens links and the dialer through [ExternalLinkLauncher]. */
class ContactComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ContactStoreFactory,
    private val nav: ContactNav,
    private val launcher: ExternalLinkLauncher,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<ContactStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is ContactStore.Label.OpenLink -> launcher.open(label.url)
                }
            }
        }
    }

    internal fun onIntent(intent: ContactStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
