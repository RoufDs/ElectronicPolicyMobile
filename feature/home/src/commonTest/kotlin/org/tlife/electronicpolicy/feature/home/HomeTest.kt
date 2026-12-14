package org.tlife.electronicpolicy.feature.home

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.format.DayPeriod
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.home.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.home.data.remote.HomeApi
import org.tlife.electronicpolicy.feature.home.data.remote.dto.HomeSummaryDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.PromoDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.TodoDto
import org.tlife.electronicpolicy.feature.home.data.remote.mock.HomeMockRoutes
import org.tlife.electronicpolicy.feature.home.data.repository.HomeRepositoryImpl
import org.tlife.electronicpolicy.feature.home.domain.model.PromoTag
import org.tlife.electronicpolicy.feature.home.domain.model.Todo
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeContent
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeMsg
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeReducer
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeStore
import org.tlife.electronicpolicy.feature.home.presentation.home.PromoUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeTest {
    private val repository = HomeRepositoryImpl(HomeApi(mockHttpClient(HomeMockRoutes())))

    @Test
    fun summaryComesFromTheDemoBackend() =
        runTest {
            val summary = assertIs<AppResult.Success<*>>(repository.getSummary()).data
            summary as org.tlife.electronicpolicy.feature.home.domain.model.HomeSummary
            assertEquals(5, summary.policyCount)
            assertEquals(4, summary.activeCount)
            assertEquals("2026-12-15", summary.nextDue?.dueDate)
            assertEquals(2, summary.todos.size)
        }

    @Test
    fun promosMapTheirTag() =
        runTest {
            val promos =
                assertIs<AppResult.Success<List<org.tlife.electronicpolicy.feature.home.domain.model.PromoContent>>>(
                    repository.getPromos(),
                ).data
            assertEquals(listOf(PromoTag.Health, PromoTag.Tax, PromoTag.New), promos.map { it.tag })
        }

    @Test
    fun unknownTodoTypesAreSkippedSoANewerBackendCannotBreakHome() {
        val summary =
            HomeSummaryDto(
                todos =
                    listOf(
                        TodoDto(type = "DUE_PREMIUM", dueDate = "2026-12-15", amount = 1.0),
                        TodoDto(type = "SOMETHING_NEW"),
                    ),
            ).toDomain()
        assertEquals(1, summary.todos.size)
        assertIs<Todo.DuePremium>(summary.todos.single())
        assertNull(summary.nextDue)
    }

    @Test
    fun unknownPromoTagFallsBackToNew() {
        assertEquals(PromoTag.New, PromoDto("x", "t", "WHATEVER").toDomain().tag)
    }

    private fun HomeStore.State.reduce(msg: HomeMsg) = with(HomeReducer) { reduce(msg) }

    @Test
    fun reducerLoadsFailsAndKeepsContent() {
        val content = HomeContent(DayPeriod.Morning, "สมชาย ใจดี", "ส", 5, 4, null, emptyList())
        val loaded = HomeStore.State().reduce(HomeMsg.Loaded(content))
        assertFalse(loaded.isLoading)
        assertEquals(content, loaded.content)
        val failed = loaded.reduce(HomeMsg.Failed(AppError.NoInternet.toErrorUi()))
        assertNotNull(failed.error)
        assertEquals(content, failed.content)
        assertNull(failed.reduce(HomeMsg.Loading).error)
    }

    @Test
    fun reducerStoresUnreadCountAndPromos() {
        val state =
            HomeStore
                .State()
                .reduce(
                    HomeMsg.Unread(3),
                ).reduce(HomeMsg.Promos(listOf(PromoUi("n1", "t", PromoTag.Tax))))
        assertEquals(3, state.unread)
        assertTrue(state.promos.isNotEmpty())
    }
}
