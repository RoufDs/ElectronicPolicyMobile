package org.tlife.electronicpolicy.root.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_ok
import org.tlife.electronicpolicy.core.resources.coming_soon_body
import org.tlife.electronicpolicy.core.resources.coming_soon_title
import org.tlife.electronicpolicy.core.resources.home_news
import org.tlife.electronicpolicy.core.resources.placeholder_reset_debug
import org.tlife.electronicpolicy.core.resources.service_buy
import org.tlife.electronicpolicy.core.resources.service_certificate
import org.tlife.electronicpolicy.core.resources.service_change
import org.tlife.electronicpolicy.core.resources.service_claim
import org.tlife.electronicpolicy.core.resources.service_history
import org.tlife.electronicpolicy.core.resources.service_hospitals
import org.tlife.electronicpolicy.core.resources.service_pay
import org.tlife.electronicpolicy.core.resources.tab_contact
import org.tlife.electronicpolicy.core.resources.tab_settings
import org.tlife.electronicpolicy.root.RootComponent

/**
 * Shown when something opens a screen of a later stage. Debug builds also get the "reset and start over"
 * shortcut here, because Settings (where logout will live) does not exist yet.
 */
@Composable
internal fun ComingSoonDialog(root: RootComponent) {
    val destination by root.comingSoon.collectAsState()
    val target = destination ?: return
    CenterModal(onDismiss = root::dismissComingSoon) {
        ModalTitle(stringResource(Res.string.coming_soon_title))
        Text(
            text = stringResource(Res.string.coming_soon_body, stringResource(target.label())),
            style = TLifeTheme.typography.body,
            color = TLifeTheme.colors.textSecondary,
        )
        PrimaryButton(
            text = stringResource(Res.string.action_ok),
            onClick = root::dismissComingSoon,
            modifier = Modifier.fillMaxWidth(),
        )
        if (root.isDebug) {
            TextActionButton(
                text = stringResource(Res.string.placeholder_reset_debug),
                onClick = {
                    root.dismissComingSoon()
                    root.resetOnboarding()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun Destination.label(): StringResource =
    when (this) {
        Destination.Claim, Destination.ClaimHistory -> Res.string.service_claim
        Destination.ChangeInfo, Destination.ChangeHistory -> Res.string.service_change
        Destination.Pay, Destination.PayHistory -> Res.string.service_pay
        Destination.History -> Res.string.service_history
        Destination.Certificate -> Res.string.service_certificate
        Destination.Hospitals -> Res.string.service_hospitals
        Destination.BuyOnline -> Res.string.service_buy
        Destination.News -> Res.string.home_news
        Destination.Contact -> Res.string.tab_contact
        Destination.Settings -> Res.string.tab_settings
    }
