package org.tlife.electronicpolicy.feature.home.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.home.domain.model.HistoryCounts
import org.tlife.electronicpolicy.feature.home.domain.model.HomeSummary
import org.tlife.electronicpolicy.feature.home.domain.model.PromoContent

/** Read-only data of the Home page. Not cached: due dates and to-dos change often and must be current. */
internal interface HomeRepository {
    suspend fun getSummary(): AppResult<HomeSummary>

    suspend fun getPromos(): AppResult<List<PromoContent>>

    suspend fun getHistoryCounts(): AppResult<HistoryCounts>
}
