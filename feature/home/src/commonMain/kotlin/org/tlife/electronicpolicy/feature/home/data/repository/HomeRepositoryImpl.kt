package org.tlife.electronicpolicy.feature.home.data.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.feature.home.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.home.data.remote.HomeApi
import org.tlife.electronicpolicy.feature.home.domain.model.HistoryCounts
import org.tlife.electronicpolicy.feature.home.domain.model.HomeSummary
import org.tlife.electronicpolicy.feature.home.domain.model.PromoContent
import org.tlife.electronicpolicy.feature.home.domain.repository.HomeRepository

internal class HomeRepositoryImpl(private val api: HomeApi) : HomeRepository {
    override suspend fun getSummary(): AppResult<HomeSummary> = api.summary().map { it.toDomain() }

    override suspend fun getPromos(): AppResult<List<PromoContent>> =
        api.promotions().map { dto -> dto.items.map { it.toDomain() } }

    override suspend fun getHistoryCounts(): AppResult<HistoryCounts> =
        api.historyCounts().map { HistoryCounts(it.claims, it.changes, it.payments) }
}
