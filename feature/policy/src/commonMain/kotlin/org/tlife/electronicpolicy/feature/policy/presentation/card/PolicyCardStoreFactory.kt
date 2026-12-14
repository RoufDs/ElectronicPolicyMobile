package org.tlife.electronicpolicy.feature.policy.presentation.card

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyActions
import org.tlife.electronicpolicy.feature.policy.domain.usecase.ObservePolicyDetailUseCase
import org.tlife.electronicpolicy.feature.policy.presentation.toCardUi
import kotlin.coroutines.CoroutineContext

internal class PolicyCardStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val observeDetail: ObservePolicyDetailUseCase,
    private val policyId: String,
) {
    fun create(): PolicyCardStore =
        object :
            PolicyCardStore,
            Store<PolicyCardStore.Intent, PolicyCardStore.State, PolicyCardStore.Label> by storeFactory.create(
                name = "PolicyCardStore",
                initialState = PolicyCardStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = PolicyCardReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<PolicyCardStore.Intent, Unit, PolicyCardStore.State, PolicyCardMsg, PolicyCardStore.Label>(
            session,
            mainContext,
        ) {
        private var loadJob: Job? = null

        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: PolicyCardStore.Intent) {
            when (intent) {
                PolicyCardStore.Intent.Retry -> {
                    load()
                }

                PolicyCardStore.Intent.CloseLandscape -> {
                    dispatch(PolicyCardMsg.Landscape(false))
                }

                is PolicyCardStore.Intent.Select -> {
                    select(intent.action)
                }
            }
        }

        private fun select(action: CardAction) {
            when (action) {
                CardAction.Expand -> dispatch(PolicyCardMsg.Landscape(true))
                CardAction.Info -> publish(PolicyCardStore.Label.OpenInfo)
                CardAction.Claim -> publish(PolicyCardStore.Label.OpenDestination(Destination.Claim))
                CardAction.ChangeInfo -> publish(PolicyCardStore.Label.OpenDestination(Destination.ChangeInfo))
                CardAction.Pay -> publish(PolicyCardStore.Label.OpenDestination(Destination.Pay))
                CardAction.History -> publish(PolicyCardStore.Label.OpenDestination(Destination.History))
            }
        }

        private fun load() {
            loadJob?.cancel()
            dispatch(PolicyCardMsg.Loading)
            loadJob =
                scope.launch {
                    observeDetail(policyId).collect { result ->
                        when (result) {
                            is AppResult.Success -> {
                                val policy = result.data.value.policy
                                dispatch(PolicyCardMsg.Loaded(policy.toCardUi(), policy.menu()))
                            }

                            is AppResult.Failure -> {
                                if (!handleUnauthorized(
                                        result.error,
                                    )
                                ) {
                                    dispatch(PolicyCardMsg.Failed(result.error.toErrorUi()))
                                }
                            }
                        }
                    }
                }
        }
    }
}

/** The card menu: landscape view and details always, the services by policy type and status. */
internal fun Policy.menu(): List<CardAction> {
    val actions = PolicyActions.of(this)
    return buildList {
        add(CardAction.Expand)
        add(CardAction.Info)
        if (actions.claim) add(CardAction.Claim)
        if (actions.changeInfo) add(CardAction.ChangeInfo)
        if (actions.pay) add(CardAction.Pay)
        add(CardAction.History)
    }
}
