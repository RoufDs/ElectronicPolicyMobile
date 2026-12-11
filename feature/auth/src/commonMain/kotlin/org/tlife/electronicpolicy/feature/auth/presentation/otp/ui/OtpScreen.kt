package org.tlife.electronicpolicy.feature.auth.presentation.otp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.FullScreenLoading
import org.tlife.electronicpolicy.core.designsystem.component.HeroIconCircle
import org.tlife.electronicpolicy.core.designsystem.component.OtpCodeField
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.StepProgress
import org.tlife.electronicpolicy.core.designsystem.component.TLifeSnackbarHost
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.otp_back_to_register
import org.tlife.electronicpolicy.core.resources.otp_confirm
import org.tlife.electronicpolicy.core.resources.otp_expires_in
import org.tlife.electronicpolicy.core.resources.otp_reference
import org.tlife.electronicpolicy.core.resources.otp_resend
import org.tlife.electronicpolicy.core.resources.otp_resend_countdown
import org.tlife.electronicpolicy.core.resources.otp_sent_to
import org.tlife.electronicpolicy.core.resources.otp_session_missing
import org.tlife.electronicpolicy.core.resources.otp_title
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpComponent
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpStore

private const val ONBOARDING_STEP = 3
private const val ONBOARDING_STEPS = 4

@Composable
fun OtpContent(component: OtpComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(component) {
        component.messages.collect { snackbarHostState.showSnackbar(getString(it)) }
    }
    Box(modifier = modifier.fillMaxSize()) {
        OtpScreen(state = state, onIntent = component::onIntent, onBack = component::onBack)
        TLifeSnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp),
        )
    }
}

@Composable
internal fun OtpScreen(
    state: OtpStore.State,
    onIntent: (OtpStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding(),
    ) {
        TLifeTopBar(title = stringResource(Res.string.otp_title), onBack = onBack)
        when {
            state.isLoading -> {
                FullScreenLoading(Modifier.weight(1f))
            }

            state.sessionMissing -> {
                ScreenMessage(
                    message = stringResource(Res.string.otp_session_missing),
                    actionLabel = stringResource(Res.string.otp_back_to_register),
                    onAction = onBack,
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                OtpBody(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
                BottomActionBar {
                    PrimaryButton(
                        text = stringResource(Res.string.otp_confirm),
                        onClick = { onIntent(OtpStore.Intent.Submit) },
                        enabled = state.canSubmit,
                        loading = state.isVerifying,
                    )
                }
            }
        }
    }
}

@Composable
private fun OtpBody(
    state: OtpStore.State,
    onIntent: (OtpStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StepProgress(current = ONBOARDING_STEP, total = ONBOARDING_STEPS)
        Column(
            modifier = Modifier.padding(top = TLifeSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.xs),
        ) {
            HeroIconCircle(icon = TLifeIcons.Lock, modifier = Modifier.padding(bottom = TLifeSpacing.sm))
            Text(
                text = stringResource(Res.string.otp_sent_to),
                style = typography.bodyLarge,
                color = colors.text,
                textAlign = TextAlign.Center,
            )
            Text(
                text = state.maskedPhone,
                style = typography.headline.copy(fontSize = 20.sp),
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
        }
        OtpCodeField(
            value = state.code,
            onValueChange = { onIntent(OtpStore.Intent.ChangeCode(it)) },
            // Stays enabled while verifying so focus (and the keyboard) survive a wrong code;
            // the store ignores input during verification.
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
            onClick = { onIntent(OtpStore.Intent.Resend) },
            enabled = state.canResend,
            small = true,
        )
    }
}

@Preview
@Composable
private fun OtpScreenPreview() {
    TLifeTheme {
        OtpScreen(
            state =
                OtpStore.State(
                    isLoading = false,
                    maskedPhone = "08x-xxx-5678",
                    reference = "K7Q2",
                    validityMinutes = 5,
                    code = "4829",
                    resendSecondsLeft = 45,
                    resendCountdown = "00:45",
                ),
            onIntent = {},
            onBack = {},
        )
    }
}
