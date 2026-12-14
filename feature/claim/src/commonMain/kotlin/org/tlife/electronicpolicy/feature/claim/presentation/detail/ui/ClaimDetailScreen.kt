package org.tlife.electronicpolicy.feature.claim.presentation.detail.ui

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentBox
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.SectionTitle
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.StatusPill
import org.tlife.electronicpolicy.core.designsystem.component.StatusTimeline
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TimelineStepUi
import org.tlife.electronicpolicy.core.designsystem.component.ToastHost
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_close
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.claim_add_file
import org.tlife.electronicpolicy.core.resources.claim_detail_info_title
import org.tlife.electronicpolicy.core.resources.claim_detail_more_docs_hint
import org.tlife.electronicpolicy.core.resources.claim_detail_more_docs_title
import org.tlife.electronicpolicy.core.resources.claim_detail_reject_title
import org.tlife.electronicpolicy.core.resources.claim_detail_send
import org.tlife.electronicpolicy.core.resources.claim_detail_sent_note
import org.tlife.electronicpolicy.core.resources.claim_detail_sent_title
import org.tlife.electronicpolicy.core.resources.claim_detail_status_title
import org.tlife.electronicpolicy.core.resources.claim_detail_title
import org.tlife.electronicpolicy.core.resources.claim_doc_hint
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus
import org.tlife.electronicpolicy.feature.claim.presentation.common.PickSourceDialog
import org.tlife.electronicpolicy.feature.claim.presentation.common.SummaryKeyValue
import org.tlife.electronicpolicy.feature.claim.presentation.common.labelRes
import org.tlife.electronicpolicy.feature.claim.presentation.common.tone
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ClaimDetailComponent
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ClaimDetailStore
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ClaimDetailUi

@Composable
fun ClaimDetailContent(component: ClaimDetailComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ClaimDetailScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@Composable
internal fun ClaimDetailScreen(
    state: ClaimDetailStore.State,
    onIntent: (ClaimDetailStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
            TLifeTopBar(
                title = stringResource(Res.string.claim_detail_title),
                onBack = { onIntent(ClaimDetailStore.Intent.Back) },
            )
            val detail = state.detail
            when {
                state.showSkeleton -> {
                    Column(
                        Modifier.fillMaxWidth().padding(TLifeSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                    ) {
                        repeat(3) { Skeleton(Modifier.fillMaxWidth().height(110.dp)) }
                    }
                }

                detail == null && state.error != null -> {
                    val error = state.error
                    ScreenMessage(
                        message = stringResource(error.message),
                        reference = error.reference,
                        actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                        onAction = { onIntent(ClaimDetailStore.Intent.Retry) },
                    )
                }

                detail != null -> {
                    DetailBody(state, detail, onIntent, onAddFile = { picking = true })
                }
            }
        }
        if (picking) {
            PickSourceDialog(
                onPick = {
                    picking = false
                    onIntent(ClaimDetailStore.Intent.Pick(it))
                },
                onDismiss = { picking = false },
            )
        }
        if (state.sentDialog) {
            CenterModal(onDismiss = { onIntent(ClaimDetailStore.Intent.DismissSent) }) {
                ModalTitle(stringResource(Res.string.claim_detail_sent_title))
                Text(
                    text = stringResource(Res.string.claim_detail_sent_note),
                    style = TLifeTheme.typography.body,
                    color = TLifeTheme.colors.textSecondary,
                    modifier = Modifier.padding(bottom = TLifeSpacing.md),
                )
                PrimaryButton(
                    text = stringResource(Res.string.action_close),
                    onClick = { onIntent(ClaimDetailStore.Intent.DismissSent) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        ToastHost(
            message = state.notice?.let { stringResource(it.message) },
            onDismiss = { onIntent(ClaimDetailStore.Intent.DismissNotice) },
        )
    }
}

@Composable
private fun DetailBody(
    state: ClaimDetailStore.State,
    detail: ClaimDetailUi,
    onIntent: (ClaimDetailStore.Intent) -> Unit,
    onAddFile: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.xs)) {
            Text(detail.no, style = TLifeTheme.typography.title, color = TLifeTheme.colors.text)
            StatusPill(stringResource(detail.status.labelRes()), detail.status.tone())
        }
        state.error?.let { Alert(text = stringResource(it.message), kind = AlertKind.Error) }
        TLifeCard {
            Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
                SectionTitle(stringResource(Res.string.claim_detail_status_title))
                StatusTimeline(
                    steps =
                        detail.steps.map {
                            TimelineStepUi(
                                stringResource(it.label),
                                it.reached,
                                it.badge?.let { badge ->
                                    stringResource(badge)
                                },
                            )
                        },
                )
            }
        }
        detail.rejectReason?.let { reason ->
            Alert(text = stringResource(Res.string.claim_detail_reject_title, reason), kind = AlertKind.Error)
        }
        if (detail.status == ClaimStatus.MoreDocuments) {
            MoreDocumentsCard(state, detail, onIntent, onAddFile)
        }
        TLifeCard {
            Column {
                SectionTitle(stringResource(Res.string.claim_detail_info_title))
                detail.rows.forEach { SummaryKeyValue(it) }
            }
        }
    }
}

@Composable
private fun MoreDocumentsCard(
    state: ClaimDetailStore.State,
    detail: ClaimDetailUi,
    onIntent: (ClaimDetailStore.Intent) -> Unit,
    onAddFile: () -> Unit,
) {
    TLifeCard {
        Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
            SectionTitle(stringResource(Res.string.claim_detail_more_docs_title))
            detail.requestedDocuments.forEach {
                Text("• $it", style = TLifeTheme.typography.body, color = TLifeTheme.colors.text)
            }
            AttachmentBox(
                label = stringResource(Res.string.claim_detail_more_docs_hint),
                files = state.files,
                onAdd = onAddFile,
                onRemove = { onIntent(ClaimDetailStore.Intent.RemoveFile(it)) },
                addLabel = stringResource(Res.string.claim_add_file),
                hint = stringResource(Res.string.claim_doc_hint),
                busy = state.picking || state.sending,
            )
            PrimaryButton(
                text = stringResource(Res.string.claim_detail_send),
                onClick = { onIntent(ClaimDetailStore.Intent.Send) },
                enabled = state.files.isNotEmpty(),
                loading = state.sending,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
