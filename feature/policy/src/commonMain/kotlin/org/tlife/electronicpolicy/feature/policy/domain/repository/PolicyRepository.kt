package org.tlife.electronicpolicy.feature.policy.domain.repository

import kotlinx.coroutines.flow.Flow
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.policy.domain.model.Cached
import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDetail
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDocument

internal interface PolicyRepository {
    /**
     * The saved list first (when there is one), then the fresh one. A failed refresh arrives as a Failure
     * after the saved data, so the screen can keep showing it.
     */
    fun observePolicies(): Flow<AppResult<Cached<List<Policy>>>>

    /** Detail of one policy, served from the saved copy while it is still fresh. */
    fun observeDetail(policyId: String): Flow<AppResult<Cached<PolicyDetail>>>

    suspend fun getDocument(policyId: String): AppResult<PolicyDocument>
}
