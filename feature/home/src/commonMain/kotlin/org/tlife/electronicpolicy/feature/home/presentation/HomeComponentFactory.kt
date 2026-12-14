package org.tlife.electronicpolicy.feature.home.presentation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.navigation.MainNav
import org.tlife.electronicpolicy.core.navigation.UnreadCountSource
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetHistoryCountsUseCase
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetHomeSummaryUseCase
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetPromoContentsUseCase
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeComponent
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeStoreFactory
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubComponent
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubStoreFactory
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/** The feature's public entry point: :shared creates the Home screen through this (bound in Koin). */
interface HomeComponentFactory {
    fun home(componentContext: ComponentContext, nav: MainNav): HomeComponent

    fun historyHub(componentContext: ComponentContext, nav: MainNav): HistoryHubComponent
}

internal class DefaultHomeComponentFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val clock: Clock,
    private val unreadCount: UnreadCountSource,
    private val getSummary: GetHomeSummaryUseCase,
    private val getPromos: GetPromoContentsUseCase,
    private val getHistoryCounts: GetHistoryCountsUseCase,
) : HomeComponentFactory {
    override fun home(componentContext: ComponentContext, nav: MainNav): HomeComponent =
        HomeComponent(
            componentContext,
            HomeStoreFactory(storeFactory, session, mainContext, clock, unreadCount, getSummary, getPromos),
            nav,
        )

    override fun historyHub(componentContext: ComponentContext, nav: MainNav): HistoryHubComponent =
        HistoryHubComponent(
            componentContext,
            HistoryHubStoreFactory(storeFactory, session, mainContext, getHistoryCounts),
            nav,
        )
}
