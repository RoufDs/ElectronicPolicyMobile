package org.tlife.electronicpolicy.feature.policy.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDetailDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDocumentDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyListDto

internal class PolicyApi(private val client: HttpClient) {
    /** API Core #2: the customer's policies. */
    suspend fun list(): AppResult<PolicyListDto> = safeApiCall { client.get(LIST) }

    suspend fun detail(policyId: String): AppResult<PolicyDetailDto> = safeApiCall { client.get("$LIST/$policyId") }

    suspend fun document(policyId: String): AppResult<PolicyDocumentDto> =
        safeApiCall { client.get("$LIST/$policyId/document") }

    companion object {
        // Proposed routes, to confirm with API Core.
        const val LIST = "policies"
    }
}
