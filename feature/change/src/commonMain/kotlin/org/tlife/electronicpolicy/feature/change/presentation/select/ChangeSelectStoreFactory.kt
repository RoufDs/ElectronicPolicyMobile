package org.tlife.electronicpolicy.feature.change.presentation.select

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeablePolicy
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeablePoliciesUseCase
import kotlin.coroutines.CoroutineContext

internal class ChangeSelectStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getPolicies: GetChangeablePoliciesUseCase,
) {
    fun create(): ChangeSelectStore =
        object :
            ChangeSelectStore,
            Store<ChangeSelectStore.Intent, ChangeSelectStore.State, ChangeSelectStore.Label> by storeFactory.create(
                name = "ChangeSelectStore",
                initialState = ChangeSelectStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = ChangeSelectReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<
            ChangeSelectStore.Intent,
            Unit,
            ChangeSelectStore.State,
            ChangeSelectMsg,
            ChangeSelectStore.Label,
        >(session, mainContext) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ChangeSelectStore.Intent) {
            when (intent) {
                ChangeSelectStore.Intent.Refresh -> load()
                is ChangeSelectStore.Intent.SelectPolicy -> dispatch(ChangeSelectMsg.Selected(intent.index))
                is ChangeSelectStore.Intent.OpenItem -> open(intent.item)
            }
        }

        // Only the address has a form so far: the other changes show the coming-soon dialog.
        private fun open(item: ChangeItem) {
            val state = state()
            when (item) {
                ChangeItem.AddressRegistered, ChangeItem.AddressContact -> {
                    publish(ChangeSelectStore.Label.OpenAddress(state.selected?.policyId))
                }

                else -> {
                    publish(ChangeSelectStore.Label.ComingSoon)
                }
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ChangeSelectMsg.Loading) },
                onError = { dispatch(ChangeSelectMsg.Failed(it.toErrorUi())) },
                block = { getPolicies(Unit) },
            ) { policies -> dispatch(ChangeSelectMsg.Loaded(policies.map { it.toUi() } + ALL_POLICIES)) }
        }
    }

    private companion object {
        val ALL_POLICIES = PolicyOptionUi(policyId = null, label = null)
    }
}

private fun ChangeablePolicy.toUi() = PolicyOptionUi(policyId = id, label = "$number • $plan")
