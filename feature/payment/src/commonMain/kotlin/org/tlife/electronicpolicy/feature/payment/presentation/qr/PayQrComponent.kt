package org.tlife.electronicpolicy.feature.payment.presentation.qr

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
import org.tlife.electronicpolicy.core.resources.pay_qr_paid_toast
import org.tlife.electronicpolicy.core.resources.pay_qr_saved_toast

/** V6 31: pay with QR Code. */
class PayQrComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: PayQrStoreFactory,
    private val nav: PayNav,
    private val messages: AppMessages,
    policyNo: String,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create(policyNo) }
    private val scope = coroutineScope()

    internal val state: StateFlow<PayQrStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    PayQrStore.Label.ImageSaved -> {
                        messages.toast(getString(Res.string.pay_qr_saved_toast))
                    }

                    // Back to the list, which reloads and shows what is still due.
                    PayQrStore.Label.Paid -> {
                        messages.toast(getString(Res.string.pay_qr_paid_toast))
                        nav.back()
                    }
                }
            }
        }
    }

    internal fun onIntent(intent: PayQrStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
