package org.tlife.electronicpolicy.feature.payment.data.remote.dto

import kotlinx.serialization.Serializable

// Proposed shapes, pending API Core. Values that may be missing have defaults so a newer backend cannot break parsing.
// Dates are ISO (yyyy-MM-dd, Gregorian); amounts are decimal baht, like the claim and home DTOs.

@Serializable
internal data class DueListDto(val items: List<DueBillDto> = emptyList())

@Serializable
internal data class DueBillDto(
    val policyNo: String,
    val planName: String = "",
    val dueDate: String = "",
    val year: Int = 0,
    val instalment: Int = 0,
    val amount: Double = 0.0,
)

@Serializable
internal data class BillQrRequestDto(val policyNo: String)

@Serializable
internal data class BillQrDto(
    val payload: String,
    val payeeName: String = "",
    val ref1: String = "",
    val ref2: String = "",
    val amount: Double = 0.0,
    val expiresAt: String = "",
)

@Serializable
internal data class MockScanRequestDto(val policyNo: String)

@Serializable
internal data class PaymentHistoryDto(val items: List<PaymentDto> = emptyList())

@Serializable
internal data class PaymentDto(
    val id: String,
    val policyNo: String,
    val paidDate: String = "",
    val year: Int = 0,
    val instalment: Int = 0,
    val amount: Double = 0.0,
)
