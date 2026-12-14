package org.tlife.electronicpolicy.feature.home.presentation.home

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.common.format.DayPeriod
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.navigation.MainTab
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.home.domain.model.PromoTag

/** The ten tiles of "บริการ", in display order. */
enum class HomeService { MyPolicies, Claim, Pay, Change, History, Certificate, Hospitals, Buy, Contact, Settings }

enum class TodoKind { DuePremium, ClaimDocuments }

/** V6 10: the page after login. */
interface HomeStore : Store<HomeStore.Intent, HomeStore.State, HomeStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        data class OpenService(val service: HomeService) : Intent

        data object OpenPay : Intent

        data object OpenNotifications : Intent

        data object OpenSettings : Intent

        data class OpenTodo(val kind: TodoKind) : Intent

        data object OpenPromo : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val content: HomeContent? = null,
        val promos: List<PromoUi> = emptyList(),
        val unread: Int = 0,
    )

    sealed interface Label {
        data class OpenTab(val tab: MainTab) : Label

        data class OpenDestination(val destination: Destination) : Label
    }
}

/** Everything the hero and summary card show, already formatted. */
data class HomeContent(
    val dayPeriod: DayPeriod,
    val displayName: String,
    val initial: String,
    val policyCount: Int,
    val activeCount: Int,
    val nextDue: NextDueUi?,
    val todos: List<TodoUi>,
)

data class NextDueUi(val dateText: String, val amountText: String)

/** [dateText] and [amountText] are set for premiums, [claimNo] for claim documents. */
data class TodoUi(
    val kind: TodoKind,
    val dateText: String = "",
    val policyNumber: String = "",
    val amountText: String = "",
    val claimNo: String = "",
)

data class PromoUi(val id: String, val text: String, val tag: PromoTag)

internal sealed interface HomeMsg {
    data object Loading : HomeMsg

    data class Loaded(val content: HomeContent) : HomeMsg

    data class Failed(val error: ErrorUi) : HomeMsg

    data class Promos(val items: List<PromoUi>) : HomeMsg

    data class Unread(val count: Int) : HomeMsg
}

internal object HomeReducer : Reducer<HomeStore.State, HomeMsg> {
    override fun HomeStore.State.reduce(msg: HomeMsg): HomeStore.State =
        when (msg) {
            HomeMsg.Loading -> copy(isLoading = true, error = null)
            is HomeMsg.Loaded -> copy(isLoading = false, error = null, content = msg.content)
            is HomeMsg.Failed -> copy(isLoading = false, error = msg.error)
            is HomeMsg.Promos -> copy(promos = msg.items)
            is HomeMsg.Unread -> copy(unread = msg.count)
        }
}
