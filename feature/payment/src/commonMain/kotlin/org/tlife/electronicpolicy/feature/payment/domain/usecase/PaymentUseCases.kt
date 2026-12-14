package org.tlife.electronicpolicy.feature.payment.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.feature.payment.domain.model.BillQr
import org.tlife.electronicpolicy.feature.payment.domain.model.DueBill
import org.tlife.electronicpolicy.feature.payment.domain.model.PaidPayment
import org.tlife.electronicpolicy.feature.payment.domain.repository.PaymentRepository

internal class GetDueBillsUseCase(
    private val repository: PaymentRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, List<DueBill>>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.dueBills()
}

internal class CreateBillQrUseCase(
    private val repository: PaymentRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, BillQr>(dispatcher) {
    override suspend fun execute(params: String) = repository.createBillQr(params)
}

internal class SimulateScanUseCase(
    private val repository: PaymentRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Unit>(dispatcher) {
    override suspend fun execute(params: String) = repository.simulateScan(params)
}

internal class GetPaymentHistoryUseCase(
    private val repository: PaymentRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, List<PaidPayment>>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.history()
}
