package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm, Alignment.CenterHorizontally),
            ) {
                repeat(length) { index ->
                    val active = focused && enabled && index == value.length.coerceAtMost(length - 1)
                    val ring by animateColorAsState(
                        if (active) colors.brand.copy(alpha = OTP_RING_ALPHA) else Color.Transparent,
                        animationSpec = tween(TLifeMotion.FIELD_FOCUS_MS),
                        label = "otpRing",
                    )
                    Box(
                        modifier =
                            Modifier
                                .size(width = 46.dp, height = 56.dp)
                                .drawBehind {
                                    val spread = OTP_RING_DP.dp.toPx()
                                    drawRoundRect(
                                        color = ring,
                                        topLeft = Offset(-spread / 2f, -spread / 2f),
                                        size = Size(size.width + spread, size.height + spread),
                                        cornerRadius = CornerRadius(OTP_RADIUS_DP.dp.toPx() + spread / 2f),
                                        style = Stroke(width = spread),
                                    )
                                }.background(colors.field, TLifeTheme.shapes.input)
                                .border(
                                    width = 1.5.dp,
                                    color =
                                        when {
                                            active -> colors.brand
                                            isError -> colors.bad
                                            else -> OTP_BORDER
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

/**
 * Filled / empty dots showing how many PIN digits were entered (16dp, 2dp orange border, gap 16).
 * [onHero] is the white variant used on the orange Login hero.
 */
@Composable
fun PinDots(filled: Int, total: Int, modifier: Modifier = Modifier, onHero: Boolean = false) {
    val colors = TLifeTheme.colors
    val accent = if (onHero) colors.onHero else colors.brand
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
                        .background(if (index < filled) accent else Color.Transparent)
                        .border(2.dp, accent, CircleShape),
            )
        }
    }
}

/**
 * V6 keypad: 3 columns that share the width (34dp side padding, 12dp row gap); every key is a true circle
 * ([KEY_SIZE] dp) centred in its column. Bottom row: optional fingerprint key, 0, backspace. Keys fill #F6F3F0
 * and flash peach while pressed.
 */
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
        modifier = modifier.fillMaxWidth().padding(horizontal = 34.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                row.forEach { digit -> DigitKey(digit, enabled, Modifier.weight(1f)) { onDigit(digit) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            if (onFace != null) {
                FunctionKey(
                    enabled,
                    Modifier.weight(1f),
                    stringResource(Res.string.pin_face_button),
                    TLifeIcons.Fingerprint,
                    30,
                    onFace,
                )
            } else {
                Spacer(Modifier.weight(1f).height(KEY_SIZE.dp))
            }
            DigitKey(0, enabled, Modifier.weight(1f)) { onDigit(0) }
            FunctionKey(
                enabled,
                Modifier.weight(1f),
                stringResource(Res.string.pin_delete),
                TLifeIcons.Backspace,
                26,
                onDelete,
            )
        }
    }
}

private const val KEY_SIZE = 72
private const val OTP_RING_ALPHA = 0.14f
private const val OTP_RING_DP = 4
private const val OTP_RADIUS_DP = 14
private val OTP_BORDER = Color(0xFFE2E2E2)

@Composable
private fun DigitKey(digit: Int, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(modifier = modifier.height(KEY_SIZE.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .size(KEY_SIZE.dp)
                    .clip(CircleShape)
                    .background(if (pressed) colors.peach else colors.keyFill)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = digit.toString(), style = TLifeTheme.typography.keypad, color = colors.text)
        }
    }
}

/** Transparent key with an orange icon (fingerprint or backspace). */
@Composable
private fun FunctionKey(
    enabled: Boolean,
    modifier: Modifier,
    label: String,
    icon: ImageVector,
    iconSize: Int,
    onClick: () -> Unit,
) {
    val colors = TLifeTheme.colors
    Box(modifier = modifier.height(KEY_SIZE.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .size(KEY_SIZE.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
                    .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(iconSize.dp))
        }
    }
}
