package org.tlife.electronicpolicy.feature.payment.presentation.history.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.KeyValueRow
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PillTone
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
import org.tlife.electronicpolicy.core.resources.pay_action_receipt
import org.tlife.electronicpolicy.core.resources.pay_history_empty
import org.tlife.electronicpolicy.core.resources.pay_history_title
import org.tlife.electronicpolicy.core.resources.pay_instalment_value
import org.tlife.electronicpolicy.core.resources.pay_label_amount
import org.tlife.electronicpolicy.core.resources.pay_label_instalment
import org.tlife.electronicpolicy.core.resources.pay_label_paid_date
import org.tlife.electronicpolicy.core.resources.pay_status_paid
import org.tlife.electronicpolicy.feature.payment.presentation.common.PaidUi
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryComponent
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryStore

private const val SKELETON_CARDS = 3
private val SKELETON_HEIGHT = 190.dp

@Composable
fun PayHistoryContent(component: PayHistoryComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    PayHistoryScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun PayHistoryScreen(
    state: PayHistoryStore.State,
    onIntent: (PayHistoryStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.pay_history_title), onBack = onBack)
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
                ScreenMessage(message = stringResource(Res.string.pay_history_empty))
            }

            error != null -> {
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(PayHistoryStore.Intent.Refresh) },
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(TLifeSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.items, key = { it.id }) { payment ->
                        PaidCard(payment, onReceipt = { onIntent(PayHistoryStore.Intent.DownloadReceipt(payment.id)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PaidCard(payment: PaidUi, onReceipt: () -> Unit) {
    val colors = TLifeTheme.colors
    TLifeCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = payment.policyNo,
                style = TLifeTheme.typography.titleSmall,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            StatusPill(stringResource(Res.string.pay_status_paid), PillTone.Success)
        }
        KeyValueRow(stringResource(Res.string.pay_label_paid_date), payment.paidText)
        KeyValueRow(
            stringResource(Res.string.pay_label_instalment),
            stringResource(Res.string.pay_instalment_value, payment.year, payment.instalment),
        )
        KeyValueRow(
            stringResource(Res.string.pay_label_amount),
            stringResource(Res.string.amount_baht, payment.amountText),
        )
        OutlinedPillButton(
            text = stringResource(Res.string.pay_action_receipt),
            onClick = onReceipt,
            modifier = Modifier.padding(top = TLifeSpacing.md),
        )
    }
}
