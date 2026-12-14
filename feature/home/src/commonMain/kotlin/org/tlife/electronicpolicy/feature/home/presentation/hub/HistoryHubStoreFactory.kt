package org.tlife.electronicpolicy.feature.home.presentation.hub

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetHistoryCountsUseCase
import kotlin.coroutines.CoroutineContext

internal class HistoryHubStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getCounts: GetHistoryCountsUseCase,
) {
    fun create(): HistoryHubStore =
        object :
            HistoryHubStore,
            Store<HistoryHubStore.Intent, HistoryHubStore.State, HistoryHubStore.Label> by storeFactory.create(
                name = "HistoryHubStore",
                initialState = HistoryHubStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = HistoryHubReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<HistoryHubStore.Intent, Unit, HistoryHubStore.State, HistoryHubMsg, HistoryHubStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: HistoryHubStore.Intent) {
            when (intent) {
                HistoryHubStore.Intent.Retry -> {
                    load()
                }

                is HistoryHubStore.Intent.Open -> {
                    publish(
                        HistoryHubStore.Label.OpenDestination(intent.kind.destination()),
                    )
                }
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(HistoryHubMsg.Loading) },
                onError = { dispatch(HistoryHubMsg.Failed(it.toErrorUi())) },
                block = { getCounts(Unit) },
            ) { counts ->
                dispatch(
                    HistoryHubMsg.Loaded(
                        mapOf(
                            HistoryKind.Claim to counts.claims,
                            HistoryKind.Change to counts.changes,
                            HistoryKind.Pay to counts.payments,
                        ),
                    ),
                )
            }
        }
    }
}

private fun HistoryKind.destination(): Destination =
    when (this) {
        HistoryKind.Claim -> Destination.ClaimHistory
        HistoryKind.Change -> Destination.ChangeHistory
        HistoryKind.Pay -> Destination.PayHistory
    }
