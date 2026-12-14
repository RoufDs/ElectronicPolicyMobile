package org.tlife.electronicpolicy.feature.policy.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class PolicyListDto(val items: List<PolicyDto> = emptyList())

/**
 * Proposed shapes, pending API Core. [type] is OL / IPA / GL / GMRTA, [status] is IN_FORCE / ENDED. Text such as
 * [PolicyDetailDto.term] or [PaymentDto.mode] is display text the backend localises. Everything that can be missing
 * has a default, so an older or newer backend never breaks decoding (and the saved copy keeps decoding).
 */
@Serializable
internal data class PolicyDto(
    val id: String,
    val type: String = "",
    val typeName: String = "",
    val plan: String = "",
    val number: String = "",
    val certificate: String? = null,
    val insuredName: String = "",
    val holder: String? = null,
    val coverages: List<String> = emptyList(),
    val sumAssured: Double = 0.0,
    val medicalLimit: String? = null,
    val startDate: String = "",
    val endDate: String = "",
    val status: String = "",
    val billPayment: Boolean = false,
)

@Serializable
internal data class PolicyDetailDto(
    val policy: PolicyDto,
    val term: String = "",
    val payTerm: String = "",
    val taxRight: String = "",
    val agentName: String = "",
    val payer: String? = null,
    val family: List<String> = emptyList(),
    val beneficiaries: List<BeneficiaryDto> = emptyList(),
    val riders: List<RiderDto> = emptyList(),
    val payment: PaymentDto? = null,
)

@Serializable
internal data class BeneficiaryDto(val name: String = "", val relation: String = "", val percent: Int = 0)

@Serializable
internal data class RiderDto(
    val name: String = "",
    val sumAssured: Double = 0.0,
    val premium: Double? = null,
    val endDate: String = "",
)

@Serializable
internal data class PaymentDto(
    val premium: Double = 0.0,
    val mode: String = "",
    val channel: String = "",
    val nextDue: String = "",
)

@Serializable
internal data class PolicyDocumentDto(val fileName: String = "", val passwordExample: String = "")
