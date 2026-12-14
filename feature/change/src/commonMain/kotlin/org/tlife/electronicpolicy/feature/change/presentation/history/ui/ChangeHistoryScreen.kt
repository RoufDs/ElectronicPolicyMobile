package org.tlife.electronicpolicy.feature.change.presentation.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.StatusPill
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.change_history_empty
import org.tlife.electronicpolicy.core.resources.change_history_policy_line
import org.tlife.electronicpolicy.core.resources.change_history_ref_line
import org.tlife.electronicpolicy.core.resources.change_history_title
import org.tlife.electronicpolicy.core.resources.change_policy_all
import org.tlife.electronicpolicy.feature.change.presentation.common.labelRes
import org.tlife.electronicpolicy.feature.change.presentation.common.tone
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryComponent
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryStore
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeRowUi

private const val SKELETON_ROWS = 3

@Composable
fun ChangeHistoryContent(component: ChangeHistoryComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ChangeHistoryScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun ChangeHistoryScreen(
    state: ChangeHistoryStore.State,
    onIntent: (ChangeHistoryStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.change_history_title), onBack = onBack)
        when {
            state.showSkeleton -> {
                Column(
                    Modifier.fillMaxWidth().padding(TLifeSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                ) {
                    repeat(SKELETON_ROWS) { Skeleton(Modifier.fillMaxWidth().height(92.dp)) }
                }
            }

            state.isEmpty -> {
                ScreenMessage(message = stringResource(Res.string.change_history_empty))
            }

            state.error != null -> {
                val error = state.error
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(ChangeHistoryStore.Intent.Refresh) },
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(TLifeSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.items, key = { it.refNo }) { row -> ChangeRow(row) }
                }
            }
        }
    }
}

@Composable
private fun ChangeRow(row: ChangeRowUi) {
    val colors = TLifeTheme.colors
    TLifeCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
                Text(
                    stringResource(row.item.labelRes()),
                    style = TLifeTheme.typography.titleSmall,
                    color = colors.text,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(stringResource(row.status.labelRes()), row.status.tone())
            }
            Text(
                stringResource(Res.string.change_history_ref_line, row.refNo, row.dateText),
                style = TLifeTheme.typography.caption,
                color = colors.textSecondary,
            )
            Text(
                stringResource(
                    Res.string.change_history_policy_line,
                    row.policyNumber ?: stringResource(Res.string.change_policy_all),
                ),
                style = TLifeTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
    }
}
