package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.otp_field_description
import org.tlife.electronicpolicy.core.resources.pin_delete
import org.tlife.electronicpolicy.core.resources.pin_face_button
import org.tlife.electronicpolicy.core.resources.pin_progress_description

/**
 * One hidden text field drawn as [length] boxes, so paste and SMS autofill work. The value is
 * always digits only and the cursor is kept at the end.
 */
@Composable
fun OtpCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    enabled: Boolean = true,
    isError: Boolean = false,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val colors = TLifeTheme.colors
    var focused by remember { mutableStateOf(false) }
    val description = stringResource(Res.string.otp_field_description)
    BasicTextField(
        value = TextFieldValue(value, selection = TextRange(value.length)),
        onValueChange = { onValueChange(it.text.filter(Char::isDigit).take(length)) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        modifier =
            modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = description },
        decorationBox = {
            Row(horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
                repeat(length) { index ->
                    val active = focused && enabled && index == value.length.coerceAtMost(length - 1)
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(56.dp)
                                .background(colors.field, TLifeTheme.shapes.input)
                                .border(
                                    width = if (active || isError) 2.dp else 1.dp,
                                    color =
                                        when {
                                            isError -> colors.bad
                                            active -> colors.brand
                                            else -> colors.fieldLine
                                        },
                                    shape = TLifeTheme.shapes.input,
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = value.getOrNull(index)?.toString().orEmpty(),
                            style = TLifeTheme.typography.code,
                            color = colors.text,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        },
    )
}

/** Filled / empty dots showing how many PIN digits were entered. */
@Composable
fun PinDots(filled: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val description = stringResource(Res.string.pin_progress_description, filled, total)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.lg),
    ) {
        repeat(total) { index ->
            Box(
                modifier =
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (index < filled) colors.brand else colors.background)
                        .border(2.dp, colors.brand, CircleShape),
            )
        }
    }
}

/** 3x4 keypad: digits, an optional face-scan key (bottom-left) and backspace (bottom-right). */
@Composable
fun NumericKeypad(
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onFace: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                row.forEach { digit -> DigitKey(digit, enabled) { onDigit(digit) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            if (onFace != null) FaceKey(enabled, onFace) else Spacer(Modifier.size(KEY_SIZE.dp))
            DigitKey(0, enabled) { onDigit(0) }
            DeleteKey(enabled, onDelete)
        }
    }
}

private const val KEY_SIZE = 68

@Composable
private fun DigitKey(digit: Int, enabled: Boolean, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    Box(
        modifier =
            Modifier
                .size(KEY_SIZE.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.line, CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = digit.toString(), style = TLifeTheme.typography.keypad, color = colors.text)
    }
}

@Composable
private fun FaceKey(enabled: Boolean, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    val label = stringResource(Res.string.pin_face_button)
    Box(
        modifier =
            Modifier
                .size(KEY_SIZE.dp)
                .clip(CircleShape)
                .background(colors.soft)
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(TLifeIcons.FaceScan, contentDescription = null, tint = colors.brandText, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun DeleteKey(enabled: Boolean, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    val label = stringResource(Res.string.pin_delete)
    Box(
        modifier =
            Modifier
                .size(KEY_SIZE.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            TLifeIcons.Backspace,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(26.dp),
        )
    }
}
