package org.tlife.electronicpolicy.feature.home

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.home.data.remote.HomeApi
import org.tlife.electronicpolicy.feature.home.data.remote.mock.HomeMockRoutes
import org.tlife.electronicpolicy.feature.home.data.repository.HomeRepositoryImpl
import org.tlife.electronicpolicy.feature.home.domain.model.HistoryCounts
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubMsg
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubReducer
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubStore
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HistoryHubTest {
    private fun HistoryHubStore.State.reduce(msg: HistoryHubMsg) = with(HistoryHubReducer) { reduce(msg) }

    @Test
    fun demoBackendReportsTheCountsOfTheThreeHistories() =
        runTest {
            val repository = HomeRepositoryImpl(HomeApi(mockHttpClient(HomeMockRoutes())))
            val counts = assertIs<AppResult.Success<HistoryCounts>>(repository.getHistoryCounts()).data
            assertEquals(HistoryCounts(claims = 4, changes = 2, payments = 3), counts)
        }

    @Test
    fun reducerLoadsAndKeepsCountsWhenARefreshFails() {
        val counts = mapOf(HistoryKind.Claim to 4, HistoryKind.Change to 2, HistoryKind.Pay to 3)
        val loaded = HistoryHubStore.State().reduce(HistoryHubMsg.Loaded(counts))
        assertFalse(loaded.isLoading)
        assertEquals(counts, loaded.counts)
        val failed = loaded.reduce(HistoryHubMsg.Failed(AppError.NoInternet.toErrorUi()))
        assertNotNull(failed.error)
        assertEquals(counts, failed.counts)
        assertNull(failed.reduce(HistoryHubMsg.Loading).error)
    }
}
