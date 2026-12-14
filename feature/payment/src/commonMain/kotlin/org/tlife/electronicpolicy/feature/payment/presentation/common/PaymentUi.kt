package org.tlife.electronicpolicy.feature.payment.presentation.common

import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.feature.payment.domain.model.BillQr
import org.tlife.electronicpolicy.feature.payment.domain.model.DueBill
import org.tlife.electronicpolicy.feature.payment.domain.model.PaidPayment

/** A due premium, ready to draw: date and money are formatted already (the screen adds the "บาท" unit). */
internal data class DueBillUi(
    val policyNo: String,
    val planName: String,
    val dueText: String,
    val year: Int,
    val instalment: Int,
    val amountText: String,
)

internal data class BillQrUi(
    val payload: String,
    val payeeName: String,
    val ref1: String,
    val ref2: String,
    val amountText: String,
    val expiresText: String,
)

internal data class PaidUi(
    val id: String,
    val policyNo: String,
    val paidText: String,
    val year: Int,
    val instalment: Int,
    val amountText: String,
)

internal fun DueBill.toUi() =
    DueBillUi(
        policyNo,
        planName,
        formatThaiDate(dueDate),
        year,
        instalment,
        formatMoney(amount),
    )

internal fun BillQr.toUi() = BillQrUi(payload, payeeName, ref1, ref2, formatMoney(amount), formatThaiDate(expiresAt))

internal fun PaidPayment.toUi() = PaidUi(id, policyNo, formatThaiDate(paidDate), year, instalment, formatMoney(amount))
