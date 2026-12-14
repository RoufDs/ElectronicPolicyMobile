package org.tlife.electronicpolicy.feature.home.presentation.home

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.format.dayPeriodOf
import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.navigation.MainTab
import org.tlife.electronicpolicy.core.navigation.UnreadCountSource
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.home.domain.model.HomeSummary
import org.tlife.electronicpolicy.feature.home.domain.model.Todo
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetHomeSummaryUseCase
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetPromoContentsUseCase
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

internal class HomeStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val clock: Clock,
    private val unreadCount: UnreadCountSource,
    private val getSummary: GetHomeSummaryUseCase,
    private val getPromos: GetPromoContentsUseCase,
) {
    fun create(): HomeStore =
        object :
            HomeStore,
            Store<HomeStore.Intent, HomeStore.State, HomeStore.Label> by storeFactory.create(
                name = "HomeStore",
                initialState = HomeStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = HomeReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<HomeStore.Intent, Unit, HomeStore.State, HomeMsg, HomeStore.Label>(session, mainContext) {
        override fun executeAction(action: Unit) {
            scope.launch { unreadCount.observe().collect { dispatch(HomeMsg.Unread(it)) } }
            load()
        }

        override fun executeIntent(intent: HomeStore.Intent) {
            when (intent) {
                HomeStore.Intent.Retry -> load()
                is HomeStore.Intent.OpenService -> publish(intent.service.toLabel())
                HomeStore.Intent.OpenPay -> publish(HomeStore.Label.OpenDestination(Destination.Pay))
                HomeStore.Intent.OpenNotifications -> publish(HomeStore.Label.OpenTab(MainTab.Inbox))
                HomeStore.Intent.OpenSettings -> publish(HomeStore.Label.OpenDestination(Destination.Settings))
                is HomeStore.Intent.OpenTodo -> publish(HomeStore.Label.OpenDestination(intent.kind.destination()))
                HomeStore.Intent.OpenPromo -> publish(HomeStore.Label.OpenDestination(Destination.News))
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(HomeMsg.Loading) },
                onError = { dispatch(HomeMsg.Failed(it.toErrorUi())) },
                block = { getSummary(Unit) },
            ) { dispatch(HomeMsg.Loaded(it.toContent())) }
            // The news strip is optional: when it cannot be loaded the section is simply left out.
            launchResult(block = { getPromos(Unit) }) { items ->
                dispatch(HomeMsg.Promos(items.map { PromoUi(it.id, it.text, it.tag) }))
            }
        }

        private fun HomeSummary.toContent() =
            HomeContent(
                dayPeriod = dayPeriodOf(clock.now()),
                displayName = "$firstName $lastName".trim(),
                initial = firstName.take(1),
                policyCount = policyCount,
                activeCount = activeCount,
                nextDue = nextDue?.let { NextDueUi(formatThaiDate(it.dueDate), formatMoney(it.amount)) },
                todos =
                    todos.map { todo ->
                        when (todo) {
                            is Todo.DuePremium -> {
                                TodoUi(
                                    kind = TodoKind.DuePremium,
                                    dateText = formatThaiDate(todo.bill.dueDate),
                                    policyNumber = todo.bill.policyNumber,
                                    amountText = formatMoney(todo.bill.amount),
                                )
                            }

                            is Todo.ClaimDocuments -> {
                                TodoUi(kind = TodoKind.ClaimDocuments, claimNo = todo.claimNo)
                            }
                        }
                    },
            )
    }
}

private fun HomeService.toLabel(): HomeStore.Label =
    when (this) {
        HomeService.MyPolicies -> HomeStore.Label.OpenTab(MainTab.Policies)
        HomeService.Claim -> HomeStore.Label.OpenDestination(Destination.Claim)
        HomeService.Pay -> HomeStore.Label.OpenDestination(Destination.Pay)
        HomeService.Change -> HomeStore.Label.OpenDestination(Destination.ChangeInfo)
        HomeService.History -> HomeStore.Label.OpenDestination(Destination.History)
        HomeService.Certificate -> HomeStore.Label.OpenDestination(Destination.Certificate)
        HomeService.Hospitals -> HomeStore.Label.OpenDestination(Destination.Hospitals)
        HomeService.Buy -> HomeStore.Label.OpenDestination(Destination.BuyOnline)
        HomeService.Contact -> HomeStore.Label.OpenDestination(Destination.Contact)
        HomeService.Settings -> HomeStore.Label.OpenDestination(Destination.Settings)
    }

private fun TodoKind.destination(): Destination =
    when (this) {
        TodoKind.DuePremium -> Destination.Pay
        TodoKind.ClaimDocuments -> Destination.ClaimHistory
    }
