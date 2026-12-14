package org.tlife.electronicpolicy.feature.payment.presentation.history

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetPaymentHistoryUseCase
import org.tlife.electronicpolicy.feature.payment.presentation.common.toUi
import kotlin.coroutines.CoroutineContext

internal class PayHistoryStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getHistory: GetPaymentHistoryUseCase,
) {
    fun create(): PayHistoryStore =
        object :
            PayHistoryStore,
            Store<PayHistoryStore.Intent, PayHistoryStore.State, PayHistoryStore.Label> by storeFactory.create(
                name = "PayHistoryStore",
                initialState = PayHistoryStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = PayHistoryReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<PayHistoryStore.Intent, Unit, PayHistoryStore.State, PayHistoryMsg, PayHistoryStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: PayHistoryStore.Intent) {
            when (intent) {
                PayHistoryStore.Intent.Refresh -> load()
                is PayHistoryStore.Intent.DownloadReceipt -> publish(PayHistoryStore.Label.ReceiptSaved)
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(PayHistoryMsg.Loading) },
                onError = { dispatch(PayHistoryMsg.Failed(it.toErrorUi())) },
                block = { getHistory(Unit) },
            ) { payments -> dispatch(PayHistoryMsg.Loaded(payments.map { it.toUi() })) }
        }
    }
}
