package org.tlife.electronicpolicy.feature.policy.data.store

import kotlinx.coroutines.flow.map
import org.mobilenativefoundation.store.store5.Store
import org.tlife.electronicpolicy.core.cache.CachePolicy
import org.tlife.electronicpolicy.core.cache.CachedResource
import org.tlife.electronicpolicy.feature.policy.data.local.PolicyLocalDataSource
import org.tlife.electronicpolicy.feature.policy.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.policy.data.remote.PolicyApi
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDetailDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyListDto
import org.tlife.electronicpolicy.feature.policy.domain.model.Cached
import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDetail
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Personal data: both keys carry the customer id, so one customer can never read another's entry. */
internal data class PolicyListKey(val customerId: String)

internal data class PolicyDetailKey(val customerId: String, val policyId: String)

/**
 * Store5 caches over the SQLDelight source of truth. Memory lifetime comes from MemoryPolicy; the database copy is
 * fresh for [detailFreshFor] (judged by its `fetched_at` column). The list is always revalidated when read.
 */
internal class PolicyStores(
    api: PolicyApi,
    private val local: PolicyLocalDataSource,
    private val clock: Clock,
    detailFreshFor: Duration = 12.hours,
) {
    val list: Store<PolicyListKey, Cached<List<Policy>>> =
        CachedResource.create<PolicyListKey, PolicyListDto, Cached<List<Policy>>>(
            fetch = { api.list() },
            read = { key ->
                local.observePolicies(key.customerId).map { stored ->
                    stored?.let { Cached(it.items.map { dto -> dto.toDomain() }, it.fetchedAtMillis) }
                }
            },
            write = { key, dto -> local.savePolicies(key.customerId, dto.items, clock.now().toEpochMilliseconds()) },
            delete = { key -> local.deletePolicies(key.customerId) },
            deleteAll = { local.deleteAll() },
            policy = CachePolicy(memoryTtl = LIST_MEMORY_TTL),
        )

    val detail: Store<PolicyDetailKey, Cached<PolicyDetail>> =
        CachedResource.create<PolicyDetailKey, PolicyDetailDto, Cached<PolicyDetail>>(
            fetch = { key -> api.detail(key.policyId) },
            read = { key ->
                local.observeDetail(key.customerId, key.policyId).map { stored ->
                    stored?.let { Cached(it.detail.toDomain(), it.fetchedAtMillis) }
                }
            },
            write = { key, dto ->
                local.saveDetail(key.customerId, key.policyId, dto, clock.now().toEpochMilliseconds())
            },
            delete = { key -> local.deleteDetail(key.customerId, key.policyId) },
            deleteAll = { local.deleteAll() },
            policy =
                CachePolicy(
                    memoryTtl = DETAIL_MEMORY_TTL,
                    isFresh = { cached ->
                        clock.now().toEpochMilliseconds() - cached.fetchedAtMillis <
                            detailFreshFor.inWholeMilliseconds
                    },
                ),
        )

    private companion object {
        val LIST_MEMORY_TTL = 10.minutes
        val DETAIL_MEMORY_TTL = 10.minutes
    }
}
