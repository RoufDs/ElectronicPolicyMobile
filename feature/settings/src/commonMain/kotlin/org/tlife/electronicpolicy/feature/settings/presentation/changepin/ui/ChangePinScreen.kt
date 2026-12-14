package org.tlife.electronicpolicy.feature.settings.presentation.changepin.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.NumericKeypad
import org.tlife.electronicpolicy.core.designsystem.component.PinDots
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_ok
import org.tlife.electronicpolicy.core.resources.settings_pin_hint_confirm
import org.tlife.electronicpolicy.core.resources.settings_pin_hint_new
import org.tlife.electronicpolicy.core.resources.settings_pin_hint_old
import org.tlife.electronicpolicy.core.resources.settings_pin_locked_body
import org.tlife.electronicpolicy.core.resources.settings_pin_locked_title
import org.tlife.electronicpolicy.core.resources.settings_pin_mismatch
import org.tlife.electronicpolicy.core.resources.settings_pin_same
import org.tlife.electronicpolicy.core.resources.settings_pin_step_confirm
import org.tlife.electronicpolicy.core.resources.settings_pin_step_new
import org.tlife.electronicpolicy.core.resources.settings_pin_step_old
import org.tlife.electronicpolicy.core.resources.settings_pin_title
import org.tlife.electronicpolicy.core.resources.settings_pin_weak
import org.tlife.electronicpolicy.core.resources.settings_pin_wrong_old
import org.tlife.electronicpolicy.core.security.pin.PinRules
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinComponent
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinStore

private const val SHAKE_DISTANCE = 12f
private const val SHAKE_STEPS = 4

@Composable
fun ChangePinContent(component: ChangePinComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ChangePinScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

/**
 * Loading = keypad disabled with a spinner while the PIN is checked or saved; error = the remaining attempts, a rule
 * message or a save error (with the shake); there is no empty state (the PIN pad is always shown).
 */
@Composable
internal fun ChangePinScreen(
    state: ChangePinStore.State,
    onIntent: (ChangePinStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val shake = remember { Animatable(0f) }
    val reduced = rememberReducedMotion()
    LaunchedEffect(state.rejectedCount) {
        if (state.rejectedCount == 0 || reduced) return@LaunchedEffect
        val step = TLifeMotion.SHAKE_MS / SHAKE_STEPS
        repeat(SHAKE_STEPS) { i ->
            shake.animateTo(if (i % 2 == 0) SHAKE_DISTANCE else -SHAKE_DISTANCE, tween(step))
        }
        shake.animateTo(0f, tween(step))
    }
    if (state.lockedOut) LockoutDialog(onConfirm = { onIntent(ChangePinStore.Intent.ConfirmLockout) })
    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.settings_pin_title), onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(TLifeSpacing.xl))
            Text(
                text = stringResource(stepTitle(state.step)),
                style = TLifeTheme.typography.headline,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = TLifeSpacing.lg).semantics { heading() },
            )
            Text(
                text = stringResource(stepHint(state.step)),
                style = TLifeTheme.typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = TLifeSpacing.lg, vertical = TLifeSpacing.sm),
            )
            PinDots(
                filled = state.enteredCount,
                total = PinRules.LENGTH,
                modifier = Modifier.padding(top = TLifeSpacing.md).offset(x = shake.value.dp),
            )
            StatusLine(state)
            Spacer(Modifier.height(TLifeSpacing.md))
            NumericKeypad(
                onDigit = { onIntent(ChangePinStore.Intent.EnterDigit(it)) },
                onDelete = { onIntent(ChangePinStore.Intent.DeleteDigit) },
                enabled = state.inputEnabled,
            )
        }
    }
}

@Composable
private fun StatusLine(state: ChangePinStore.State) {
    val colors = TLifeTheme.colors
    val error = state.error
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = TLifeSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        when {
            state.isBusy -> {
                CircularProgressIndicator(Modifier.size(20.dp), color = colors.brand, strokeWidth = 2.dp)
            }

            error != null -> {
                ErrorPanel(message = stringResource(error.message), reference = error.reference)
            }

            state.message != null -> {
                Text(
                    text = messageText(state.message),
                    style = TLifeTheme.typography.label,
                    color = colors.bad,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun messageText(message: ChangePinStore.Message): String =
    when (message) {
        is ChangePinStore.Message.WrongOld -> stringResource(Res.string.settings_pin_wrong_old, message.attemptsLeft)
        ChangePinStore.Message.Weak -> stringResource(Res.string.settings_pin_weak)
        ChangePinStore.Message.SameAsOld -> stringResource(Res.string.settings_pin_same)
        ChangePinStore.Message.Mismatch -> stringResource(Res.string.settings_pin_mismatch)
    }

private fun stepTitle(step: ChangePinStore.Step): StringResource =
    when (step) {
        ChangePinStore.Step.Old -> Res.string.settings_pin_step_old
        ChangePinStore.Step.New -> Res.string.settings_pin_step_new
        ChangePinStore.Step.Confirm -> Res.string.settings_pin_step_confirm
    }

private fun stepHint(step: ChangePinStore.Step): StringResource =
    when (step) {
        ChangePinStore.Step.Old -> Res.string.settings_pin_hint_old
        ChangePinStore.Step.New -> Res.string.settings_pin_hint_new
        ChangePinStore.Step.Confirm -> Res.string.settings_pin_hint_confirm
    }

@Composable
private fun LockoutDialog(onConfirm: () -> Unit) {
    // Not dismissible: the app locks and the PIN screen takes over.
    CenterModal(onDismiss = null) {
        ModalTitle(stringResource(Res.string.settings_pin_locked_title))
        Text(
            text = stringResource(Res.string.settings_pin_locked_body),
            style = TLifeTheme.typography.body,
            color = TLifeTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = TLifeSpacing.lg),
        )
        PrimaryButton(text = stringResource(Res.string.action_ok), onClick = onConfirm)
    }
}

@Preview
@Composable
private fun ChangePinScreenPreview() {
    TLifeTheme {
        ChangePinScreen(
            state =
                ChangePinStore.State(
                    step = ChangePinStore.Step.Old,
                    enteredCount = 2,
                    message = ChangePinStore.Message.WrongOld(3),
                ),
            onIntent = {},
            onBack = {},
        )
    }
}
