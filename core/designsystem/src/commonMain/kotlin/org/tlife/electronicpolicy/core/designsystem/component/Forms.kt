@file:OptIn(ExperimentalMaterial3Api::class)

package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.common.format.epochDayToIso
import org.tlife.electronicpolicy.core.common.format.isoToEpochDay
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.action_remove
import org.tlife.electronicpolicy.core.resources.field_required_description
import org.tlife.electronicpolicy.core.resources.field_required_mark

private const val MILLIS_PER_DAY = 86_400_000L
private const val OPTION_LIST_MAX_HEIGHT_DP = 340
private const val FIELD_BORDER_DP = 1.5

/**
 * A field that looks like [LabeledTextField] but opens a picker when tapped ([onClick]): a list of options, a
 * date. [value] empty shows [placeholder].
 */
@Composable
fun SelectField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    enabled: Boolean = true,
    error: String? = null,
    helper: String? = null,
    icon: ImageVector = TLifeFilledIcons.ChevronDown,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val requiredDescription = stringResource(Res.string.field_required_description)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row {
            Text(text = label, style = typography.label, color = colors.text)
            if (required) {
                Text(
                    text = " " + stringResource(Res.string.field_required_mark),
                    style = typography.label,
                    color = colors.brand,
                    modifier = Modifier.semantics { contentDescription = requiredDescription },
                )
            }
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .background(colors.field, TLifeTheme.shapes.input)
                    .border(
                        FIELD_BORDER_DP.dp,
                        if (error !=
                            null
                        ) {
                            colors.bad
                        } else {
                            colors.fieldLine
                        },
                        TLifeTheme.shapes.input,
                    ).clip(TLifeTheme.shapes.input)
                    .clickable(enabled = enabled, role = Role.DropdownList, onClick = onClick)
                    .padding(horizontal = 12.dp)
                    .semantics {
                        contentDescription = if (value.isEmpty()) label else "$label, $value"
                        if (error != null) error(error)
                    },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
        ) {
            Text(
                text = value.ifEmpty { placeholder },
                style = typography.input,
                color = if (value.isEmpty()) colors.textMuted else colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
        }
        when {
            error != null -> Text(text = error, style = typography.caption.copy(fontSize = 12.5.sp), color = colors.bad)
            helper != null -> Text(text = helper, style = typography.caption, color = colors.textMuted)
        }
    }
}

/** A modal list of [options] (radio rows) with a cancel action; tapping a row selects it and closes. */
@Composable
fun OptionDialog(
    title: String,
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = TLifeTheme.colors
    CenterModal(onDismiss = onDismiss) {
        ModalTitle(title)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = OPTION_LIST_MAX_HEIGHT_DP.dp)
                    .verticalScroll(rememberScrollState()),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = TLifeSpacing.touchTarget)
                            .clip(TLifeTheme.shapes.input)
                            .background(if (isSelected) colors.peach else colors.surface)
                            .clickable(role = Role.RadioButton) { onSelect(option) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .semantics { this.selected = isSelected },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
                ) {
                    Text(
                        text = option,
                        style =
                            TLifeTheme.typography.body.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                        color = if (isSelected) colors.brandText else colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            TLifeIcons.Check,
                            contentDescription = null,
                            tint = colors.brandText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        TextActionButton(text = stringResource(Res.string.action_cancel), onClick = onDismiss)
    }
}

/**
 * Calendar dialog on the TLife colours. Dates are ISO `yyyy-MM-dd`; [minIso] / [maxIso] bound what can be picked
 * (e.g. no future dates for a hospital visit).
 */
@Composable
fun TLifeDatePickerDialog(
    initialIso: String?,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    minIso: String? = null,
    maxIso: String? = null,
) {
    val colors = TLifeTheme.colors
    val minDay = minIso?.let(::isoToEpochDay)
    val maxDay = maxIso?.let(::isoToEpochDay)
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = initialIso?.let(::isoToEpochDay)?.times(MILLIS_PER_DAY),
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val day = utcTimeMillis.floorDiv(MILLIS_PER_DAY)
                        return (minDay == null || day >= minDay) && (maxDay == null || day <= maxDay)
                    }
                },
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = { state.selectedDateMillis?.let { onConfirm(epochDayToIso(it.floorDiv(MILLIS_PER_DAY))) } },
                modifier = Modifier.heightIn(min = TLifeSpacing.touchTarget),
            ) { Text(confirmLabel, style = TLifeTheme.typography.button, color = colors.brandText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = TLifeSpacing.touchTarget)) {
                Text(
                    stringResource(Res.string.action_cancel),
                    style = TLifeTheme.typography.button,
                    color = colors.textSecondary,
                )
            }
        },
        colors = DatePickerDefaults.colors(containerColor = colors.surface),
    ) {
        DatePicker(
            state = state,
            colors =
                DatePickerDefaults.colors(
                    containerColor = colors.surface,
                    titleContentColor = colors.textSecondary,
                    headlineContentColor = colors.text,
                    weekdayContentColor = colors.textMuted,
                    subheadContentColor = colors.textSecondary,
                    yearContentColor = colors.text,
                    currentYearContentColor = colors.brandText,
                    selectedYearContentColor = colors.onPrimary,
                    selectedYearContainerColor = colors.primary,
                    dayContentColor = colors.text,
                    disabledDayContentColor = colors.textMuted,
                    selectedDayContentColor = colors.onPrimary,
                    selectedDayContainerColor = colors.primary,
                    todayContentColor = colors.brandText,
                    todayDateBorderColor = colors.brand,
                ),
        )
    }
}

/** One attached file as the box shows it. [sizeText] is already formatted. */
data class AttachmentFileUi(val id: String, val name: String, val sizeText: String)

/**
 * A document slot: label (with the required mark), the files attached so far (each removable), and an add button
 * that calls [onAdd] (the caller then offers camera / photos / file).
 */
@Composable
fun AttachmentBox(
    label: String,
    files: List<AttachmentFileUi>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    addLabel: String,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    hint: String? = null,
    error: String? = null,
    busy: Boolean = false,
    canAdd: Boolean = true,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val removeLabel = stringResource(Res.string.action_remove)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.surface, TLifeTheme.shapes.card)
                .border(FIELD_BORDER_DP.dp, if (error != null) colors.bad else colors.line, TLifeTheme.shapes.card)
                .padding(TLifeSpacing.md),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = typography.label,
                color = colors.text,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (required) {
                Text(
                    text = " " + stringResource(Res.string.field_required_mark),
                    style = typography.label,
                    color = colors.brand,
                )
            }
        }
        if (hint != null) Text(text = hint, style = typography.caption, color = colors.textMuted)
        files.forEach { file ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(colors.field, TLifeTheme.shapes.input)
                        .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
            ) {
                Icon(
                    TLifeFilledIcons.Document,
                    contentDescription = null,
                    tint = colors.brand,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        text = file.name,
                        style = typography.body,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(text = file.sizeText, style = typography.caption, color = colors.textMuted)
                }
                Box(
                    modifier =
                        Modifier
                            .size(TLifeSpacing.touchTarget)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = removeLabel) { onRemove(file.id) }
                            .semantics { contentDescription = "$removeLabel ${file.name}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        TLifeFilledIcons.Close,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        if (canAdd) {
            OutlinedPillButton(text = addLabel, onClick = onAdd, enabled = !busy, small = true)
        }
        if (error != null) Text(text = error, style = typography.caption.copy(fontSize = 12.5.sp), color = colors.bad)
    }
}

/** One step of a [StatusTimeline]; [badge] is a small pill next to the label (e.g. "more documents requested"). */
data class TimelineStepUi(val label: String, val reached: Boolean, val badge: String? = null)

/** Vertical progress of a request: filled dots for the steps reached, outlined for the ones still to come. */
@Composable
fun StatusTimeline(steps: List<TimelineStepUi>, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier =
                            Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (step.reached) colors.brand else colors.surface)
                                .border(2.dp, if (step.reached) colors.brand else colors.fieldLine, CircleShape),
                    )
                    if (index < steps.lastIndex) {
                        Box(
                            Modifier
                                .size(width = 2.dp, height = 26.dp)
                                .background(if (steps[index + 1].reached) colors.brand else colors.fieldLine),
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = step.label,
                        style =
                            TLifeTheme.typography.body.copy(
                                fontWeight = if (step.reached) FontWeight.Medium else FontWeight.Normal,
                            ),
                        color = if (step.reached) colors.text else colors.textMuted,
                    )
                    if (step.badge != null) StatusPill(step.badge, PillTone.Brand)
                }
            }
        }
    }
}
