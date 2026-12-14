package org.tlife.electronicpolicy.feature.home.presentation.hub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.history_hub_change
import org.tlife.electronicpolicy.core.resources.history_hub_claim
import org.tlife.electronicpolicy.core.resources.history_hub_count
import org.tlife.electronicpolicy.core.resources.history_hub_pay
import org.tlife.electronicpolicy.core.resources.history_hub_title
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubComponent
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubStore
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryKind

@Composable
fun HistoryHubContent(component: HistoryHubComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    HistoryHubScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun HistoryHubScreen(
    state: HistoryHubStore.State,
    onIntent: (HistoryHubStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.history_hub_title), onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        ) {
            // A failed count never blocks the hub: the error panel sits on top and every row still opens.
            state.error?.let { error ->
                ErrorPanel(
                    message = stringResource(error.message),
                    reference = error.reference,
                    onRetry = if (error.retryable) ({ onIntent(HistoryHubStore.Intent.Retry) }) else null,
                )
            }
            HistoryKind.entries.forEach { kind ->
                if (state.isLoading && state.counts == null) {
                    Skeleton(Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT))
                } else {
                    HubRow(
                        icon = kind.icon(),
                        title = stringResource(kind.title()),
                        count = state.counts?.get(kind),
                        onClick = { onIntent(HistoryHubStore.Intent.Open(kind)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HubRow(icon: ImageVector, title: String, count: Int?, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    TLifeCard(
        modifier =
            Modifier
                .clip(TLifeTheme.shapes.card)
                .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = TLifeSpacing.touchTarget),
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon = icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = TLifeTheme.typography.body, color = colors.text)
                count?.let {
                    Text(
                        text = stringResource(Res.string.history_hub_count, it),
                        style = TLifeTheme.typography.caption,
                        color = colors.textMuted,
                    )
                }
            }
            Icon(TLifeFilledIcons.ChevronRight, contentDescription = null, tint = colors.textMuted)
        }
    }
}

private val ROW_HEIGHT = TLifeSpacing.touchTarget + TLifeSpacing.xl

private fun HistoryKind.icon(): ImageVector =
    when (this) {
        HistoryKind.Claim -> TLifeFilledIcons.Claim
        HistoryKind.Change -> TLifeFilledIcons.Edit
        HistoryKind.Pay -> TLifeFilledIcons.Pay
    }

private fun HistoryKind.title() =
    when (this) {
        HistoryKind.Claim -> Res.string.history_hub_claim
        HistoryKind.Change -> Res.string.history_hub_change
        HistoryKind.Pay -> Res.string.history_hub_pay
    }

@Preview
@Composable
private fun HistoryHubPreview() {
    TLifeTheme {
        HistoryHubScreen(
            state =
                HistoryHubStore.State(
                    isLoading = false,
                    counts = mapOf(HistoryKind.Claim to 4, HistoryKind.Change to 2, HistoryKind.Pay to 3),
                ),
            onIntent = {},
            onBack = {},
        )
    }
}
