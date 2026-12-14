package org.tlife.electronicpolicy.feature.claim.data.remote.dto

import kotlinx.serialization.Serializable

// Proposed shapes, pending API Core. Values that may be missing have defaults so a newer backend cannot break parsing.

@Serializable
internal data class EligiblePoliciesDto(val items: List<EligiblePolicyDto> = emptyList())

@Serializable
internal data class EligiblePolicyDto(
    val id: String,
    val plan: String = "",
    val typeName: String = "",
    val number: String = "",
    val certificate: String? = null,
    val insuredName: String = "",
)

@Serializable
internal data class CatalogDto(
    val types: List<MainTypeDto> = emptyList(),
    val hospitals: List<String> = emptyList(),
    val banks: List<String> = emptyList(),
)

@Serializable
internal data class MainTypeDto(val name: String, val subTypes: List<SubTypeDto> = emptyList())

@Serializable
internal data class SubTypeDto(val name: String, val cap: Double? = null)

@Serializable
internal data class OtpChallengeDto(val reference: String, val resendAfterSec: Int = 60)

@Serializable
internal data class VerifyClaimOtpRequestDto(val reference: String, val otp: String)

@Serializable
internal data class ClaimOtpTokenDto(val token: String)

@Serializable
internal data class UploadUrlRequestDto(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val slot: String,
)

/** [url] is a pre-signed storage URL; [blobId] names the stored file in the claim request. */
@Serializable
internal data class UploadUrlDto(val blobId: String, val url: String)

@Serializable
internal data class AttachmentRefDto(val blobId: String, val slot: String, val fileName: String, val mimeType: String)

@Serializable
internal data class SubmitClaimRequestDto(
    val otpToken: String,
    val policyId: String,
    val mainType: String,
    val subType: String,
    val cause: String,
    val hospital: String,
    val admitDate: String,
    val dischargeDate: String,
    val amount: Double,
    val payout: String,
    val bank: String? = null,
    val accountName: String? = null,
    val accountNumber: String? = null,
    val attachments: List<AttachmentRefDto> = emptyList(),
)

@Serializable
internal data class ClaimReceiptDto(
    val no: String,
    val submittedAt: String = "",
    val policyNumber: String = "",
    val subType: String = "",
    val amount: Double = 0.0,
    val status: String = "",
    val email: String? = null,
)

@Serializable
internal data class ClaimListDto(val items: List<ClaimSummaryDto> = emptyList(), val nextPage: Int? = null)

@Serializable
internal data class ClaimSummaryDto(
    val no: String,
    val status: String = "",
    val subType: String = "",
    val admitDate: String = "",
    val hospital: String = "",
    val amount: Double = 0.0,
    val paid: Double? = null,
)

@Serializable
internal data class ClaimDetailDto(
    val summary: ClaimSummaryDto,
    val policyNumber: String = "",
    val mainType: String = "",
    val receivedDate: String = "",
    val payDate: String? = null,
    val payout: String? = null,
    val bank: String? = null,
    val accountNumber: String? = null,
    val requestedDocuments: List<String> = emptyList(),
    val rejectReason: String? = null,
)

@Serializable
internal data class SendDocumentsRequestDto(val attachments: List<AttachmentRefDto>)
