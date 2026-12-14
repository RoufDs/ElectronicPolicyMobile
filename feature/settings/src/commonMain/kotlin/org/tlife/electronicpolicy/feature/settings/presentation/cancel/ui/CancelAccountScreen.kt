package org.tlife.electronicpolicy.feature.settings.presentation.cancel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.CheckboxRow
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.HeroIconCircle
import org.tlife.electronicpolicy.core.designsystem.component.OtpCodeField
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.otp_expires_in
import org.tlife.electronicpolicy.core.resources.otp_reference
import org.tlife.electronicpolicy.core.resources.otp_resend
import org.tlife.electronicpolicy.core.resources.otp_resend_countdown
import org.tlife.electronicpolicy.core.resources.settings_cancel_checkbox
import org.tlife.electronicpolicy.core.resources.settings_cancel_confirm
import org.tlife.electronicpolicy.core.resources.settings_cancel_otp_sent
import org.tlife.electronicpolicy.core.resources.settings_cancel_request_otp
import org.tlife.electronicpolicy.core.resources.settings_cancel_title
import org.tlife.electronicpolicy.core.resources.settings_cancel_warning
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountComponent
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountStore

@Composable
fun CancelAccountContent(component: CancelAccountComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    CancelAccountScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

/**
 * Two steps in one screen: acknowledge (warning + checkbox), then the OTP. Loading = the button / confirm spinner;
 * error = inline panel (wrong or expired code, no connection); there is no empty state.
 */
@Composable
internal fun CancelAccountScreen(
    state: CancelAccountStore.State,
    onIntent: (CancelAccountStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background).imePadding()) {
        TLifeTopBar(title = stringResource(Res.string.settings_cancel_title), onBack = onBack)
        when (state.phase) {
            CancelAccountStore.Phase.Confirm -> {
                ConfirmStep(state, onIntent, Modifier.weight(1f))
                BottomActionBar {
                    PrimaryButton(
                        text = stringResource(Res.string.settings_cancel_request_otp),
                        onClick = { onIntent(CancelAccountStore.Intent.RequestOtp) },
                        enabled = state.understood,
                        loading = state.isRequesting,
                    )
                }
            }

            CancelAccountStore.Phase.Otp -> {
                OtpStep(state, onIntent, Modifier.weight(1f))
                BottomActionBar {
                    PrimaryButton(
                        text = stringResource(Res.string.settings_cancel_confirm),
                        onClick = { onIntent(CancelAccountStore.Intent.Submit) },
                        enabled = state.canSubmit,
                        loading = state.isVerifying,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmStep(
    state: CancelAccountStore.State,
    onIntent: (CancelAccountStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        Alert(text = stringResource(Res.string.settings_cancel_warning), kind = AlertKind.Warning)
        CheckboxRow(
            checked = state.understood,
            onCheckedChange = { onIntent(CancelAccountStore.Intent.Understand(it)) },
            text = stringResource(Res.string.settings_cancel_checkbox),
            enabled = !state.isRequesting,
        )
        state.error?.let { error ->
            ErrorPanel(message = stringResource(error.message), reference = error.reference)
        }
    }
}

@Composable
private fun OtpStep(
    state: CancelAccountStore.State,
    onIntent: (CancelAccountStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroIconCircle(icon = TLifeIcons.Lock, modifier = Modifier.padding(top = TLifeSpacing.md))
        Text(
            text = stringResource(Res.string.settings_cancel_otp_sent),
            style = typography.bodyLarge,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(Res.string.otp_reference, state.reference),
            style = typography.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        OtpCodeField(
            value = state.code,
            onValueChange = { onIntent(CancelAccountStore.Intent.ChangeCode(it)) },
            // Stays enabled while verifying so focus (and the keyboard) survive a wrong code; the store ignores input.
            enabled = !state.isLocked,
            isError = state.error != null,
            focusRequester = focusRequester,
            modifier = Modifier.padding(horizontal = TLifeSpacing.sm),
        )
        Text(
            text = stringResource(Res.string.otp_expires_in, state.expiryCountdown),
            style = typography.body,
            color = colors.primary,
            textAlign = TextAlign.Center,
        )
        state.error?.let { error ->
            ErrorPanel(message = stringResource(error.message), reference = error.reference)
        }
        if (state.resendSecondsLeft > 0) {
            Text(
                text = stringResource(Res.string.otp_resend_countdown, state.resendCountdown),
                style = typography.label,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        OutlinedPillButton(
            text = stringResource(Res.string.otp_resend),
            onClick = { onIntent(CancelAccountStore.Intent.Resend) },
            enabled = state.canResend,
            small = true,
        )
    }
}

@Preview
@Composable
private fun CancelAccountConfirmPreview() {
    TLifeTheme {
        CancelAccountScreen(state = CancelAccountStore.State(understood = true), onIntent = {}, onBack = {})
    }
}

@Preview
@Composable
private fun CancelAccountOtpPreview() {
    TLifeTheme {
        CancelAccountScreen(
            state =
                CancelAccountStore.State(
                    phase = CancelAccountStore.Phase.Otp,
                    reference = "R5M8",
                    code = "482",
                    resendSecondsLeft = 25,
                    resendCountdown = "00:25",
                    expiryCountdown = "04:50",
                ),
            onIntent = {},
            onBack = {},
        )
    }
}
