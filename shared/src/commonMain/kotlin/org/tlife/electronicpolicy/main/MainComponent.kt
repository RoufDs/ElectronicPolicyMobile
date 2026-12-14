package org.tlife.electronicpolicy.main

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.bringToFront
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.navigation.MainNav
import org.tlife.electronicpolicy.core.navigation.MainTab
import org.tlife.electronicpolicy.core.navigation.UnreadCountSource
import org.tlife.electronicpolicy.feature.change.presentation.ChangeComponentFactory
import org.tlife.electronicpolicy.feature.claim.presentation.ClaimComponentFactory
import org.tlife.electronicpolicy.feature.consent.presentation.terms.TermsComponentFactory
import org.tlife.electronicpolicy.feature.contact.presentation.ContactComponentFactory
import org.tlife.electronicpolicy.feature.home.presentation.HomeComponentFactory
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeComponent
import org.tlife.electronicpolicy.feature.notification.presentation.NotificationComponentFactory
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxComponent
import org.tlife.electronicpolicy.feature.payment.presentation.PaymentComponentFactory
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyComponentFactory
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesComponent
import org.tlife.electronicpolicy.feature.settings.presentation.SettingsComponentFactory

/** What the tab host needs from the features; bound once in Koin so tests can build it from the graph. */
internal class MainDependencies(
    val home: HomeComponentFactory,
    val policy: PolicyComponentFactory,
    val notification: NotificationComponentFactory,
    val unreadCount: UnreadCountSource,
    val claim: ClaimComponentFactory,
    val change: ChangeComponentFactory,
    val payment: PaymentComponentFactory,
    val settings: SettingsComponentFactory,
    val contact: ContactComponentFactory,
    val terms: TermsComponentFactory,
)

/**
 * The signed-in shell: Home / Policies / Inbox are tabs kept alive in one stack (`bringToFront`, so switching
 * tabs keeps each tab's state). Contact and Settings open as screens pushed over Main.
 */
class MainComponent internal constructor(
    componentContext: ComponentContext,
    private val nav: MainNav,
    private val dependencies: MainDependencies,
) : ComponentContext by componentContext {
    private val navigation = StackNavigation<Config>()
    private val scope = coroutineScope()
    private val unreadState = MutableStateFlow(0)

    val stack: Value<ChildStack<*, Child>> =
        childStack(
            source = navigation,
            serializer = Config.serializer(),
            initialConfiguration = Config.Home,
            handleBackButton = false,
            childFactory = ::child,
        )

    /** Unread notifications, for the badge on the Inbox tab. */
    val unread: StateFlow<Int> = unreadState

    init {
        scope.launch { dependencies.unreadCount.observe().collect { unreadState.value = it } }
    }

    val selectedTab: MainTab
        get() =
            when (stack.value.active.configuration as? Config) {
                Config.Policies -> MainTab.Policies
                Config.Inbox -> MainTab.Inbox
                else -> MainTab.Home
            }

    fun select(tab: MainTab) {
        navigation.bringToFront(
            when (tab) {
                MainTab.Home -> Config.Home
                MainTab.Policies -> Config.Policies
                MainTab.Inbox -> Config.Inbox
            },
        )
    }

    fun openContact() = nav.open(Destination.Contact)

    fun openSettings() = nav.open(Destination.Settings)

    private fun child(config: Config, context: ComponentContext): Child =
        when (config) {
            Config.Home -> Child.Home(dependencies.home.home(context, nav))
            Config.Policies -> Child.Policies(dependencies.policy.policies(context, nav))
            Config.Inbox -> Child.Inbox(dependencies.notification.inbox(context, nav))
        }

    sealed interface Child {
        class Home(val component: HomeComponent) : Child

        class Policies(val component: PoliciesComponent) : Child

        class Inbox(val component: InboxComponent) : Child
    }

    @Serializable
    private sealed interface Config {
        @Serializable data object Home : Config

        @Serializable data object Policies : Config

        @Serializable data object Inbox : Config
    }
}
