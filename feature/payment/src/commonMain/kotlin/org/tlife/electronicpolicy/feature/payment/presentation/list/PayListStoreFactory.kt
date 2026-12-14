package org.tlife.electronicpolicy.feature.payment.presentation.list

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetDueBillsUseCase
import org.tlife.electronicpolicy.feature.payment.presentation.common.toUi
import kotlin.coroutines.CoroutineContext

internal class PayListStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getDue: GetDueBillsUseCase,
) {
    fun create(): PayListStore =
        object :
            PayListStore,
            Store<PayListStore.Intent, PayListStore.State, PayListStore.Label> by storeFactory.create(
                name = "PayListStore",
                initialState = PayListStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = PayListReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<PayListStore.Intent, Unit, PayListStore.State, PayListMsg, PayListStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: PayListStore.Intent) {
            when (intent) {
                PayListStore.Intent.Refresh, PayListStore.Intent.Reload -> load()
                is PayListStore.Intent.Pay -> publish(PayListStore.Label.OpenQr(intent.policyNo))
                PayListStore.Intent.OpenHistory -> publish(PayListStore.Label.OpenHistory)
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(PayListMsg.Loading) },
                onError = { dispatch(PayListMsg.Failed(it.toErrorUi())) },
                block = { getDue(Unit) },
            ) { bills -> dispatch(PayListMsg.Loaded(bills.map { it.toUi() })) }
        }
    }
}
