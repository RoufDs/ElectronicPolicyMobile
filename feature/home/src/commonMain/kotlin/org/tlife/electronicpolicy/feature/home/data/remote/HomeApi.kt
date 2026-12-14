package org.tlife.electronicpolicy.feature.home.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.feature.home.data.remote.dto.HistoryCountsDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.HomeSummaryDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.PromoListDto

internal class HomeApi(private val client: HttpClient) {
    suspend fun summary(): AppResult<HomeSummaryDto> = safeApiCall { client.get(SUMMARY) }

    suspend fun promotions(): AppResult<PromoListDto> = safeApiCall { client.get(PROMOTIONS) }

    suspend fun historyCounts(): AppResult<HistoryCountsDto> = safeApiCall { client.get(HISTORY_COUNTS) }

    companion object {
        // Proposed routes, to confirm with API Core.
        const val SUMMARY = "home/summary"
        const val PROMOTIONS = "contents/promotions"
        const val HISTORY_COUNTS = "home/history-counts"
    }
}
