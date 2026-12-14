package org.tlife.electronicpolicy.feature.claim.domain.model

/** A policy the customer can claim on (V6 17): in force, with health / accident cover. */
internal data class ClaimablePolicy(
    val id: String,
    val plan: String,
    val typeName: String,
    val number: String,
    val certificate: String?,
    val insuredName: String,
) {
    /** `7200056789` or `GL-880021 / 000154`. */
    val numberText: String get() = if (certificate == null) number else "$number / $certificate"
}

/** [cap] is the limit of this sub type in baht; null = "by the policy terms". */
internal data class ClaimSubType(val name: String, val cap: Double?)

internal data class ClaimMainType(val name: String, val subTypes: List<ClaimSubType>)

/** Lists the backend owns: claim types with their limits, hospitals and banks. */
internal data class ClaimCatalog(
    val types: List<ClaimMainType>,
    val hospitals: List<String>,
    val banks: List<String>,
) {
    fun subTypesOf(main: String): List<ClaimSubType> = types.firstOrNull { it.name == main }?.subTypes.orEmpty()

    fun capOf(main: String, sub: String): Double? = subTypesOf(main).firstOrNull { it.name == sub }?.cap
}

internal enum class PayoutMethod { Transfer, Cheque }

/** Which document box a file belongs to. */
internal enum class AttachmentSlot { BankBook, Receipt, MedicalCert, Other }

/** A file picked for the claim. The bytes stay in the attachment store under [id]. */
internal data class ClaimAttachment(val id: String, val name: String, val mimeType: String, val sizeBytes: Long)

/** The wizard's form. Text fields stay as typed; the validator decides what is acceptable. Dates are ISO yyyy-MM-dd. */
internal data class ClaimForm(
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
    val payout: PayoutMethod = PayoutMethod.Transfer,
    val bank: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val attachments: Map<AttachmentSlot, List<ClaimAttachment>> = emptyMap(),
    val certified: Boolean = false,
) {
    fun files(slot: AttachmentSlot): List<ClaimAttachment> = attachments[slot].orEmpty()

    val hospitalName: String get() = if (otherHospital) otherHospitalName.trim() else hospital

    val amountValue: Double? get() = amount.toDoubleOrNull()

    /** Every file that will be sent: the bank book only counts when the money is transferred. */
    val filesToSend: List<Pair<AttachmentSlot, ClaimAttachment>>
        get() =
            attachments
                .filterKeys { it != AttachmentSlot.BankBook || payout == PayoutMethod.Transfer }
                .flatMap { (slot, list) -> list.map { slot to it } }

    /** Every attachment id this form refers to (what the draft keeps in the store). */
    val attachmentIds: Set<String> get() =
        attachments.values
            .flatten()
            .map { it.id }
            .toSet()
}

/** A saved draft. It lives 30 days from [savedAtMillis]. */
internal data class ClaimDraft(val form: ClaimForm, val savedAtMillis: Long)

/** The sent-OTP the customer confirms the claim with. */
internal data class OtpChallenge(val reference: String, val resendAfterSeconds: Int)

internal enum class ClaimStatus { Received, MoreDocuments, InProgress, Approved, Rejected, Paid }

internal data class ClaimSummary(
    val no: String,
    val status: ClaimStatus,
    val subType: String,
    val admitDate: String,
    val hospital: String,
    val amount: Double,
    val paid: Double?,
)

internal data class ClaimDetail(
    val summary: ClaimSummary,
    val policyNumber: String,
    val mainType: String,
    val receivedDate: String,
    val payDate: String?,
    val payType: PayoutMethod?,
    val bank: String?,
    /** Already masked by the mapper: the full number never reaches the UI. */
    val maskedAccount: String?,
    val requestedDocuments: List<String>,
    val rejectReason: String?,
)

/** What the customer gets after sending a claim. */
internal data class ClaimReceipt(
    val no: String,
    val submittedAt: String,
    val policyNumber: String,
    val subType: String,
    val amount: Double,
    val status: ClaimStatus,
    val email: String?,
)

/** One page of the history; [nextPage] is null on the last one. */
internal data class ClaimPage(val items: List<ClaimSummary>, val nextPage: Int?)
