package org.tlife.electronicpolicy.feature.claim.presentation.wizard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.common.format.formatMoneyWhole
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.StepProgress
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.ToastHost
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.claim_action_next
import org.tlife.electronicpolicy.core.resources.claim_action_save_draft
import org.tlife.electronicpolicy.core.resources.claim_action_submit
import org.tlife.electronicpolicy.core.resources.claim_draft_saved
import org.tlife.electronicpolicy.core.resources.claim_err_account
import org.tlife.electronicpolicy.core.resources.claim_err_before_admit
import org.tlife.electronicpolicy.core.resources.claim_err_future
import org.tlife.electronicpolicy.core.resources.claim_err_over_cap
import org.tlife.electronicpolicy.core.resources.claim_err_required
import org.tlife.electronicpolicy.core.resources.claim_step_1
import org.tlife.electronicpolicy.core.resources.claim_step_2
import org.tlife.electronicpolicy.core.resources.claim_step_3
import org.tlife.electronicpolicy.core.resources.claim_step_4
import org.tlife.electronicpolicy.core.resources.claim_step_5
import org.tlife.electronicpolicy.core.resources.claim_title
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.validation.CLAIM_STEPS
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimField
import org.tlife.electronicpolicy.feature.claim.domain.validation.FieldError
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_CONSENT
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_DOCUMENTS
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_INFO
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_PAYOUT
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_SUMMARY
import org.tlife.electronicpolicy.feature.claim.presentation.common.PickSourceDialog
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardComponent
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardStore
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.FormEdit
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.Notice

@Composable
fun ClaimWizardContent(component: ClaimWizardComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ClaimWizardScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@Composable
internal fun ClaimWizardScreen(
    state: ClaimWizardStore.State,
    onIntent: (ClaimWizardStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickFor by remember { mutableStateOf<AttachmentSlot?>(null) }
    val ready = state.phase == ClaimWizardStore.Phase.Ready
    val canSaveDraft = ready && state.step in STEP_INFO..STEP_DOCUMENTS && state.otp == null
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(TLifeTheme.colors.background).imePadding()) {
            TLifeTopBar(
                title = stringResource(Res.string.claim_title),
                onBack = { onIntent(ClaimWizardStore.Intent.Back) },
                actionLabel = if (canSaveDraft) stringResource(Res.string.claim_action_save_draft) else null,
                onAction =
                    if (canSaveDraft &&
                        !state.savingDraft
                    ) {
                        ({ onIntent(ClaimWizardStore.Intent.SaveDraft) })
                    } else {
                        null
                    },
            )
            when (state.phase) {
                ClaimWizardStore.Phase.Loading -> {
                    WizardSkeleton()
                }

                ClaimWizardStore.Phase.Failed -> {
                    val error = state.error
                    if (error != null) {
                        ScreenMessage(
                            message = stringResource(error.message),
                            reference = error.reference,
                            actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                            onAction = { onIntent(ClaimWizardStore.Intent.Retry) },
                        )
                    }
                }

                ClaimWizardStore.Phase.Ready -> {
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = TLifeSpacing.lg, vertical = TLifeSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                    ) {
                        StepProgress(current = state.step, total = CLAIM_STEPS, label = stepLabel(state.step))
                        StepBody(state = state, onIntent = onIntent, onPick = { pickFor = it })
                    }
                    BottomActionBar {
                        PrimaryButton(
                            text =
                                stringResource(
                                    if (state.step ==
                                        STEP_SUMMARY
                                    ) {
                                        Res.string.claim_action_submit
                                    } else {
                                        Res.string.claim_action_next
                                    },
                                ),
                            onClick = { onIntent(ClaimWizardStore.Intent.Next) },
                            loading = state.requestingOtp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        pickFor?.let { slot ->
            PickSourceDialog(
                onPick = { source: PickSource ->
                    pickFor = null
                    onIntent(ClaimWizardStore.Intent.Pick(slot, source))
                },
                onDismiss = { pickFor = null },
            )
        }
        state.otp?.let { otp -> OtpDialog(otp = otp, onIntent = onIntent) }
        WizardNotice(state.notice, onDismiss = { onIntent(ClaimWizardStore.Intent.DismissNotice) })
    }
}

@Composable
private fun WizardNotice(notice: Notice?, onDismiss: () -> Unit) {
    val text =
        when (notice) {
            Notice.DraftSaved -> stringResource(Res.string.claim_draft_saved)
            is Notice.Failed -> stringResource(notice.error.message)
            null -> null
        }
    ToastHost(message = text, onDismiss = onDismiss)
}

@Composable
private fun stepLabel(step: Int): String =
    stringResource(
        when (step) {
            STEP_CONSENT -> Res.string.claim_step_1
            STEP_INFO -> Res.string.claim_step_2
            STEP_PAYOUT -> Res.string.claim_step_3
            STEP_DOCUMENTS -> Res.string.claim_step_4
            else -> Res.string.claim_step_5
        },
    )

@Composable
private fun StepBody(
    state: ClaimWizardStore.State,
    onIntent: (ClaimWizardStore.Intent) -> Unit,
    onPick: (AttachmentSlot) -> Unit,
) {
    val edit: (FormEdit) -> Unit = { onIntent(ClaimWizardStore.Intent.Edit(it)) }
    when (state.step) {
        STEP_CONSENT -> ConsentStep(state, edit, onOpenContact = { onIntent(ClaimWizardStore.Intent.OpenContact) })
        STEP_INFO -> InfoStep(state, edit)
        STEP_PAYOUT -> PayoutStep(state, edit, onPick, onIntent)
        STEP_DOCUMENTS -> DocumentsStep(state, onPick, onIntent)
        else -> SummaryStep(state, edit, onGoTo = { onIntent(ClaimWizardStore.Intent.GoToStep(it)) })
    }
}

@Composable
private fun WizardSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        repeat(3) { Skeleton(Modifier.fillMaxWidth().height(72.dp)) }
    }
}

/** The text of a field's error, or null when the field is fine. */
@Composable
internal fun ClaimWizardStore.State.errorText(field: ClaimField): String? =
    when (val error = errors[field]) {
        null -> null
        FieldError.Required -> stringResource(Res.string.claim_err_required)
        FieldError.FutureDate -> stringResource(Res.string.claim_err_future)
        FieldError.BeforeAdmit -> stringResource(Res.string.claim_err_before_admit)
        is FieldError.OverCap -> stringResource(Res.string.claim_err_over_cap, formatMoneyWhole(error.cap))
        FieldError.AccountDigits -> stringResource(Res.string.claim_err_account)
    }
