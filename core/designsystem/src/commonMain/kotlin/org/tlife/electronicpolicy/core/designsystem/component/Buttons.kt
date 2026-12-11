package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

private const val BUTTON_SHADOW_ALPHA = 0.28f

/**
 * V6 pill main action: vertical orange gradient (F38A3F, EE7125, E2671B), 52dp tall, soft orange glow. Disabled
 * is a flat warm grey with no glow. White text on the orange is the accepted exception in TLifeColors.
 * [small] is the 44dp-touch inline variant.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    small: Boolean = false,
) {
    val colors = TLifeTheme.colors
    val active = enabled && !loading
    val shape = if (small) RoundedCornerShape(20.dp) else TLifeTheme.shapes.button
    val container = primaryContainer(enabled)
    val glow = colors.brand.copy(alpha = BUTTON_SHADOW_ALPHA)
    Button(
        onClick = onClick,
        enabled = active,
        modifier =
            modifier
                .then(if (small) Modifier else Modifier.fillMaxWidth())
                .heightIn(min = if (small) TLifeSpacing.touchTarget else 52.dp)
                .semantics { if (loading) contentDescription = text }
                .glowShadow(enabled && !small, shape, glow)
                .background(container, shape),
        shape = shape,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = colors.onHero,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = if (loading) colors.onHero else colors.disabledText,
            ),
        contentPadding = PaddingValues(horizontal = if (small) 14.dp else 16.dp, vertical = if (small) 8.dp else 14.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.onHero, strokeWidth = 2.dp)
        } else {
            Text(
                text = text,
                style = TLifeTheme.typography.button.copy(fontSize = if (small) 14.sp else 16.sp),
            )
        }
    }
}

/** V6 ghost pill: white fill, 1.5dp orange border, orange text, no glow. [small] is the inline variant. */
@Composable
fun OutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
) {
    val colors = TLifeTheme.colors
    val shape = if (small) RoundedCornerShape(20.dp) else TLifeTheme.shapes.button
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier
                .then(if (small) Modifier else Modifier.fillMaxWidth())
                .heightIn(min = if (small) TLifeSpacing.touchTarget else 52.dp),
        shape = shape,
        border = BorderStroke(1.5.dp, if (enabled) colors.brand else colors.line),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = colors.surface,
                contentColor = colors.primary,
                disabledContainerColor = colors.surface,
                disabledContentColor = colors.textSecondary,
            ),
        contentPadding = PaddingValues(horizontal = if (small) 14.dp else 16.dp, vertical = if (small) 8.dp else 14.dp),
    ) {
        Text(
            text = text,
            style = TLifeTheme.typography.button.copy(fontSize = if (small) 14.sp else 16.sp),
        )
    }
}

/** Secondary text action (Kanit 15, medium unless [fontWeight] says otherwise), at least 44dp tall. */
@Composable
fun TextActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = TLifeTheme.colors.textSecondary,
    underline: Boolean = false,
    fontWeight: FontWeight = FontWeight.Medium,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = TLifeSpacing.touchTarget),
        colors =
            ButtonDefaults.textButtonColors(
                contentColor = color,
                disabledContentColor = TLifeTheme.colors.textSecondary,
            ),
        shape = TLifeTheme.shapes.pill,
    ) {
        Text(
            text = text,
            style =
                TLifeTheme.typography.button.copy(
                    fontSize = 15.sp,
                    fontWeight = fontWeight,
                    textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None,
                ),
        )
    }
}

@Composable
private fun primaryContainer(enabled: Boolean): Brush {
    val colors = TLifeTheme.colors
    return if (enabled) {
        Brush.verticalGradient(listOf(colors.buttonStart, colors.buttonMid, colors.buttonEnd))
    } else {
        SolidColor(colors.disabledFill)
    }
}

private fun Modifier.glowShadow(visible: Boolean, shape: Shape, glow: Color): Modifier =
    if (visible) shadow(8.dp, shape, ambientColor = glow, spotColor = glow) else this
