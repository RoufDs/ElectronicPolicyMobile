package org.tlife.electronicpolicy.feature.policy.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.tlife.electronicpolicy.core.database.DatabaseProvider
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDetailDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDto

internal data class StoredPolicies(val items: List<PolicyDto>, val fetchedAtMillis: Long)

internal data class StoredDetail(val detail: PolicyDetailDto, val fetchedAtMillis: Long)

/** Source of truth of the policy caches. Every read and write is scoped by customer id. */
internal interface PolicyLocalDataSource {
    fun observePolicies(customerId: String): Flow<StoredPolicies?>

    suspend fun savePolicies(customerId: String, items: List<PolicyDto>, fetchedAtMillis: Long)

    suspend fun deletePolicies(customerId: String)

    fun observeDetail(customerId: String, policyId: String): Flow<StoredDetail?>

    suspend fun saveDetail(customerId: String, policyId: String, detail: PolicyDetailDto, fetchedAtMillis: Long)

    suspend fun deleteDetail(customerId: String, policyId: String)

    suspend fun deleteAll()
}

/** SQLDelight (encrypted) storage; core:database owns the schema. Payloads are the DTOs as JSON. */
internal class SqlPolicyLocalDataSource(
    private val db: DatabaseProvider,
    private val io: CoroutineDispatcher,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : PolicyLocalDataSource {
    private val listSerializer = ListSerializer(PolicyDto.serializer())

    override fun observePolicies(customerId: String): Flow<StoredPolicies?> =
        flow {
            val queries = db.database().policyQueries
            emitAll(
                queries
                    .selectList(customerId)
                    .asFlow()
                    .mapToOneOrNull(io)
                    .map { row -> row?.let { decodeList(it.payload, it.fetched_at) } },
            )
        }

    override suspend fun savePolicies(customerId: String, items: List<PolicyDto>, fetchedAtMillis: Long) {
        db.database().policyQueries.upsertList(customerId, json.encodeToString(listSerializer, items), fetchedAtMillis)
    }

    override suspend fun deletePolicies(customerId: String) {
        db.database().policyQueries.deleteList(customerId)
    }

    override fun observeDetail(customerId: String, policyId: String): Flow<StoredDetail?> =
        flow {
            val queries = db.database().policyQueries
            emitAll(
                queries
                    .selectDetail(customerId, policyId)
                    .asFlow()
                    .mapToOneOrNull(io)
                    .map { row -> row?.let { decodeDetail(it.payload, it.fetched_at) } },
            )
        }

    override suspend fun saveDetail(
        customerId: String,
        policyId: String,
        detail: PolicyDetailDto,
        fetchedAtMillis: Long,
    ) {
        db.database().policyQueries.upsertDetail(
            customerId,
            policyId,
            json.encodeToString(PolicyDetailDto.serializer(), detail),
            fetchedAtMillis,
        )
    }

    override suspend fun deleteDetail(customerId: String, policyId: String) {
        db.database().policyQueries.deleteDetail(customerId, policyId)
    }

    override suspend fun deleteAll() {
        val queries = db.database().policyQueries
        queries.deleteAllLists()
        queries.deleteAllDetails()
    }

    // A saved copy this build cannot read (older schema) counts as no copy: the next fetch replaces it.
    private fun decodeList(payload: String, fetchedAt: Long): StoredPolicies? =
        runCatching { json.decodeFromString(listSerializer, payload) }
            .getOrNull()
            ?.let { StoredPolicies(it, fetchedAt) }

    private fun decodeDetail(payload: String, fetchedAt: Long): StoredDetail? =
        runCatching { json.decodeFromString(PolicyDetailDto.serializer(), payload) }
            .getOrNull()
            ?.let { StoredDetail(it, fetchedAt) }
}
