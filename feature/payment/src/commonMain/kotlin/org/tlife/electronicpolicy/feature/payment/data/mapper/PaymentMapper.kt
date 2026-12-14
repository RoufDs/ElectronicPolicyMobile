package org.tlife.electronicpolicy.feature.payment.data.mapper

import org.tlife.electronicpolicy.feature.payment.data.remote.dto.BillQrDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.DueBillDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.PaymentDto
import org.tlife.electronicpolicy.feature.payment.domain.model.BillQr
import org.tlife.electronicpolicy.feature.payment.domain.model.DueBill
import org.tlife.electronicpolicy.feature.payment.domain.model.PaidPayment

internal fun DueBillDto.toDomain() = DueBill(policyNo, planName, dueDate, year, instalment, amount)

internal fun BillQrDto.toDomain() = BillQr(payload, payeeName, ref1, ref2, amount, expiresAt)

/** Newest first, whatever order the backend used. */
internal fun List<PaymentDto>.toDomainNewestFirst(): List<PaidPayment> =
    map { PaidPayment(it.id, it.policyNo, it.paidDate, it.year, it.instalment, it.amount) }
        .sortedByDescending { it.paidDate }
