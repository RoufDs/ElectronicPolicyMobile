package org.tlife.electronicpolicy.feature.auth.presentation.register.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.DigitMaskTransformation
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.InfoBanner
import org.tlife.electronicpolicy.core.designsystem.component.LabeledTextField
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.StepProgress
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.register_citizen_id_helper
import org.tlife.electronicpolicy.core.resources.register_citizen_id_label
import org.tlife.electronicpolicy.core.resources.register_heading
import org.tlife.electronicpolicy.core.resources.register_info
import org.tlife.electronicpolicy.core.resources.register_mobile_helper
import org.tlife.electronicpolicy.core.resources.register_mobile_label
import org.tlife.electronicpolicy.core.resources.register_request_otp
import org.tlife.electronicpolicy.core.resources.register_subtitle
import org.tlife.electronicpolicy.core.resources.register_title
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterComponent
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterStore

private const val ONBOARDING_STEP = 2
private const val ONBOARDING_STEPS = 4
private const val CITIZEN_ID_PATTERN = "#-####-#####-##-#"
private const val MOBILE_PATTERN = "###-###-####"

@Composable
fun RegisterContent(component: RegisterComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    RegisterScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

/** Empty state = blank form; loading = button spinner; error = inline field errors + error panel. */
@Composable
internal fun RegisterScreen(
    state: RegisterStore.State,
    onIntent: (RegisterStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val focusManager = LocalFocusManager.current
    val citizenIdMask = remember { DigitMaskTransformation(CITIZEN_ID_PATTERN) }
    val mobileMask = remember { DigitMaskTransformation(MOBILE_PATTERN) }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding(),
    ) {
        TLifeTopBar(title = stringResource(Res.string.register_title), onBack = onBack)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(TLifeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.lg),
        ) {
            StepProgress(current = ONBOARDING_STEP, total = ONBOARDING_STEPS)
            Column {
                Text(
                    text = stringResource(Res.string.register_heading),
                    style = typography.headline,
                    color = colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(Res.string.register_subtitle),
                    style = typography.body,
                    color = colors.textSecondary,
                )
            }
            LabeledTextField(
                label = stringResource(Res.string.register_citizen_id_label),
                value = state.citizenId,
                onValueChange = { onIntent(RegisterStore.Intent.ChangeCitizenId(it)) },
                helper = stringResource(Res.string.register_citizen_id_helper),
                error = state.citizenIdError?.let { stringResource(it) },
                required = true,
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                visualTransformation = citizenIdMask,
                onFocusChanged = { focused -> if (!focused) onIntent(RegisterStore.Intent.CitizenIdFocusLost) },
            )
            LabeledTextField(
                label = stringResource(Res.string.register_mobile_label),
                value = state.mobile,
                onValueChange = { onIntent(RegisterStore.Intent.ChangeMobile(it)) },
                helper = stringResource(Res.string.register_mobile_helper),
                error = state.mobileError?.let { stringResource(it) },
                required = true,
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                keyboardActions =
                    KeyboardActions(onDone = {
                        focusManager.clearFocus()
                        onIntent(RegisterStore.Intent.Submit)
                    }),
                visualTransformation = mobileMask,
                onFocusChanged = { focused -> if (!focused) onIntent(RegisterStore.Intent.MobileFocusLost) },
            )
            InfoBanner(text = stringResource(Res.string.register_info))
            state.error?.let { error ->
                ErrorPanel(message = stringResource(error.message), reference = error.reference)
            }
        }
        BottomActionBar {
            PrimaryButton(
                text = stringResource(Res.string.register_request_otp),
                onClick = {
                    focusManager.clearFocus()
                    onIntent(RegisterStore.Intent.Submit)
                },
                enabled = state.canSubmit,
                loading = state.isSubmitting,
            )
        }
    }
}

@Preview
@Composable
private fun RegisterScreenPreview() {
    TLifeTheme {
        RegisterScreen(
            state = RegisterStore.State(citizenId = "1101700203450", mobile = "0891235678"),
            onIntent = {},
            onBack = {},
        )
    }
}
