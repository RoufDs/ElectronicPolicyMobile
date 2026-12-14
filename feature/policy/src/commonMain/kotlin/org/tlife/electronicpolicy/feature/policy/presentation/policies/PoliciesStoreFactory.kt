package org.tlife.electronicpolicy.feature.policy.presentation.policies

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.policy.domain.usecase.ObservePoliciesUseCase
import org.tlife.electronicpolicy.feature.policy.presentation.asOfText
import org.tlife.electronicpolicy.feature.policy.presentation.toCardUi
import kotlin.coroutines.CoroutineContext

internal class PoliciesStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val observePolicies: ObservePoliciesUseCase,
) {
    fun create(): PoliciesStore =
        object :
            PoliciesStore,
            Store<PoliciesStore.Intent, PoliciesStore.State, PoliciesStore.Label> by storeFactory.create(
                name = "PoliciesStore",
                initialState = PoliciesStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = PoliciesReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<PoliciesStore.Intent, Unit, PoliciesStore.State, PoliciesMsg, PoliciesStore.Label>(
            session,
            mainContext,
        ) {
        private var loadJob: Job? = null

        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: PoliciesStore.Intent) {
            when (intent) {
                PoliciesStore.Intent.Refresh -> {
                    load()
                }

                is PoliciesStore.Intent.Open -> {
                    val item = state().items.firstOrNull { it.id == intent.id } ?: return
                    publish(
                        if (item.inForce) {
                            PoliciesStore.Label.OpenCard(
                                item.id,
                            )
                        } else {
                            PoliciesStore.Label.EndedPolicyTapped
                        },
                    )
                }
            }
        }

        // The saved list arrives first, then the fresh one (or a failure, which keeps the saved list on screen).
        private fun load() {
            loadJob?.cancel()
            dispatch(PoliciesMsg.Loading)
            loadJob =
                scope.launch {
                    observePolicies(Unit).collect { result ->
                        when (result) {
                            is AppResult.Success -> {
                                val cached = result.data
                                dispatch(
                                    PoliciesMsg.Loaded(
                                        cached.value.map { it.toCardUi() },
                                        asOfText(cached.fetchedAtMillis),
                                    ),
                                )
                            }

                            is AppResult.Failure -> {
                                if (!handleUnauthorized(
                                        result.error,
                                    )
                                ) {
                                    dispatch(PoliciesMsg.Failed(result.error.toErrorUi()))
                                }
                            }
                        }
                    }
                }
        }
    }
}
