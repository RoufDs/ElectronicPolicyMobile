package org.tlife.electronicpolicy.feature.policy

import app.cash.turbine.test
import io.ktor.client.request.HttpRequestData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.policy.data.local.PolicyLocalDataSource
import org.tlife.electronicpolicy.feature.policy.data.local.StoredDetail
import org.tlife.electronicpolicy.feature.policy.data.local.StoredPolicies
import org.tlife.electronicpolicy.feature.policy.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.policy.data.remote.PolicyApi
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDetailDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDto
import org.tlife.electronicpolicy.feature.policy.data.remote.mock.PolicyMockRoutes
import org.tlife.electronicpolicy.feature.policy.data.repository.PolicyRepositoryImpl
import org.tlife.electronicpolicy.feature.policy.data.store.PolicyStores
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyStatus
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private class FakePolicyLocal : PolicyLocalDataSource {
    val lists = MutableStateFlow<Map<String, StoredPolicies>>(emptyMap())
    val details = MutableStateFlow<Map<Pair<String, String>, StoredDetail>>(emptyMap())

    override fun observePolicies(customerId: String): Flow<StoredPolicies?> = lists.map { it[customerId] }

    override suspend fun savePolicies(customerId: String, items: List<PolicyDto>, fetchedAtMillis: Long) {
        lists.value += customerId to StoredPolicies(items, fetchedAtMillis)
    }

    override suspend fun deletePolicies(customerId: String) {
        lists.value -= customerId
    }

    override fun observeDetail(customerId: String, policyId: String): Flow<StoredDetail?> =
        details.map { it[customerId to policyId] }

    override suspend fun saveDetail(
        customerId: String,
        policyId: String,
        detail: PolicyDetailDto,
        fetchedAtMillis: Long,
    ) {
        details.value += (customerId to policyId) to StoredDetail(detail, fetchedAtMillis)
    }

    override suspend fun deleteDetail(customerId: String, policyId: String) {
        details.value -= customerId to policyId
    }

    override suspend fun deleteAll() {
        lists.value = emptyMap()
        details.value = emptyMap()
    }
}

/** Repository + Store5 + mapper against the same mock routes the debug app uses, with an in-memory source of truth. */
class PolicyDataTest {
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochSeconds(1_800_000_000)
        }
    private val tokens = FakeTokenStore(AuthTokens("access", "refresh", "C-1"))
    private val session =
        SessionManager(
            tokens,
            FakePinStore(),
            BiometricPreference(FakeSecureStorage()),
            UserDataCleaner {},
            clock,
            5.minutes,
        )
    private val local = FakePolicyLocal()
    private val requests = mutableListOf<HttpRequestData>()
    private val api = PolicyApi(mockHttpClient(PolicyMockRoutes()) { requests += it })
    private val repository = PolicyRepositoryImpl(PolicyStores(api, local, clock), api, session)

    @Test
    fun listIsFetchedMappedAndStoredUnderTheCustomerId() =
        runTest {
            repository.observePolicies().test {
                var result = awaitItem()
                // Store5 may first answer from an empty cache; wait for the fetched list.
                while (result !is AppResult.Success) result = awaitItem()
                val policies = result.data.value
                assertEquals(5, policies.size)
                assertTrue(policies.any { it.type == PolicyType.GL && it.type.isGroup })
                assertTrue(policies.any { it.status == PolicyStatus.Ended })
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(
                5,
                local.lists.value["C-1"]
                    ?.items
                    ?.size,
            )
            assertNull(local.lists.value["C-2"])
        }

    @Test
    fun eachCustomerGetsTheirOwnCacheEntry() =
        runTest {
            repository.observePolicies().test {
                var result = awaitItem()
                while (result !is AppResult.Success) result = awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(setOf("C-1"), local.lists.value.keys)
            tokens.tokens = AuthTokens("access", "refresh", "C-2")
            // C-2 starts from an empty cache: C-1's entry is never served for C-2's key.
            assertNull(local.lists.value["C-2"])
            repository.observePolicies().test {
                var result = awaitItem()
                while (result !is AppResult.Success) result = awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(setOf("C-1", "C-2"), local.lists.value.keys)
        }

    @Test
    fun detailMapsAllSections() =
        runTest {
            val dto = assertIs<AppResult.Success<PolicyDetailDto>>(api.detail("P1")).data
            val detail = dto.toDomain()
            assertEquals("P1", detail.policy.id)
            assertTrue(detail.beneficiaries.isNotEmpty())
            assertTrue(detail.riders.isNotEmpty())
        }
}
