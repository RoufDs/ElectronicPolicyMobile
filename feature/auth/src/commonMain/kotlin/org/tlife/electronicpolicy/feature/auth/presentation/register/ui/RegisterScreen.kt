package org.tlife.electronicpolicy.feature.auth.presentation.register.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.DigitMaskTransformation
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.InfoBanner
import org.tlife.electronicpolicy.core.designsystem.component.LabeledTextField
import org.tlife.electronicpolicy.core.designsystem.component.PillTabs
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.StepProgress
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.register_birth_date_confirm
import org.tlife.electronicpolicy.core.resources.register_birth_date_helper
import org.tlife.electronicpolicy.core.resources.register_birth_date_label
import org.tlife.electronicpolicy.core.resources.register_birth_date_placeholder
import org.tlife.electronicpolicy.core.resources.register_call_center_action
import org.tlife.electronicpolicy.core.resources.register_call_center_hint
import org.tlife.electronicpolicy.core.resources.register_citizen_id_helper
import org.tlife.electronicpolicy.core.resources.register_citizen_id_label
import org.tlife.electronicpolicy.core.resources.register_doc_citizen_id
import org.tlife.electronicpolicy.core.resources.register_doc_passport
import org.tlife.electronicpolicy.core.resources.register_doc_type_label
import org.tlife.electronicpolicy.core.resources.register_fill_all_hint
import org.tlife.electronicpolicy.core.resources.register_heading
import org.tlife.electronicpolicy.core.resources.register_info
import org.tlife.electronicpolicy.core.resources.register_mobile_helper
import org.tlife.electronicpolicy.core.resources.register_mobile_label
import org.tlife.electronicpolicy.core.resources.register_passport_helper
import org.tlife.electronicpolicy.core.resources.register_passport_label
import org.tlife.electronicpolicy.core.resources.register_request_otp
import org.tlife.electronicpolicy.core.resources.register_subtitle
import org.tlife.electronicpolicy.core.resources.register_title
import org.tlife.electronicpolicy.core.resources.step_label_named
import org.tlife.electronicpolicy.core.resources.step_name_identity
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.DocumentType
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterComponent
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterStore

private const val ONBOARDING_STEP = 2
private const val ONBOARDING_STEPS = 4
private const val CITIZEN_ID_PATTERN = "#-####-#####-##-#"
private const val MOBILE_PATTERN = "###-###-####"
private const val BUDDHIST_ERA_OFFSET = 543
private const val MILLIS_PER_DAY = 86_400_000L

@Composable
fun RegisterContent(component: RegisterComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    RegisterScreen(
        state = state,
        onIntent = component::onIntent,
        onBack = component::onBack,
        modifier = modifier,
        onContact = component::onContact,
    )
}

/** Empty state = blank form; loading = button spinner; error = inline field errors + error panel. */
@Composable
internal fun RegisterScreen(
    state: RegisterStore.State,
    onIntent: (RegisterStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onContact: () -> Unit = {},
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val focusManager = LocalFocusManager.current
    val citizenIdMask = remember { DigitMaskTransformation(CITIZEN_ID_PATTERN) }
    val mobileMask = remember { DigitMaskTransformation(MOBILE_PATTERN) }
    val isCitizenId = state.documentType == DocumentType.CitizenId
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
            StepProgress(
                current = ONBOARDING_STEP,
                total = ONBOARDING_STEPS,
                label =
                    stringResource(
                        Res.string.step_label_named,
                        ONBOARDING_STEP,
                        ONBOARDING_STEPS,
                        stringResource(Res.string.step_name_identity),
                    ),
            )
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
            DocumentTypePicker(isCitizenId = isCitizenId, onIntent = onIntent)
            DocumentNoField(state = state, mask = citizenIdMask, onIntent = onIntent)
            BirthDateField(
                value = state.birthDate,
                error = state.birthDateError?.let { stringResource(it) },
                enabled = !state.isSubmitting,
                onPicked = { onIntent(RegisterStore.Intent.ChangeBirthDate(it)) },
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
            if (state.showCallCenterHint) CallCenterHint(onContact)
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
            if (!state.canSubmit && !state.isSubmitting && !state.isLocked) FillAllHint()
        }
    }
}

/** Read-only field that opens a date picker. Shown as dd/MM/yyyy in the Buddhist Era (พ.ศ.). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDateField(
    value: BirthDate?,
    error: String?,
    enabled: Boolean,
    onPicked: (BirthDate) -> Unit,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.xs)) {
        Text(
            text = stringResource(Res.string.register_birth_date_label),
            style = typography.label,
            color = colors.text,
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TLifeSpacing.touchTarget)
                    .background(colors.surface, TLifeTheme.shapes.input)
                    .border(1.dp, if (error != null) colors.bad else colors.fieldLine, TLifeTheme.shapes.input)
                    .clickable(enabled = enabled, role = Role.Button) { open = true }
                    .padding(horizontal = TLifeSpacing.md),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = value?.let(::displayBuddhistEra) ?: stringResource(Res.string.register_birth_date_placeholder),
                style = typography.body,
                color = if (value == null) colors.textSecondary else colors.text,
            )
        }
        Text(
            text = error ?: stringResource(Res.string.register_birth_date_helper),
            style = typography.label,
            color = if (error != null) colors.bad else colors.textSecondary,
        )
    }
    if (open) {
        val pickerState =
            rememberDatePickerState(initialSelectedDateMillis = value?.let { it.toEpochDay() * MILLIS_PER_DAY })
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextActionButton(
                    text = stringResource(Res.string.register_birth_date_confirm),
                    onClick = {
                        pickerState.selectedDateMillis?.let { onPicked(BirthDate.fromUtcMillis(it)) }
                        open = false
                    },
                    color = colors.primary,
                )
            },
            dismissButton = {
                TextActionButton(text = stringResource(Res.string.action_cancel), onClick = { open = false })
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun displayBuddhistEra(date: BirthDate): String =
    "${date.day.toString().padStart(
        2,
        '0',
    )}/${date.month.toString().padStart(2, '0')}/${date.year + BUDDHIST_ERA_OFFSET}"

@Preview
@Composable
private fun RegisterScreenPreview() {
    TLifeTheme {
        RegisterScreen(
            state =
                RegisterStore.State(
                    documentNo = "1101700203450",
                    birthDate = BirthDate(1990, 5, 17),
                    mobile = "0891235678",
                ),
            onIntent = {},
            onBack = {},
        )
    }
}

@Composable
private fun CallCenterHint(onContact: () -> Unit) {
    Alert(
        text = stringResource(Res.string.register_call_center_hint),
        kind = AlertKind.Warning,
        icon = TLifeIcons.Phone,
        extra = {
            TextActionButton(
                text = stringResource(Res.string.register_call_center_action),
                onClick = onContact,
                color = TLifeTheme.colors.primary,
            )
        },
    )
}

@Composable
private fun FillAllHint() {
    Text(
        text = stringResource(Res.string.register_fill_all_hint),
        style = TLifeTheme.typography.caption,
        color = TLifeTheme.colors.textMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DocumentTypePicker(isCitizenId: Boolean, onIntent: (RegisterStore.Intent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
        Text(
            text = stringResource(Res.string.register_doc_type_label),
            style = TLifeTheme.typography.label,
            color = TLifeTheme.colors.textSecondary,
        )
        PillTabs(
            labels =
                listOf(
                    stringResource(Res.string.register_doc_citizen_id),
                    stringResource(Res.string.register_doc_passport),
                ),
            selectedIndex = if (isCitizenId) 0 else 1,
            onSelect = { index ->
                val type = if (index == 0) DocumentType.CitizenId else DocumentType.Passport
                onIntent(RegisterStore.Intent.ChangeDocumentType(type))
            },
        )
    }
}

@Composable
private fun DocumentNoField(
    state: RegisterStore.State,
    mask: VisualTransformation,
    onIntent: (RegisterStore.Intent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val isCitizenId = state.documentType == DocumentType.CitizenId
    LabeledTextField(
        label =
            stringResource(
                if (isCitizenId) Res.string.register_citizen_id_label else Res.string.register_passport_label,
            ),
        value = state.documentNo,
        onValueChange = { onIntent(RegisterStore.Intent.ChangeDocumentNo(it)) },
        helper =
            stringResource(
                if (isCitizenId) Res.string.register_citizen_id_helper else Res.string.register_passport_helper,
            ),
        error = state.documentNoError?.let { stringResource(it) },
        required = true,
        enabled = !state.isSubmitting,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (isCitizenId) KeyboardType.Number else KeyboardType.Ascii,
                imeAction = ImeAction.Next,
            ),
        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        visualTransformation =
            if (isCitizenId) mask else VisualTransformation.None,
        onFocusChanged = { focused -> if (!focused) onIntent(RegisterStore.Intent.DocumentNoFocusLost) },
    )
}
