package org.tlife.electronicpolicy.feature.change.presentation.done.ui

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
import org.tlife.electronicpolicy.core.resources.change_done_datetime
import org.tlife.electronicpolicy.core.resources.change_done_download
import org.tlife.electronicpolicy.core.resources.change_done_download_note
import org.tlife.electronicpolicy.core.resources.change_done_download_title
import org.tlife.electronicpolicy.core.resources.change_done_email
import org.tlife.electronicpolicy.core.resources.change_done_history
import org.tlife.electronicpolicy.core.resources.change_done_home
import org.tlife.electronicpolicy.core.resources.change_done_received
import org.tlife.electronicpolicy.core.resources.change_done_row_item
import org.tlife.electronicpolicy.core.resources.change_done_row_policy
import org.tlife.electronicpolicy.core.resources.change_done_row_ref
import org.tlife.electronicpolicy.core.resources.change_done_row_status
import org.tlife.electronicpolicy.core.resources.change_done_row_submitted
import org.tlife.electronicpolicy.core.resources.change_done_sla
import org.tlife.electronicpolicy.core.resources.change_done_title
import org.tlife.electronicpolicy.core.resources.change_policy_all
import org.tlife.electronicpolicy.feature.change.presentation.common.labelRes
import org.tlife.electronicpolicy.feature.change.presentation.common.tone
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneComponent
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneStore
import org.tlife.electronicpolicy.feature.change.presentation.done.RequestUi

@Composable
fun ChangeDoneContent(component: ChangeDoneComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ChangeDoneScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@Composable
internal fun ChangeDoneScreen(
    state: ChangeDoneStore.State,
    onIntent: (ChangeDoneStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.change_done_title), onBack = null)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SuccessBadge(text = stringResource(Res.string.change_done_received))
            Text(
                stringResource(Res.string.change_done_sla),
                style = TLifeTheme.typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            DoneBody(state, onIntent)
        }
        BottomActionBar {
            PrimaryButton(
                text = stringResource(Res.string.change_done_history),
                onClick = { onIntent(ChangeDoneStore.Intent.OpenHistory) },
                modifier = Modifier.fillMaxWidth(),
            )
            TextActionButton(
                text = stringResource(Res.string.change_done_home),
                onClick = { onIntent(ChangeDoneStore.Intent.OpenHome) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (state.downloadShown) {
        CenterModal(onDismiss = { onIntent(ChangeDoneStore.Intent.DismissDownload) }) {
            ModalTitle(stringResource(Res.string.change_done_download_title))
            Text(
                text = stringResource(Res.string.change_done_download_note),
                style = TLifeTheme.typography.body,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = TLifeSpacing.md),
            )
            PrimaryButton(
                text = stringResource(Res.string.action_close),
                onClick = { onIntent(ChangeDoneStore.Intent.DismissDownload) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DoneBody(state: ChangeDoneStore.State, onIntent: (ChangeDoneStore.Intent) -> Unit) {
    val request = state.request
    when {
        state.error != null -> {
            val error = state.error
            ErrorPanel(
                message = stringResource(error.message),
                reference = error.reference,
                onRetry = if (error.retryable) ({ onIntent(ChangeDoneStore.Intent.Retry) }) else null,
            )
        }

        request == null -> {
            Skeleton(Modifier.fillMaxWidth().height(180.dp))
        }

        else -> {
            RequestCard(state.refNo, request)
            Alert(text = stringResource(Res.string.change_done_email), kind = AlertKind.Info)
            OutlinedPillButton(
                text = stringResource(Res.string.change_done_download),
                onClick = { onIntent(ChangeDoneStore.Intent.Download) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RequestCard(refNo: String, request: RequestUi) {
    TLifeCard {
        Column {
            KeyValueRow(stringResource(Res.string.change_done_row_ref), refNo)
            KeyValueRow(stringResource(Res.string.change_done_row_item), stringResource(request.item.labelRes()))
            KeyValueRow(
                stringResource(Res.string.change_done_row_policy),
                request.policyNumber ?: stringResource(Res.string.change_policy_all),
            )
            KeyValueRow(
                stringResource(Res.string.change_done_row_submitted),
                stringResource(Res.string.change_done_datetime, request.submittedText),
            )
            KeyValueRow(
                label = stringResource(Res.string.change_done_row_status),
                value = "",
                valueContent = { StatusPill(stringResource(request.status.labelRes()), request.status.tone()) },
            )
        }
    }
}
