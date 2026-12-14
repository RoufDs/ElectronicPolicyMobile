package org.tlife.electronicpolicy.feature.payment.presentation.list.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.KeyValueRow
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PillTone
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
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
import org.tlife.electronicpolicy.core.resources.pay_action_history
import org.tlife.electronicpolicy.core.resources.pay_action_pay
import org.tlife.electronicpolicy.core.resources.pay_instalment_value
import org.tlife.electronicpolicy.core.resources.pay_label_amount
import org.tlife.electronicpolicy.core.resources.pay_label_due_date
import org.tlife.electronicpolicy.core.resources.pay_label_instalment_billed
import org.tlife.electronicpolicy.core.resources.pay_list_empty
import org.tlife.electronicpolicy.core.resources.pay_list_title
import org.tlife.electronicpolicy.core.resources.pay_status_unpaid
import org.tlife.electronicpolicy.feature.payment.presentation.common.DueBillUi
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListComponent
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListStore

private const val SKELETON_CARDS = 2
private val SKELETON_HEIGHT = 200.dp

@Composable
fun PayListContent(component: PayListComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    PayListScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun PayListScreen(
    state: PayListStore.State,
    onIntent: (PayListStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.pay_list_title), onBack = onBack)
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

            error != null && state.items.isEmpty() -> {
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(PayListStore.Intent.Refresh) },
                )
            }

            else -> {
                PayListBody(state, onIntent)
            }
        }
    }
}

@Composable
private fun PayListBody(state: PayListStore.State, onIntent: (PayListStore.Intent) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        state.error?.let { error ->
            ErrorPanel(
                message = stringResource(error.message),
                reference = error.reference,
                onRetry = if (error.retryable) ({ onIntent(PayListStore.Intent.Refresh) }) else null,
            )
        }
        if (state.isEmpty) {
            Text(
                text = stringResource(Res.string.pay_list_empty),
                style = TLifeTheme.typography.bodyLarge,
                color = TLifeTheme.colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = TLifeSpacing.xl),
            )
        }
        state.items.forEach { bill ->
            DueCard(bill, onPay = { onIntent(PayListStore.Intent.Pay(bill.policyNo)) })
        }
        OutlinedPillButton(
            text = stringResource(Res.string.pay_action_history),
            onClick = { onIntent(PayListStore.Intent.OpenHistory) },
        )
    }
}

@Composable
private fun DueCard(bill: DueBillUi, onPay: () -> Unit) {
    val colors = TLifeTheme.colors
    TLifeCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = bill.policyNo,
                style = TLifeTheme.typography.titleSmall,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            StatusPill(stringResource(Res.string.pay_status_unpaid), PillTone.Error)
        }
        Text(bill.planName, style = TLifeTheme.typography.body, color = colors.textSecondary)
        KeyValueRow(stringResource(Res.string.pay_label_due_date), bill.dueText)
        KeyValueRow(
            stringResource(Res.string.pay_label_instalment_billed),
            stringResource(Res.string.pay_instalment_value, bill.year, bill.instalment),
        )
        KeyValueRow(
            stringResource(Res.string.pay_label_amount),
            stringResource(Res.string.amount_baht, bill.amountText),
        )
        PrimaryButton(
            text = stringResource(Res.string.pay_action_pay),
            onClick = onPay,
            modifier = Modifier.padding(top = TLifeSpacing.md),
        )
    }
}
