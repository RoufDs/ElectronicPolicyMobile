package org.tlife.electronicpolicy.main.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.BottomTabBar
import org.tlife.electronicpolicy.core.designsystem.component.TabItem
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.navigation.MainTab
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.tab_contact
import org.tlife.electronicpolicy.core.resources.tab_home
import org.tlife.electronicpolicy.core.resources.tab_inbox
import org.tlife.electronicpolicy.core.resources.tab_policies
import org.tlife.electronicpolicy.core.resources.tab_settings
import org.tlife.electronicpolicy.core.resources.tab_unread_description
import org.tlife.electronicpolicy.feature.home.presentation.home.ui.HomeContent
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.ui.InboxContent
import org.tlife.electronicpolicy.feature.policy.presentation.policies.ui.PoliciesContent
import org.tlife.electronicpolicy.main.MainComponent

private const val CONTACT_INDEX = 3
private const val SETTINGS_INDEX = 4

/** Tab content with the floating tab bar on top (V6 `.tabbar`). */
@Composable
internal fun MainScreen(component: MainComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    val unread by component.unread.collectAsState()
    // Reading the stack above makes this recompose whenever the active tab changes.
    val selected = remember(stack) { component.selectedTab }
    val unreadText = if (unread > 0) stringResource(Res.string.tab_unread_description, unread) else null
    val items =
        listOf(
            TabItem(stringResource(Res.string.tab_home), TLifeFilledIcons.Home),
            TabItem(stringResource(Res.string.tab_policies), TLifeFilledIcons.Policy),
            TabItem(stringResource(Res.string.tab_inbox), TLifeFilledIcons.Bell, unread, unreadText),
            TabItem(stringResource(Res.string.tab_contact), TLifeFilledIcons.Phone),
            TabItem(stringResource(Res.string.tab_settings), TLifeFilledIcons.Gear),
        )
    Box(modifier.fillMaxSize()) {
        Children(stack = component.stack, modifier = Modifier.fillMaxSize(), animation = stackAnimation(fade())) {
            when (val child = it.instance) {
                is MainComponent.Child.Home -> HomeContent(child.component)
                is MainComponent.Child.Policies -> PoliciesContent(child.component)
                is MainComponent.Child.Inbox -> InboxContent(child.component)
            }
        }
        BottomTabBar(
            items = items,
            selectedIndex = selected.ordinal,
            onSelect = { index ->
                when (index) {
                    CONTACT_INDEX -> component.openContact()
                    SETTINGS_INDEX -> component.openSettings()
                    else -> component.select(MainTab.entries[index])
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
