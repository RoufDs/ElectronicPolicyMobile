package org.tlife.electronicpolicy.feature.claim.presentation.done.ui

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
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.KeyValueRow
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.StatusPill
import org.tlife.electronicpolicy.core.designsystem.component.SuccessBadge
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_close
import org.tlife.electronicpolicy.core.resources.amount_baht
import org.tlife.electronicpolicy.core.resources.claim_done_back_home
import org.tlife.electronicpolicy.core.resources.claim_done_download
import org.tlife.electronicpolicy.core.resources.claim_done_download_note
import org.tlife.electronicpolicy.core.resources.claim_done_download_title
import org.tlife.electronicpolicy.core.resources.claim_done_email
import org.tlife.electronicpolicy.core.resources.claim_done_history
import org.tlife.electronicpolicy.core.resources.claim_done_saved
import org.tlife.electronicpolicy.core.resources.claim_done_title
import org.tlife.electronicpolicy.core.resources.claim_no_label
import org.tlife.electronicpolicy.core.resources.claim_row_amount
import org.tlife.electronicpolicy.core.resources.claim_row_policy
import org.tlife.electronicpolicy.core.resources.claim_row_status
import org.tlife.electronicpolicy.core.resources.claim_row_sub_type
import org.tlife.electronicpolicy.core.resources.claim_row_submitted
import org.tlife.electronicpolicy.feature.claim.presentation.common.labelRes
import org.tlife.electronicpolicy.feature.claim.presentation.common.tone
import org.tlife.electronicpolicy.feature.claim.presentation.done.ClaimDoneComponent
import org.tlife.electronicpolicy.feature.claim.presentation.done.ClaimDoneStore

@Composable
fun ClaimDoneContent(component: ClaimDoneComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ClaimDoneScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@Composable
internal fun ClaimDoneScreen(
    state: ClaimDoneStore.State,
    onIntent: (ClaimDoneStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.claim_done_title), onBack = null)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SuccessBadge(text = stringResource(Res.string.claim_done_saved))
            Text(
                stringResource(Res.string.claim_no_label),
                style = TLifeTheme.typography.caption,
                color = colors.textMuted,
            )
            Text(
                state.claimNo,
                style = TLifeTheme.typography.display,
                color = colors.brandText,
                textAlign = TextAlign.Center,
            )
            when {
                state.error != null -> {
                    val error = state.error
                    ErrorPanel(
                        message = stringResource(error.message),
                        reference = error.reference,
                        onRetry = if (error.retryable) ({ onIntent(ClaimDoneStore.Intent.Retry) }) else null,
                    )
                }

                state.receipt == null -> {
                    Skeleton(Modifier.fillMaxWidth().height(160.dp))
                }

                else -> {
                    val receipt = state.receipt
                    TLifeCard {
                        Column {
                            KeyValueRow(stringResource(Res.string.claim_row_submitted), receipt.submittedText)
                            KeyValueRow(stringResource(Res.string.claim_row_policy), receipt.policyNumber)
                            KeyValueRow(stringResource(Res.string.claim_row_sub_type), receipt.subType)
                            KeyValueRow(
                                stringResource(Res.string.claim_row_amount),
                                stringResource(Res.string.amount_baht, receipt.amountText),
                            )
                            KeyValueRow(
                                label = stringResource(Res.string.claim_row_status),
                                value = "",
                                valueContent = {
                                    StatusPill(
                                        stringResource(receipt.status.labelRes()),
                                        receipt.status.tone(),
                                    )
                                },
                            )
                        }
                    }
                    receipt.email?.let {
                        Alert(text = stringResource(Res.string.claim_done_email, it), kind = AlertKind.Info)
                    }
                    OutlinedPillButton(
                        text = stringResource(Res.string.claim_done_download),
                        onClick = { onIntent(ClaimDoneStore.Intent.Download) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        BottomActionBar {
            PrimaryButton(
                text = stringResource(Res.string.claim_done_history),
                onClick = { onIntent(ClaimDoneStore.Intent.OpenHistory) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextActionButton(
                text = stringResource(Res.string.claim_done_back_home),
                onClick = { onIntent(ClaimDoneStore.Intent.OpenHome) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (state.downloadShown) {
        CenterModal(onDismiss = { onIntent(ClaimDoneStore.Intent.DismissDownload) }) {
            ModalTitle(stringResource(Res.string.claim_done_download_title))
            Text(
                text = stringResource(Res.string.claim_done_download_note),
                style = TLifeTheme.typography.body,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = TLifeSpacing.md),
            )
            PrimaryButton(
                text = stringResource(Res.string.action_close),
                onClick = { onIntent(ClaimDoneStore.Intent.DismissDownload) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
