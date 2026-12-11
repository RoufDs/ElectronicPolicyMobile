package org.tlife.electronicpolicy.feature.consent.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.repository.ConsentRepository

internal class GetPendingConsentsUseCase(
    private val repository: ConsentRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, List<ConsentDocument>>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<List<ConsentDocument>> = repository.getPendingDocuments()
}

internal class SaveMarketingOptInUseCase(
    private val repository: ConsentRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Boolean, Unit>(dispatcher) {
    override suspend fun execute(params: Boolean): AppResult<Unit> = repository.saveMarketingOptIn(params)
}

internal class AcceptConsentUseCase(
    private val repository: ConsentRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<ConsentDocument, Unit>(dispatcher) {
    override suspend fun execute(params: ConsentDocument): AppResult<Unit> = repository.accept(params)
}
