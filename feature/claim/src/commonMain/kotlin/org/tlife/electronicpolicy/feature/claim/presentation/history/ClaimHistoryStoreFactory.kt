package org.tlife.electronicpolicy.feature.claim.presentation.history

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.cache.Page
import org.tlife.electronicpolicy.core.cache.Paginator
import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimSummary
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimHistoryPageUseCase
import kotlin.coroutines.CoroutineContext

internal class ClaimHistoryStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getPage: GetClaimHistoryPageUseCase,
) {
    fun create(): ClaimHistoryStore =
        object :
            ClaimHistoryStore,
            Store<ClaimHistoryStore.Intent, ClaimHistoryStore.State, ClaimHistoryStore.Label> by storeFactory.create(
                name = "ClaimHistoryStore",
                initialState = ClaimHistoryStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = ClaimHistoryReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<ClaimHistoryStore.Intent, Unit, ClaimHistoryStore.State, ClaimHistoryMsg, ClaimHistoryStore.Label>(
            session,
            mainContext,
        ) {
        // Infinite scroll (CLAUDE.md): a Paginator, not Store5. Page numbers start at 0.
        private val paginator =
            Paginator<Int, ClaimSummary>(initialKey = 0) { page ->
                getPage(page).map { Page(it.items, it.nextPage) }
            }

        override fun executeAction(action: Unit) {
            scope.launch {
                paginator.state.collect { paging ->
                    val error = paging.error
                    if (error != null && handleUnauthorized(error)) return@collect
                    dispatch(
                        ClaimHistoryMsg.Paging(
                            items = paging.items.map { it.toUi() },
                            isLoading = paging.isLoading,
                            endReached = paging.endReached,
                            error = error?.toErrorUi(),
                        ),
                    )
                }
            }
            scope.launch { paginator.loadNext() }
        }

        override fun executeIntent(intent: ClaimHistoryStore.Intent) {
            when (intent) {
                ClaimHistoryStore.Intent.Refresh -> {
                    paginator.reset()
                    scope.launch { paginator.loadNext() }
                }

                // Also the retry of a failed page: the paginator keeps the page key until a page succeeds.
                ClaimHistoryStore.Intent.LoadMore -> {
                    scope.launch { paginator.loadNext() }
                }

                is ClaimHistoryStore.Intent.Open -> {
                    publish(ClaimHistoryStore.Label.OpenDetail(intent.claimNo))
                }
            }
        }
    }
}

private fun ClaimSummary.toUi(): ClaimRowUi {
    val paidAmount = paid
    return ClaimRowUi(
        no = no,
        status = status,
        subType = subType,
        admitText = formatThaiDate(admitDate),
        hospital = hospital,
        amountText = formatMoney(paidAmount ?: amount),
        isPaid = paidAmount != null,
    )
}
