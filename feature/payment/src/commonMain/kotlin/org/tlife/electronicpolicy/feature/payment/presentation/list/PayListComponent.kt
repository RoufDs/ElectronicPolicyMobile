package org.tlife.electronicpolicy.feature.payment.presentation.list

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.PayNav

/** V6 30: pay renewal premium (list of due bills). */
class PayListComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: PayListStoreFactory,
    private val nav: PayNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()
    private var firstResume = true

    internal val state: StateFlow<PayListStore.State> = store.stateFlow(lifecycle)

    init {
        // The QR screen sits on top of this one and goes back here after a payment: reload what is still due.
        lifecycle.doOnResume {
            if (firstResume) firstResume = false else store.accept(PayListStore.Intent.Reload)
        }
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is PayListStore.Label.OpenQr -> nav.openQr(label.policyNo)
                    PayListStore.Label.OpenHistory -> nav.openHistory()
                }
            }
        }
    }

    internal fun onIntent(intent: PayListStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
