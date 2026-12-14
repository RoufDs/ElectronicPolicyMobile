package org.tlife.electronicpolicy.feature.claim.presentation.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.StatusPill
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.amount_baht
import org.tlife.electronicpolicy.core.resources.claim_history_amount_claimed
import org.tlife.electronicpolicy.core.resources.claim_history_amount_paid
import org.tlife.electronicpolicy.core.resources.claim_history_empty
import org.tlife.electronicpolicy.core.resources.claim_history_title
import org.tlife.electronicpolicy.feature.claim.presentation.common.labelRes
import org.tlife.electronicpolicy.feature.claim.presentation.common.tone
import org.tlife.electronicpolicy.feature.claim.presentation.history.ClaimHistoryComponent
import org.tlife.electronicpolicy.feature.claim.presentation.history.ClaimHistoryStore
import org.tlife.electronicpolicy.feature.claim.presentation.history.ClaimRowUi

private const val LOAD_MORE_THRESHOLD = 3
private const val SKELETON_ROWS = 3

@Composable
fun ClaimHistoryContent(component: ClaimHistoryComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ClaimHistoryScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun ClaimHistoryScreen(
    state: ClaimHistoryStore.State,
    onIntent: (ClaimHistoryStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.claim_history_title), onBack = onBack)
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
                ScreenMessage(message = stringResource(Res.string.claim_history_empty))
            }

            state.items.isEmpty() && state.error != null -> {
                val error = state.error
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(ClaimHistoryStore.Intent.Refresh) },
                )
            }

            else -> {
                ClaimList(state, onIntent)
            }
        }
    }
}

@Composable
private fun ClaimList(state: ClaimHistoryStore.State, onIntent: (ClaimHistoryStore.Intent) -> Unit) {
    val listState = rememberLazyListState()
    // Near the end of the list: ask for the next page (the paginator ignores it while one is loading).
    LaunchedEffect(listState, state.items.size, state.endReached) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo
                .lastOrNull()
                ?.index ?: 0
        }.distinctUntilChanged()
            .filter { !state.endReached && it >= state.items.size - LOAD_MORE_THRESHOLD }
            .collect { onIntent(ClaimHistoryStore.Intent.LoadMore) }
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(state.items, key = { it.no }) { row ->
            ClaimRow(row, onClick = { onIntent(ClaimHistoryStore.Intent.Open(row.no)) })
        }
        if (state.isLoadingMore) item(key = "loading") { Skeleton(Modifier.fillMaxWidth().height(92.dp)) }
        state.error?.let { error ->
            item(key = "error") {
                ErrorPanel(
                    message = stringResource(error.message),
                    reference = error.reference,
                    onRetry = if (error.retryable) ({ onIntent(ClaimHistoryStore.Intent.LoadMore) }) else null,
                )
            }
        }
    }
}

@Composable
private fun ClaimRow(row: ClaimRowUi, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    TLifeCard(modifier = Modifier.clip(TLifeTheme.shapes.card).clickable(role = Role.Button, onClick = onClick)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
                Text(
                    row.no,
                    style = TLifeTheme.typography.titleSmall,
                    color = colors.text,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(stringResource(row.status.labelRes()), row.status.tone())
            }
            Text(row.subType, style = TLifeTheme.typography.body, color = colors.text)
            Text(
                "${row.admitText} • ${row.hospital}",
                style = TLifeTheme.typography.caption,
                color = colors.textSecondary,
            )
            Text(
                text =
                    stringResource(
                        if (row.isPaid) {
                            Res.string.claim_history_amount_paid
                        } else {
                            Res.string.claim_history_amount_claimed
                        },
                        stringResource(Res.string.amount_baht, row.amountText),
                    ),
                style = TLifeTheme.typography.label,
                color = colors.brandText,
            )
        }
    }
}
