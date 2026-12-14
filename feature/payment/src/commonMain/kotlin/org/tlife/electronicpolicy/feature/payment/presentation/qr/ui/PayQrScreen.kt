package org.tlife.electronicpolicy.feature.payment.presentation.qr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.QrCodeImage
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.amount_baht
import org.tlife.electronicpolicy.core.resources.pay_label_amount
import org.tlife.electronicpolicy.core.resources.pay_qr_action_demo_scan
import org.tlife.electronicpolicy.core.resources.pay_qr_action_save
import org.tlife.electronicpolicy.core.resources.pay_qr_bill_label
import org.tlife.electronicpolicy.core.resources.pay_qr_demo_caption
import org.tlife.electronicpolicy.core.resources.pay_qr_description
import org.tlife.electronicpolicy.core.resources.pay_qr_helper
import org.tlife.electronicpolicy.core.resources.pay_qr_label_expires
import org.tlife.electronicpolicy.core.resources.pay_qr_label_payee
import org.tlife.electronicpolicy.core.resources.pay_qr_label_ref1
import org.tlife.electronicpolicy.core.resources.pay_qr_label_ref2
import org.tlife.electronicpolicy.core.resources.pay_qr_title
import org.tlife.electronicpolicy.feature.payment.presentation.common.BillQrUi
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrComponent
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrStore

private val QR_SIZE = 220.dp
private val SKELETON_HEIGHT = 420.dp

@Composable
fun PayQrContent(component: PayQrComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    PayQrScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun PayQrScreen(
    state: PayQrStore.State,
    onIntent: (PayQrStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.pay_qr_title), onBack = onBack)
        val qr = state.qr
        val error = state.error
        when {
            state.showSkeleton -> {
                Skeleton(Modifier.fillMaxWidth().padding(TLifeSpacing.lg).height(SKELETON_HEIGHT))
            }

            qr == null && error != null -> {
                // Retry is an explicit user action: creating the QR is a POST that is never repeated automatically.
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(PayQrStore.Intent.Retry) },
                )
            }

            qr != null -> {
                QrBody(state, qr, onIntent)
            }
        }
    }
}

@Composable
private fun QrBody(state: PayQrStore.State, qr: BillQrUi, onIntent: (PayQrStore.Intent) -> Unit) {
    val colors = TLifeTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        TLifeCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(Res.string.pay_qr_bill_label),
                    style = TLifeTheme.typography.titleSmall,
                    color = colors.brandText,
                )
                Text(
                    qr.payeeName,
                    style = TLifeTheme.typography.body,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = TLifeSpacing.sm),
                )
                QrCodeImage(
                    payload = qr.payload,
                    description = stringResource(Res.string.pay_qr_description, qr.ref1),
                    size = QR_SIZE,
                )
                if (state.isMock) {
                    Text(
                        stringResource(Res.string.pay_qr_demo_caption),
                        style = TLifeTheme.typography.caption,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = TLifeSpacing.sm),
                    )
                }
            }
            KeyValueRow(stringResource(Res.string.pay_qr_label_payee), qr.payeeName)
            KeyValueRow(stringResource(Res.string.pay_qr_label_ref1), qr.ref1)
            KeyValueRow(stringResource(Res.string.pay_qr_label_ref2), qr.ref2)
            KeyValueRow(
                stringResource(Res.string.pay_label_amount),
                stringResource(Res.string.amount_baht, qr.amountText),
            )
            KeyValueRow(stringResource(Res.string.pay_qr_label_expires), qr.expiresText)
        }
        Text(
            stringResource(Res.string.pay_qr_helper),
            style = TLifeTheme.typography.caption,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        state.notice?.let { notice ->
            ErrorPanel(message = stringResource(notice.message), reference = notice.reference)
        }
        PrimaryButton(
            text = stringResource(Res.string.pay_qr_action_save),
            onClick = { onIntent(PayQrStore.Intent.SaveImage) },
        )
        if (state.isMock) {
            OutlinedPillButton(
                text = stringResource(Res.string.pay_qr_action_demo_scan),
                onClick = { onIntent(PayQrStore.Intent.SimulateScan) },
                enabled = !state.scanning,
            )
        }
    }
}
