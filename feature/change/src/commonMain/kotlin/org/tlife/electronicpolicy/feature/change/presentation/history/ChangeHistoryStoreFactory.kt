package org.tlife.electronicpolicy.feature.change.presentation.history

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeRequestsUseCase
import kotlin.coroutines.CoroutineContext

internal class ChangeHistoryStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getRequests: GetChangeRequestsUseCase,
) {
    fun create(): ChangeHistoryStore =
        object :
            ChangeHistoryStore,
            Store<ChangeHistoryStore.Intent, ChangeHistoryStore.State, Nothing> by storeFactory.create(
                name = "ChangeHistoryStore",
                initialState = ChangeHistoryStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = ChangeHistoryReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<ChangeHistoryStore.Intent, Unit, ChangeHistoryStore.State, ChangeHistoryMsg, Nothing>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ChangeHistoryStore.Intent) {
            when (intent) {
                ChangeHistoryStore.Intent.Refresh -> load()
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ChangeHistoryMsg.Loading) },
                onError = { dispatch(ChangeHistoryMsg.Failed(it.toErrorUi())) },
                block = { getRequests(Unit) },
            ) { requests -> dispatch(ChangeHistoryMsg.Loaded(requests.map { it.toUi() })) }
        }
    }
}

internal fun ChangeRequest.toUi() =
    ChangeRowUi(
        refNo = refNo,
        item = item,
        status = status,
        policyNumber = policyNumber,
        dateText = formatThaiDate(submittedAt),
    )
