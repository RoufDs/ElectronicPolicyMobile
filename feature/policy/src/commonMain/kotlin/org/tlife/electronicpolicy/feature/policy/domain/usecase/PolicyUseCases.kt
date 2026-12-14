package org.tlife.electronicpolicy.feature.policy.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.common.usecase.FlowUseCase
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.feature.policy.domain.model.Cached
import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDetail
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDocument
import org.tlife.electronicpolicy.feature.policy.domain.model.sortedForCards
import org.tlife.electronicpolicy.feature.policy.domain.repository.PolicyRepository

/** The customer's policies in card order (active first, newest cover start first). */
internal class ObservePoliciesUseCase(
    private val repository: PolicyRepository,
    dispatcher: CoroutineDispatcher,
) : FlowUseCase<Unit, Cached<List<Policy>>>(dispatcher) {
    override fun execute(params: Unit): Flow<AppResult<Cached<List<Policy>>>> =
        repository.observePolicies().map { result ->
            result.map { cached -> cached.copy(value = cached.value.sortedForCards()) }
        }
}

internal class ObservePolicyDetailUseCase(
    private val repository: PolicyRepository,
    dispatcher: CoroutineDispatcher,
) : FlowUseCase<String, Cached<PolicyDetail>>(dispatcher) {
    override fun execute(params: String): Flow<AppResult<Cached<PolicyDetail>>> = repository.observeDetail(params)
}

internal class GetPolicyDocumentUseCase(
    private val repository: PolicyRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, PolicyDocument>(dispatcher) {
    override suspend fun execute(params: String): AppResult<PolicyDocument> = repository.getDocument(params)
}
