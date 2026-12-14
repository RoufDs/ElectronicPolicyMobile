package org.tlife.electronicpolicy.feature.policy.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import org.mobilenativefoundation.store.store5.StoreReadRequest
import org.tlife.electronicpolicy.core.cache.toAppResults
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.feature.policy.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.policy.data.remote.PolicyApi
import org.tlife.electronicpolicy.feature.policy.data.store.PolicyDetailKey
import org.tlife.electronicpolicy.feature.policy.data.store.PolicyListKey
import org.tlife.electronicpolicy.feature.policy.data.store.PolicyStores
import org.tlife.electronicpolicy.feature.policy.domain.model.Cached
import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDetail
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDocument
import org.tlife.electronicpolicy.feature.policy.domain.repository.PolicyRepository

internal class PolicyRepositoryImpl(
    private val stores: PolicyStores,
    private val api: PolicyApi,
    private val session: SessionManager,
) : PolicyRepository {
    override fun observePolicies(): Flow<AppResult<Cached<List<Policy>>>> =
        flow {
            val key = PolicyListKey(session.customerId().orEmpty())
            emitAll(stores.list.stream(StoreReadRequest.cached(key, refresh = true)).toAppResults())
        }

    override fun observeDetail(policyId: String): Flow<AppResult<Cached<PolicyDetail>>> =
        flow {
            val key = PolicyDetailKey(session.customerId().orEmpty(), policyId)
            emitAll(stores.detail.stream(StoreReadRequest.cached(key, refresh = false)).toAppResults())
        }

    override suspend fun getDocument(policyId: String): AppResult<PolicyDocument> =
        api.document(policyId).map { it.toDomain() }
}
