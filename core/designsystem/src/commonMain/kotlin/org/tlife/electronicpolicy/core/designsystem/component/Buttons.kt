package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

private const val DISABLED_CONTAINER_ALPHA = 0.38f
private const val DISABLED_CONTENT_ALPHA = 0.85f

/** Pill-shaped main action (design: primary background, Kanit 16 medium). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = TLifeTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { if (loading) contentDescription = text },
        shape = TLifeTheme.shapes.pill,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                disabledContainerColor = colors.primary.copy(alpha = DISABLED_CONTAINER_ALPHA),
                disabledContentColor = colors.onPrimary.copy(alpha = DISABLED_CONTENT_ALPHA),
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.onPrimary, strokeWidth = 2.dp)
        } else {
            Text(text = text, style = TLifeTheme.typography.button)
        }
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
