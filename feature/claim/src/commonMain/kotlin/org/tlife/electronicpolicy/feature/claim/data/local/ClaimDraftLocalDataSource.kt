package org.tlife.electronicpolicy.feature.claim.data.local

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.tlife.electronicpolicy.core.database.DatabaseProvider
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimAttachment
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDraft
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod

/** One saved draft per customer (the claim form as JSON; files only by id). Every call is scoped by customer id. */
internal interface ClaimDraftLocalDataSource {
    suspend fun load(customerId: String): ClaimDraft?

    suspend fun save(customerId: String, form: ClaimForm, savedAtMillis: Long)

    suspend fun delete(customerId: String)
}

@Serializable
internal data class ClaimDraftDto(
    val policyId: String,
    val consentHealth: Boolean = false,
    val consentHospital: Boolean = false,
    val mainType: String = "",
    val subType: String = "",
    val cause: String = "",
    val hospital: String = "",
    val otherHospital: Boolean = false,
    val otherHospitalName: String = "",
    val admitDate: String = "",
    val dischargeDate: String = "",
    val amount: String = "",
    val payout: String = "TRANSFER",
    val bank: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val attachments: Map<String, List<AttachmentDto>> = emptyMap(),
    val certified: Boolean = false,
)

@Serializable
internal data class AttachmentDto(val id: String, val name: String, val mimeType: String, val sizeBytes: Long)

internal fun ClaimForm.toDto() =
    ClaimDraftDto(
        policyId = policyId,
        consentHealth = consentHealth,
        consentHospital = consentHospital,
        mainType = mainType,
        subType = subType,
        cause = cause,
        hospital = hospital,
        otherHospital = otherHospital,
        otherHospitalName = otherHospitalName,
        admitDate = admitDate,
        dischargeDate = dischargeDate,
        amount = amount,
        payout = payout.name,
        bank = bank,
        accountName = accountName,
        accountNumber = accountNumber,
        attachments =
            attachments.entries.associate { (slot, files) ->
                slot.name to files.map { AttachmentDto(it.id, it.name, it.mimeType, it.sizeBytes) }
            },
        certified = certified,
    )

internal fun ClaimDraftDto.toDomain() =
    ClaimForm(
        policyId = policyId,
        consentHealth = consentHealth,
        consentHospital = consentHospital,
        mainType = mainType,
        subType = subType,
        cause = cause,
        hospital = hospital,
        otherHospital = otherHospital,
        otherHospitalName = otherHospitalName,
        admitDate = admitDate,
        dischargeDate = dischargeDate,
        amount = amount,
        payout = PayoutMethod.entries.firstOrNull { it.name == payout } ?: PayoutMethod.Transfer,
        bank = bank,
        accountName = accountName,
        accountNumber = accountNumber,
        attachments =
            attachments.entries
                .mapNotNull { (slot, files) ->
                    AttachmentSlot.entries.firstOrNull { it.name == slot }?.let { known ->
                        known to files.map { ClaimAttachment(it.id, it.name, it.mimeType, it.sizeBytes) }
                    }
                }.toMap(),
        certified = certified,
    )

/** SQLDelight (encrypted) storage; core:database owns the schema. */
internal class SqlClaimDraftLocalDataSource(
    private val db: DatabaseProvider,
    private val io: CoroutineDispatcher,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : ClaimDraftLocalDataSource {
    override suspend fun load(customerId: String): ClaimDraft? {
        val queries = db.database().claimDraftQueries
        val row = withContext(io) { queries.selectDraft(customerId).executeAsOneOrNull() } ?: return null
        // A draft this build cannot read (older schema) counts as no draft.
        val dto = runCatching { json.decodeFromString(ClaimDraftDto.serializer(), row.payload) }.getOrNull()
        return dto?.let { ClaimDraft(it.toDomain(), row.saved_at) }
    }

    override suspend fun save(customerId: String, form: ClaimForm, savedAtMillis: Long) {
        val queries = db.database().claimDraftQueries
        val payload = json.encodeToString(ClaimDraftDto.serializer(), form.toDto())
        withContext(io) { queries.upsertDraft(customerId, payload, savedAtMillis) }
    }

    override suspend fun delete(customerId: String) {
        val queries = db.database().claimDraftQueries
        withContext(io) { queries.deleteDraft(customerId) }
    }
}
