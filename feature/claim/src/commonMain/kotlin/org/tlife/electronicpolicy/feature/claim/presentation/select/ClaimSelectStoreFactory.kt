package org.tlife.electronicpolicy.feature.claim.presentation.select

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.format.formatThaiDateTime
import org.tlife.electronicpolicy.core.common.format.thailandIsoDateTime
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimablePolicy
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimDraftUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimablePoliciesUseCase
import kotlin.coroutines.CoroutineContext
import kotlin.time.Instant

internal class ClaimSelectStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getPolicies: GetClaimablePoliciesUseCase,
    private val getDraft: GetClaimDraftUseCase,
) {
    fun create(): ClaimSelectStore =
        object :
            ClaimSelectStore,
            Store<ClaimSelectStore.Intent, ClaimSelectStore.State, ClaimSelectStore.Label> by storeFactory.create(
                name = "ClaimSelectStore",
                initialState = ClaimSelectStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = ClaimSelectReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<ClaimSelectStore.Intent, Unit, ClaimSelectStore.State, ClaimSelectMsg, ClaimSelectStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ClaimSelectStore.Intent) {
            when (intent) {
                ClaimSelectStore.Intent.Refresh -> load()
                is ClaimSelectStore.Intent.Open -> publish(ClaimSelectStore.Label.OpenWizard(intent.policyId))
                ClaimSelectStore.Intent.ResumeDraft -> publish(ClaimSelectStore.Label.ResumeDraft)
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ClaimSelectMsg.Loading) },
                onError = { dispatch(ClaimSelectMsg.Failed(it.toErrorUi())) },
                block = { getPolicies(Unit) },
            ) { policies -> dispatch(ClaimSelectMsg.Loaded(policies.map { it.toUi() })) }
            // A draft that cannot be read just means no banner; it never blocks choosing a policy.
            scope.launch {
                val draft = (getDraft(Unit) as? AppResult.Success)?.data
                val text =
                    draft?.let {
                        formatThaiDateTime(
                            thailandIsoDateTime(Instant.fromEpochMilliseconds(it.savedAtMillis)),
                        )
                    }
                dispatch(ClaimSelectMsg.Draft(text))
            }
        }
    }
}

private fun ClaimablePolicy.toUi() = ClaimPolicyUi(id = id, title = plan, subtitle = "$typeName • $numberText")
