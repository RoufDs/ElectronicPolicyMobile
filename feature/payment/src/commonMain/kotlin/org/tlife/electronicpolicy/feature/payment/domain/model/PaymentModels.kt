package org.tlife.electronicpolicy.feature.payment.domain.model

/** A renewal premium that is due: [dueDate] is an ISO date (yyyy-MM-dd), [amount] is in baht. */
internal data class DueBill(
    val policyNo: String,
    val planName: String,
    val dueDate: String,
    val year: Int,
    val instalment: Int,
    val amount: Double,
)

/** The Bill Payment QR of a due bill: [payload] is the string the QR encodes, [expiresAt] an ISO date. */
internal data class BillQr(
    val payload: String,
    val payeeName: String,
    val ref1: String,
    val ref2: String,
    val amount: Double,
    val expiresAt: String,
)

/** A premium that was paid: [paidDate] is an ISO date. */
internal data class PaidPayment(
    val id: String,
    val policyNo: String,
    val paidDate: String,
    val year: Int,
    val instalment: Int,
    val amount: Double,
)
