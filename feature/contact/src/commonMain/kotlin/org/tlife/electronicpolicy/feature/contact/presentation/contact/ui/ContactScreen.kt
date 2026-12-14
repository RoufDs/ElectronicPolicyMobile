package org.tlife.electronicpolicy.feature.contact.presentation.contact.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.contact_call_hours_default
import org.tlife.electronicpolicy.core.resources.contact_call_title
import org.tlife.electronicpolicy.core.resources.contact_complaint_call
import org.tlife.electronicpolicy.core.resources.contact_complaint_subtitle
import org.tlife.electronicpolicy.core.resources.contact_complaint_title
import org.tlife.electronicpolicy.core.resources.contact_empty
import org.tlife.electronicpolicy.core.resources.contact_footnote
import org.tlife.electronicpolicy.core.resources.contact_line_subtitle
import org.tlife.electronicpolicy.core.resources.contact_line_title
import org.tlife.electronicpolicy.core.resources.contact_title
import org.tlife.electronicpolicy.core.resources.contact_web_subtitle
import org.tlife.electronicpolicy.core.resources.contact_web_title
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ChannelKind
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ChannelUi
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactComponent
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactStore

private const val SKELETON_CARDS = 4
private val SKELETON_HEIGHT = 76.dp
private val CHEVRON_SIZE = 18.dp

@Composable
fun ContactContent(component: ContactComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ContactScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun ContactScreen(
    state: ContactStore.State,
    onIntent: (ContactStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.contact_title), onBack = onBack)
        val error = state.error
        when {
            state.showSkeleton -> {
                Column(
                    Modifier.fillMaxWidth().padding(TLifeSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                ) {
                    repeat(SKELETON_CARDS) { Skeleton(Modifier.fillMaxWidth().height(SKELETON_HEIGHT)) }
                }
            }

            state.isEmpty -> {
                ScreenMessage(message = stringResource(Res.string.contact_empty))
            }

            error != null -> {
                Column(Modifier.fillMaxWidth().padding(TLifeSpacing.lg)) {
                    ErrorPanel(
                        message = stringResource(error.message),
                        reference = error.reference,
                        onRetry = if (error.retryable) ({ onIntent(ContactStore.Intent.Refresh) }) else null,
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                ) {
                    state.channels.forEach { channel -> ChannelCard(channel, onIntent) }
                    Text(
                        text = stringResource(Res.string.contact_footnote),
                        style = TLifeTheme.typography.caption,
                        color = TLifeTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = TLifeSpacing.sm),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelCard(channel: ChannelUi, onIntent: (ContactStore.Intent) -> Unit) {
    val colors = TLifeTheme.colors
    val title: String
    val subtitle: String
    val icon =
        when (channel.kind) {
            ChannelKind.Call -> TLifeFilledIcons.Phone
            ChannelKind.Web -> ContactIcons.Mail
            ChannelKind.Line -> ContactIcons.Chat
            ChannelKind.Complaint -> ContactIcons.Shield
        }
    when (channel.kind) {
        ChannelKind.Call -> {
            title = stringResource(Res.string.contact_call_title)
            subtitle = channel.hoursText ?: stringResource(Res.string.contact_call_hours_default)
        }

        ChannelKind.Web -> {
            title = stringResource(Res.string.contact_web_title)
            subtitle = stringResource(Res.string.contact_web_subtitle)
        }

        ChannelKind.Line -> {
            title = stringResource(Res.string.contact_line_title)
            subtitle = stringResource(Res.string.contact_line_subtitle)
        }

        ChannelKind.Complaint -> {
            title = stringResource(Res.string.contact_complaint_title)
            subtitle = stringResource(Res.string.contact_complaint_subtitle, channel.hotlineText.orEmpty())
        }
    }
    TLifeCard(
        modifier =
            Modifier
                .clip(TLifeTheme.shapes.card)
                .heightIn(min = TLifeSpacing.touchTarget)
                .clickable(role = Role.Button) { onIntent(ContactStore.Intent.Open(channel.url)) },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon = icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = TLifeTheme.typography.titleSmall, color = colors.text)
                if (channel.phone != null) {
                    Text(channel.phone, style = TLifeTheme.typography.label, color = colors.primary)
                }
                Text(subtitle, style = TLifeTheme.typography.caption, color = colors.textSecondary)
            }
            Icon(
                TLifeFilledIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(CHEVRON_SIZE),
            )
        }
        val hotlineUrl = channel.hotlineUrl
        if (hotlineUrl != null && channel.hotlineText != null) {
            TextActionButton(
                text = stringResource(Res.string.contact_complaint_call, channel.hotlineText),
                onClick = { onIntent(ContactStore.Intent.Open(hotlineUrl)) },
                color = colors.primary,
            )
        }
    }
}
