package org.tlife.electronicpolicy.feature.auth.presentation.login.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.component.AvatarCircle
import org.tlife.electronicpolicy.core.designsystem.component.BackButton
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.HeroHeader
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.NumericKeypad
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PinDots
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.app_logo_description
import org.tlife.electronicpolicy.core.resources.login_avatar_initial
import org.tlife.electronicpolicy.core.resources.login_biometric_failed
import org.tlife.electronicpolicy.core.resources.login_error_wrong
import org.tlife.electronicpolicy.core.resources.login_forgot
import org.tlife.electronicpolicy.core.resources.login_forgot_body
import org.tlife.electronicpolicy.core.resources.login_forgot_confirm
import org.tlife.electronicpolicy.core.resources.login_forgot_title
import org.tlife.electronicpolicy.core.resources.login_greeting
import org.tlife.electronicpolicy.core.resources.login_hint
import org.tlife.electronicpolicy.core.resources.login_too_many_body
import org.tlife.electronicpolicy.core.resources.login_too_many_title
import org.tlife.electronicpolicy.core.resources.logo_white
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginComponent
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginStore

private const val SHAKE_DISTANCE = 12f
private const val SHAKE_STEPS = 4

@Composable
fun LoginContent(component: LoginComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    LoginScreen(state = state, onIntent = component::onIntent, modifier = modifier, onBack = component::onBack)
}

/**
 * Loading = keypad disabled with a spinner while the PIN is checked; error = remaining attempts (and a shake);
 * there is no empty state (the PIN is always asked for).
 */
@Composable
internal fun LoginScreen(
    state: LoginStore.State,
    onIntent: (LoginStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    var confirmForgot by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val reduced = rememberReducedMotion()
    LaunchedEffect(state.wrongCount) {
        if (state.wrongCount == 0 || reduced) return@LaunchedEffect
        val step = TLifeMotion.SHAKE_MS / SHAKE_STEPS
        repeat(SHAKE_STEPS) { i ->
            shake.animateTo(if (i % 2 == 0) SHAKE_DISTANCE else -SHAKE_DISTANCE, tween(step))
        }
        shake.animateTo(0f, tween(step))
    }
    if (confirmForgot) {
        CenterModal(onDismiss = { confirmForgot = false }) {
            ModalTitle(stringResource(Res.string.login_forgot_title))
            Text(
                text = stringResource(Res.string.login_forgot_body),
                style = typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = TLifeSpacing.lg),
            )
            PrimaryButton(
                text = stringResource(Res.string.login_forgot_confirm),
                onClick = {
                    confirmForgot = false
                    onIntent(LoginStore.Intent.ForgotPin)
                },
            )
            Spacer(Modifier.height(TLifeSpacing.sm))
            OutlinedPillButton(text = stringResource(Res.string.action_cancel), onClick = { confirmForgot = false })
        }
    }
    if (state.lockedOut) {
        // Non-dismissible: the only way on is to register again.
        CenterModal(onDismiss = null) {
            ModalTitle(stringResource(Res.string.login_too_many_title))
            Text(
                text = stringResource(Res.string.login_too_many_body),
                style = typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = TLifeSpacing.lg),
            )
            PrimaryButton(
                text = stringResource(Res.string.login_forgot_confirm),
                onClick = { onIntent(LoginStore.Intent.ConfirmLockout) },
            )
        }
    }
    val message =
        when {
            state.attemptsLeft != null -> stringResource(Res.string.login_error_wrong, state.attemptsLeft)
            state.biometricFailed -> stringResource(Res.string.login_biometric_failed)
            else -> null
        }
    Column(modifier = modifier.fillMaxSize().background(colors.surface)) {
        HeroHeader {
            Box {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
                ) {
                    Image(
                        painter = painterResource(Res.drawable.logo_white),
                        contentDescription = stringResource(Res.string.app_logo_description),
                        modifier = Modifier.height(34.dp),
                    )
                    AvatarCircle(initial = stringResource(Res.string.login_avatar_initial))
                    Text(
                        text = stringResource(Res.string.login_greeting),
                        style = typography.display.copy(fontSize = 22.sp),
                        color = colors.onHero,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(Res.string.login_hint),
                        style = typography.body,
                        color = colors.onHero,
                        textAlign = TextAlign.Center,
                    )
                    PinDots(
                        filled = state.enteredCount,
                        total = PinPolicy.LENGTH,
                        onHero = true,
                        modifier = Modifier.padding(top = TLifeSpacing.sm).offset(x = shake.value.dp),
                    )
                    Box(modifier = Modifier.heightIn(min = 28.dp), contentAlignment = Alignment.Center) {
                        if (state.isVerifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.onHero,
                                strokeWidth = 2.dp,
                            )
                        } else if (message != null) {
                            Text(
                                text = message,
                                style = typography.label,
                                color = colors.onHero,
                                textAlign = TextAlign.Center,
                                modifier =
                                    Modifier
                                        .background(Color.White.copy(alpha = ERROR_PILL_ALPHA), TLifeTheme.shapes.pill)
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                        .semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                    }
                }
                BackButton(
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 8.dp),
                )
            }
        }
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .offset(y = (-SHEET_OVERLAP_DP).dp)
                    .clip(TLifeTheme.shapes.sheet)
                    .background(colors.surface)
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = TLifeSpacing.md, bottom = TLifeSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NumericKeypad(
                onDigit = { onIntent(LoginStore.Intent.EnterDigit(it)) },
                onDelete = { onIntent(LoginStore.Intent.DeleteDigit) },
                onFace = { onIntent(LoginStore.Intent.UseBiometric) }.takeIf { state.biometricUsable },
                enabled = state.inputEnabled,
            )
            TextActionButton(
                text = stringResource(Res.string.login_forgot),
                onClick = { confirmForgot = true },
                color = colors.primary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

private const val SHEET_OVERLAP_DP = 26
private const val ERROR_PILL_ALPHA = 0.22f

@Preview
@Composable
private fun LoginScreenPreview() {
    TLifeTheme {
        LoginScreen(state = LoginStore.State(enteredCount = 2, biometricUsable = true), onIntent = {})
    }
}

@Preview
@Composable
private fun LoginScreenWrongDarkPreview() {
    TLifeTheme(darkTheme = true) {
        LoginScreen(state = LoginStore.State(attemptsLeft = 3, wrongCount = 2), onIntent = {})
    }
}
