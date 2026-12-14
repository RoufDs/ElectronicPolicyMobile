package org.tlife.electronicpolicy.feature.claim.presentation.done

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatThaiDateTime
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimDetailUseCase
import org.tlife.electronicpolicy.feature.claim.presentation.common.ClaimReceiptHolder
import kotlin.coroutines.CoroutineContext

internal class ClaimDoneStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getDetail: GetClaimDetailUseCase,
    private val receipts: ClaimReceiptHolder,
) {
    fun create(claimNo: String): ClaimDoneStore =
        object :
            ClaimDoneStore,
            Store<ClaimDoneStore.Intent, ClaimDoneStore.State, ClaimDoneStore.Label> by storeFactory.create(
                name = "ClaimDoneStore",
                initialState = ClaimDoneStore.State(claimNo),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = { ExecutorImpl(claimNo) },
                reducer = ClaimDoneReducer,
            ) {}

    private inner class ExecutorImpl(private val claimNo: String) :
        BaseExecutor<ClaimDoneStore.Intent, Unit, ClaimDoneStore.State, ClaimDoneMsg, ClaimDoneStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ClaimDoneStore.Intent) {
            when (intent) {
                ClaimDoneStore.Intent.Retry -> load()
                ClaimDoneStore.Intent.Download -> dispatch(ClaimDoneMsg.Download(true))
                ClaimDoneStore.Intent.DismissDownload -> dispatch(ClaimDoneMsg.Download(false))
                ClaimDoneStore.Intent.OpenHistory -> publish(ClaimDoneStore.Label.OpenHistory)
                ClaimDoneStore.Intent.OpenHome -> publish(ClaimDoneStore.Label.OpenHome)
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ClaimDoneMsg.Loading) },
                onError = { dispatch(ClaimDoneMsg.Failed(it.toErrorUi())) },
                block = { getDetail(claimNo) },
            ) { detail ->
                val receipt = receipts.get(claimNo)
                dispatch(
                    ClaimDoneMsg.Loaded(
                        ReceiptUi(
                            // The receipt knows the exact moment it was sent; the claim only knows the day.
                            submittedText =
                                receipt?.submittedAt?.let(::formatThaiDateTime)
                                    ?: detail.receivedDate.let(::formatThaiDateTime),
                            policyNumber = detail.policyNumber,
                            subType = detail.summary.subType,
                            amountText = formatMoney(detail.summary.amount),
                            status = detail.summary.status,
                            email = receipt?.email,
                        ),
                    ),
                )
            }
        }
    }
}
