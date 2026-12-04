package org.tlife.electronicpolicy.feature.auth.presentation.pin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.NumericKeypad
import org.tlife.electronicpolicy.core.designsystem.component.PinDots
import org.tlife.electronicpolicy.core.designsystem.component.StepProgress
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.pin_heading_confirm
import org.tlife.electronicpolicy.core.resources.pin_heading_enter
import org.tlife.electronicpolicy.core.resources.pin_rule
import org.tlife.electronicpolicy.core.resources.pin_title
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupStore

private const val ONBOARDING_STEP = 4
private const val ONBOARDING_STEPS = 4

@Composable
fun PinSetupContent(component: PinSetupComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    PinSetupScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

/**
 * Loading = spinner while the PIN is hashed and stored; error = message above the keypad.
 * Empty does not apply: the screen is always a blank PIN entry.
 */
@Composable
internal fun PinSetupScreen(
    state: PinSetupStore.State,
    onIntent: (PinSetupStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background),
    ) {
        // The PIN is mandatory: no back (OTP was consumed) and no skip action.
        TLifeTopBar(title = stringResource(Res.string.pin_title), onBack = null)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(TLifeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StepProgress(current = ONBOARDING_STEP, total = ONBOARDING_STEPS)
            Column(
                modifier = Modifier.padding(top = TLifeSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text =
                        stringResource(
                            if (state.phase ==
                                PinSetupStore.Phase.Enter
                            ) {
                                Res.string.pin_heading_enter
                            } else {
                                Res.string.pin_heading_confirm
                            },
                        ),
                    style = typography.headline,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(Res.string.pin_rule),
                    style = typography.body,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            PinDots(
                filled = state.enteredCount,
                total = PinPolicy.LENGTH,
                modifier = Modifier.padding(top = TLifeSpacing.xs, bottom = TLifeSpacing.sm),
            )
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.brand, strokeWidth = 2.dp)
                }
            }
            state.error?.let { error ->
                Text(
                    text = stringResource(error.message),
                    style = typography.label,
                    color = colors.bad,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            NumericKeypad(
                onDigit = { onIntent(PinSetupStore.Intent.EnterDigit(it)) },
                onDelete = { onIntent(PinSetupStore.Intent.DeleteDigit) },
                enabled = state.inputEnabled,
            )
        }
    }
}

@Preview
@Composable
private fun PinSetupScreenPreview() {
    TLifeTheme {
        PinSetupScreen(state = PinSetupStore.State(enteredCount = 3), onIntent = {})
    }
}
