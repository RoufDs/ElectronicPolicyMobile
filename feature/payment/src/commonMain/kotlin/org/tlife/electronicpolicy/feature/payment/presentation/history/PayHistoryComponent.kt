package org.tlife.electronicpolicy.feature.payment.presentation.history

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.navigation.PayNav
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.pay_receipt_saved

/** V6 32: payment history. */
class PayHistoryComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: PayHistoryStoreFactory,
    private val nav: PayNav,
    private val messages: AppMessages,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<PayHistoryStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    PayHistoryStore.Label.ReceiptSaved -> messages.toast(getString(Res.string.pay_receipt_saved))
                }
            }
        }
    }

    internal fun onIntent(intent: PayHistoryStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
