package org.tlife.electronicpolicy.feature.home.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.feature.home.domain.model.HistoryCounts
import org.tlife.electronicpolicy.feature.home.domain.model.HomeSummary
import org.tlife.electronicpolicy.feature.home.domain.model.PromoContent
import org.tlife.electronicpolicy.feature.home.domain.repository.HomeRepository

internal class GetHomeSummaryUseCase(
    private val repository: HomeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, HomeSummary>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<HomeSummary> = repository.getSummary()
}

internal class GetPromoContentsUseCase(
    private val repository: HomeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, List<PromoContent>>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<List<PromoContent>> = repository.getPromos()
}

internal class GetHistoryCountsUseCase(
    private val repository: HomeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, HistoryCounts>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<HistoryCounts> = repository.getHistoryCounts()
}
