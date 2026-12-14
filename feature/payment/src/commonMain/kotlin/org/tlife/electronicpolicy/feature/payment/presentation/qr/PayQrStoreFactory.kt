package org.tlife.electronicpolicy.feature.payment.presentation.qr

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.payment.domain.usecase.CreateBillQrUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.SimulateScanUseCase
import org.tlife.electronicpolicy.feature.payment.presentation.common.toUi
import kotlin.coroutines.CoroutineContext

internal class PayQrStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val createQr: CreateBillQrUseCase,
    private val simulateScan: SimulateScanUseCase,
    /** AppConfig.useMockBackend. */
    private val isMock: Boolean,
) {
    fun create(policyNo: String): PayQrStore =
        object :
            PayQrStore,
            Store<PayQrStore.Intent, PayQrStore.State, PayQrStore.Label> by storeFactory.create(
                name = "PayQrStore",
                initialState = PayQrStore.State(policyNo = policyNo, isMock = isMock),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = PayQrReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<PayQrStore.Intent, Unit, PayQrStore.State, PayQrMsg, PayQrStore.Label>(session, mainContext) {
        override fun executeAction(action: Unit) = create()

        override fun executeIntent(intent: PayQrStore.Intent) {
            val state = state()
            when (intent) {
                PayQrStore.Intent.Retry -> if (!state.isLoading && state.error != null) create()
                PayQrStore.Intent.SaveImage -> if (state.qr != null) publish(PayQrStore.Label.ImageSaved)
                PayQrStore.Intent.SimulateScan -> if (state.isMock && state.qr != null && !state.scanning) scan()
                PayQrStore.Intent.DismissNotice -> dispatch(PayQrMsg.Notice(null))
            }
        }

        private fun create() {
            launchResult(
                onStart = { dispatch(PayQrMsg.Loading) },
                onError = { dispatch(PayQrMsg.Failed(it.toErrorUi())) },
                block = { createQr(state().policyNo) },
            ) { qr -> dispatch(PayQrMsg.Loaded(qr.toUi())) }
        }

        private fun scan() {
            launchResult(
                onStart = { dispatch(PayQrMsg.Scanning(true)) },
                onError = { dispatch(PayQrMsg.Notice(it.toErrorUi())) },
                block = { simulateScan(state().policyNo) },
            ) {
                dispatch(PayQrMsg.Scanning(false))
                publish(PayQrStore.Label.Paid)
            }
        }
    }
}
