package org.tlife.electronicpolicy.feature.claim.presentation.wizard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentBox
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.CheckboxRow
import org.tlife.electronicpolicy.core.designsystem.component.LabeledTextField
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OptionDialog
import org.tlife.electronicpolicy.core.designsystem.component.OtpCodeField
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.SectionTitle
import org.tlife.electronicpolicy.core.designsystem.component.SegmentedControl
import org.tlife.electronicpolicy.core.designsystem.component.SelectField
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeDatePickerDialog
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.action_ok
import org.tlife.electronicpolicy.core.resources.claim_add_file
import org.tlife.electronicpolicy.core.resources.claim_cap_by_policy
import org.tlife.electronicpolicy.core.resources.claim_cap_helper
import org.tlife.electronicpolicy.core.resources.claim_certify
import org.tlife.electronicpolicy.core.resources.claim_cheque_note
import org.tlife.electronicpolicy.core.resources.claim_consent_contact
import org.tlife.electronicpolicy.core.resources.claim_consent_error
import org.tlife.electronicpolicy.core.resources.claim_consent_health
import org.tlife.electronicpolicy.core.resources.claim_consent_hospital
import org.tlife.electronicpolicy.core.resources.claim_doc_bank_book
import org.tlife.electronicpolicy.core.resources.claim_doc_hint
import org.tlife.electronicpolicy.core.resources.claim_doc_medical_cert
import org.tlife.electronicpolicy.core.resources.claim_doc_other
import org.tlife.electronicpolicy.core.resources.claim_doc_receipt
import org.tlife.electronicpolicy.core.resources.claim_edit
import org.tlife.electronicpolicy.core.resources.claim_field_account_name
import org.tlife.electronicpolicy.core.resources.claim_field_account_number
import org.tlife.electronicpolicy.core.resources.claim_field_admit
import org.tlife.electronicpolicy.core.resources.claim_field_amount
import org.tlife.electronicpolicy.core.resources.claim_field_bank
import org.tlife.electronicpolicy.core.resources.claim_field_cause
import org.tlife.electronicpolicy.core.resources.claim_field_discharge
import org.tlife.electronicpolicy.core.resources.claim_field_hospital
import org.tlife.electronicpolicy.core.resources.claim_field_main_type
import org.tlife.electronicpolicy.core.resources.claim_field_other_hospital
import org.tlife.electronicpolicy.core.resources.claim_field_policy
import org.tlife.electronicpolicy.core.resources.claim_field_sub_type
import org.tlife.electronicpolicy.core.resources.claim_hospital_other
import org.tlife.electronicpolicy.core.resources.claim_otp_confirm
import org.tlife.electronicpolicy.core.resources.claim_otp_hint
import org.tlife.electronicpolicy.core.resources.claim_otp_resend
import org.tlife.electronicpolicy.core.resources.claim_otp_resend_in
import org.tlife.electronicpolicy.core.resources.claim_otp_title
import org.tlife.electronicpolicy.core.resources.claim_payout_cheque
import org.tlife.electronicpolicy.core.resources.claim_payout_transfer
import org.tlife.electronicpolicy.core.resources.claim_pick_date
import org.tlife.electronicpolicy.core.resources.claim_pick_option
import org.tlife.electronicpolicy.core.resources.claim_stay_label
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod
import org.tlife.electronicpolicy.feature.claim.domain.validation.CAUSE_MAX_LENGTH
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimField
import org.tlife.electronicpolicy.feature.claim.presentation.common.SummaryKeyValue
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardStore
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.FormEdit
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.OtpState

private const val MAX_FILES_PER_BOX = 5
private const val OTP_LENGTH = 6

@Composable
internal fun ConsentStep(state: ClaimWizardStore.State, edit: (FormEdit) -> Unit, onOpenContact: () -> Unit) {
    val form = state.form
    CheckboxRow(
        checked = form.consentHealth,
        onCheckedChange = { edit(FormEdit.ConsentHealth(it)) },
        text = stringResource(Res.string.claim_consent_health),
    )
    CheckboxRow(
        checked = form.consentHospital,
        onCheckedChange = { edit(FormEdit.ConsentHospital(it)) },
        text = stringResource(Res.string.claim_consent_hospital),
    )
    if (state.errors.containsKey(ClaimField.Consent)) {
        Alert(
            text = stringResource(Res.string.claim_consent_error),
            kind = AlertKind.Error,
            extra = {
                TextActionButton(
                    text = stringResource(Res.string.claim_consent_contact),
                    onClick = onOpenContact,
                    color = TLifeTheme.colors.primary,
                    underline = true,
                )
            },
        )
    }
}

/** Which picker the info / payout step has open. */
private enum class Picker { MainType, SubType, Hospital, Admit, Discharge, Bank }

@Composable
@Suppress("CyclomaticComplexMethod", "LongMethod") // one field per line of the form
internal fun InfoStep(state: ClaimWizardStore.State, edit: (FormEdit) -> Unit) {
    val form = state.form
    val catalog = state.catalog ?: return
    var picker by remember { mutableStateOf<Picker?>(null) }
    val choose = stringResource(Res.string.claim_pick_option)
    val otherHospital = stringResource(Res.string.claim_hospital_other)
    val dash = ""

    PolicyCard(state)
    SelectField(
        label = stringResource(Res.string.claim_field_main_type),
        value = form.mainType,
        placeholder = choose,
        onClick = { picker = Picker.MainType },
        required = true,
        error = state.errorText(ClaimField.MainType),
    )
    SelectField(
        label = stringResource(Res.string.claim_field_sub_type),
        value = form.subType,
        placeholder = choose,
        onClick = { picker = Picker.SubType },
        required = true,
        enabled = form.mainType.isNotEmpty(),
        error = state.errorText(ClaimField.SubType),
        helper =
            when {
                form.subType.isEmpty() -> null
                state.display.capText != null -> stringResource(Res.string.claim_cap_helper, state.display.capText)
                else -> stringResource(Res.string.claim_cap_by_policy)
            },
    )
    LabeledTextField(
        label = stringResource(Res.string.claim_field_cause),
        value = form.cause,
        onValueChange = { edit(FormEdit.Cause(it)) },
        required = true,
        helper = "${form.cause.length}/$CAUSE_MAX_LENGTH",
        error = state.errorText(ClaimField.Cause),
    )
    SelectField(
        label = stringResource(Res.string.claim_field_hospital),
        value = if (form.otherHospital) otherHospital else form.hospital,
        placeholder = choose,
        onClick = { picker = Picker.Hospital },
        required = true,
        error = if (form.otherHospital) null else state.errorText(ClaimField.Hospital),
    )
    if (form.otherHospital) {
        LabeledTextField(
            label = stringResource(Res.string.claim_field_other_hospital),
            value = form.otherHospitalName,
            onValueChange = { edit(FormEdit.OtherHospitalName(it)) },
            required = true,
            error = state.errorText(ClaimField.Hospital),
        )
    }
    SelectField(
        label = stringResource(Res.string.claim_field_admit),
        value = state.display.admitText,
        placeholder = stringResource(Res.string.claim_pick_date),
        onClick = { picker = Picker.Admit },
        required = true,
        icon = TLifeFilledIcons.Calendar,
        error = state.errorText(ClaimField.AdmitDate),
    )
    SelectField(
        label = stringResource(Res.string.claim_field_discharge),
        value = state.display.dischargeText,
        placeholder = stringResource(Res.string.claim_pick_date),
        onClick = { picker = Picker.Discharge },
        required = true,
        icon = TLifeFilledIcons.Calendar,
        error = state.errorText(ClaimField.DischargeDate),
        helper =
            state.display.stayDays?.let { stringResource(Res.string.claim_stay_label, it) } ?: dash.ifEmpty { null },
    )
    LabeledTextField(
        label = stringResource(Res.string.claim_field_amount),
        value = form.amount,
        onValueChange = { edit(FormEdit.Amount(it)) },
        required = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        error = state.errorText(ClaimField.Amount),
    )

    when (picker) {
        Picker.MainType -> {
            OptionDialog(
                title = stringResource(Res.string.claim_field_main_type),
                options = catalog.types.map { it.name },
                selected = form.mainType.ifEmpty { null },
                onSelect = {
                    edit(FormEdit.MainType(it))
                    picker = null
                },
                onDismiss = { picker = null },
            )
        }

        Picker.SubType -> {
            OptionDialog(
                title = stringResource(Res.string.claim_field_sub_type),
                options = catalog.subTypesOf(form.mainType).map { it.name },
                selected = form.subType.ifEmpty { null },
                onSelect = {
                    edit(FormEdit.SubType(it))
                    picker = null
                },
                onDismiss = { picker = null },
            )
        }

        Picker.Hospital -> {
            OptionDialog(
                title = stringResource(Res.string.claim_field_hospital),
                options = catalog.hospitals + otherHospital,
                selected = if (form.otherHospital) otherHospital else form.hospital.ifEmpty { null },
                onSelect = {
                    edit(if (it == otherHospital) FormEdit.OtherHospital else FormEdit.Hospital(it))
                    picker = null
                },
                onDismiss = { picker = null },
            )
        }

        Picker.Admit -> {
            TLifeDatePickerDialog(
                initialIso = form.admitDate.ifEmpty { null },
                confirmLabel = stringResource(Res.string.action_ok),
                maxIso = state.today,
                onConfirm = {
                    edit(FormEdit.AdmitDate(it))
                    picker = null
                },
                onDismiss = { picker = null },
            )
        }

        Picker.Discharge -> {
            TLifeDatePickerDialog(
                initialIso = form.dischargeDate.ifEmpty { null },
                confirmLabel = stringResource(Res.string.action_ok),
                minIso = form.admitDate.ifEmpty { null },
                maxIso = state.today,
                onConfirm = {
                    edit(FormEdit.DischargeDate(it))
                    picker = null
                },
                onDismiss = { picker = null },
            )
        }

        else -> {
            Unit
        }
    }
}

@Composable
private fun PolicyCard(state: ClaimWizardStore.State) {
    val colors = TLifeTheme.colors
    TLifeCard {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(Res.string.claim_field_policy),
                style = TLifeTheme.typography.caption,
                color = colors.textMuted,
            )
            Text(state.display.policyNumber, style = TLifeTheme.typography.titleSmall, color = colors.text)
            Text(state.display.insuredName, style = TLifeTheme.typography.body, color = colors.textSecondary)
        }
    }
}

@Composable
internal fun PayoutStep(
    state: ClaimWizardStore.State,
    edit: (FormEdit) -> Unit,
    onPick: (AttachmentSlot) -> Unit,
    onIntent: (ClaimWizardStore.Intent) -> Unit,
) {
    val form = state.form
    val catalog = state.catalog ?: return
    var bankPicker by remember { mutableStateOf(false) }
    SegmentedControl(
        labels =
            listOf(
                stringResource(Res.string.claim_payout_transfer),
                stringResource(Res.string.claim_payout_cheque),
            ),
        selectedIndex = form.payout.ordinal,
        onSelect = { edit(FormEdit.Payout(PayoutMethod.entries[it])) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (form.payout == PayoutMethod.Cheque) {
        Alert(text = stringResource(Res.string.claim_cheque_note), kind = AlertKind.Info)
        return
    }
    SelectField(
        label = stringResource(Res.string.claim_field_bank),
        value = form.bank,
        placeholder = stringResource(Res.string.claim_pick_option),
        onClick = { bankPicker = true },
        required = true,
        error = state.errorText(ClaimField.Bank),
    )
    LabeledTextField(
        label = stringResource(Res.string.claim_field_account_name),
        value = form.accountName,
        onValueChange = { edit(FormEdit.AccountName(it)) },
        required = true,
        error = state.errorText(ClaimField.AccountName),
    )
    LabeledTextField(
        label = stringResource(Res.string.claim_field_account_number),
        value = form.accountNumber,
        onValueChange = { edit(FormEdit.AccountNumber(it)) },
        required = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        error = state.errorText(ClaimField.AccountNumber),
    )
    SlotBox(state, AttachmentSlot.BankBook, Res.string.claim_doc_bank_book, true, ClaimField.BankBook, onPick, onIntent)
    if (bankPicker) {
        OptionDialog(
            title = stringResource(Res.string.claim_field_bank),
            options = catalog.banks,
            selected = form.bank.ifEmpty { null },
            onSelect = {
                edit(FormEdit.Bank(it))
                bankPicker = false
            },
            onDismiss = { bankPicker = false },
        )
    }
}

@Composable
internal fun DocumentsStep(
    state: ClaimWizardStore.State,
    onPick: (AttachmentSlot) -> Unit,
    onIntent: (ClaimWizardStore.Intent) -> Unit,
) {
    SlotBox(state, AttachmentSlot.Receipt, Res.string.claim_doc_receipt, true, ClaimField.Documents, onPick, onIntent)
    SlotBox(
        state,
        AttachmentSlot.MedicalCert,
        Res.string.claim_doc_medical_cert,
        true,
        ClaimField.Documents,
        onPick,
        onIntent,
    )
    SlotBox(state, AttachmentSlot.Other, Res.string.claim_doc_other, false, null, onPick, onIntent)
}

@Composable
private fun SlotBox(
    state: ClaimWizardStore.State,
    slot: AttachmentSlot,
    label: StringResource,
    required: Boolean,
    errorField: ClaimField?,
    onPick: (AttachmentSlot) -> Unit,
    onIntent: (ClaimWizardStore.Intent) -> Unit,
) {
    val files = state.display.files[slot].orEmpty()
    // The documents error names no particular box: show it on every required box that is still empty.
    val error = if (errorField != null && files.isEmpty()) state.errorText(errorField) else null
    AttachmentBox(
        label = stringResource(label),
        files = files,
        onAdd = { onPick(slot) },
        onRemove = { onIntent(ClaimWizardStore.Intent.RemoveFile(slot, it)) },
        addLabel = stringResource(Res.string.claim_add_file),
        required = required,
        hint = stringResource(Res.string.claim_doc_hint),
        error = error,
        busy = state.pickingSlot != null,
        canAdd = slot == AttachmentSlot.Other || files.size < MAX_FILES_PER_BOX,
    )
}

@Composable
internal fun SummaryStep(state: ClaimWizardStore.State, edit: (FormEdit) -> Unit, onGoTo: (Int) -> Unit) {
    state.display.summary
        .forEach { section ->
            TLifeCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { SectionTitle(stringResource(section.title)) }
                        TextActionButton(
                            text = stringResource(Res.string.claim_edit),
                            onClick = { onGoTo(section.step) },
                            color = TLifeTheme.colors.brandText,
                        )
                    }
                    section.rows.forEach { SummaryKeyValue(it) }
                }
            }
        }
    CheckboxRow(
        checked = state.form.certified,
        onCheckedChange = { edit(FormEdit.Certified(it)) },
        text = stringResource(Res.string.claim_certify),
    )
    state.errorText(ClaimField.Certify)?.let { Alert(text = it, kind = AlertKind.Error) }
}

@Composable
internal fun OtpDialog(otp: OtpState, onIntent: (ClaimWizardStore.Intent) -> Unit) {
    val focus = remember { FocusRequester() }
    CenterModal(onDismiss = if (otp.submitting) null else ({ onIntent(ClaimWizardStore.Intent.CloseOtp) })) {
        ModalTitle(stringResource(Res.string.claim_otp_title))
        Text(
            text = stringResource(Res.string.claim_otp_hint, otp.reference),
            style = TLifeTheme.typography.body,
            color = TLifeTheme.colors.textSecondary,
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = TLifeSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
        ) {
            OtpCodeField(
                value = otp.code,
                onValueChange = { onIntent(ClaimWizardStore.Intent.OtpChanged(it)) },
                length = OTP_LENGTH,
                enabled = !otp.submitting,
                isError = otp.error != null,
                focusRequester = focus,
                modifier = Modifier.fillMaxWidth(),
            )
            otp.error?.let { Alert(text = stringResource(it.message), kind = AlertKind.Error) }
        }
        PrimaryButton(
            text = stringResource(Res.string.claim_otp_confirm),
            onClick = { onIntent(ClaimWizardStore.Intent.SubmitOtp) },
            enabled = otp.code.length == OTP_LENGTH,
            loading = otp.submitting,
            modifier = Modifier.fillMaxWidth(),
        )
        TextActionButton(
            text =
                if (otp.resendIn > 0) {
                    stringResource(Res.string.claim_otp_resend_in, otp.resendIn)
                } else {
                    stringResource(Res.string.claim_otp_resend)
                },
            onClick = { onIntent(ClaimWizardStore.Intent.ResendOtp) },
            enabled = otp.resendIn == 0 && !otp.submitting && !otp.resending,
        )
        TextActionButton(
            text = stringResource(Res.string.action_cancel),
            onClick = { onIntent(ClaimWizardStore.Intent.CloseOtp) },
            enabled = !otp.submitting,
        )
    }
}
