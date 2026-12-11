package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

private const val DISABLED_ALPHA = 0.5f
private const val ICON_TO_TILE = 0.56f

/** V6 info box (e.g. "contact the Call Center if your number is wrong"). */
@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier) {
    Alert(text = text, modifier = modifier, kind = AlertKind.Info)
}

/** Icon tile + text row on a card (Welcome feature list). */
@Composable
fun FeatureRow(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.surface, TLifeTheme.shapes.card)
                .border(1.dp, colors.line, TLifeTheme.shapes.card)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon = icon)
        Text(text = text, style = TLifeTheme.typography.body, color = colors.text)
    }
}

/** Brand-tinted icon on a soft tile. Defaults: the 36dp list tile; [iconSize] null = 56% of [size]. */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Int = 36,
    shape: Shape = TLifeTheme.shapes.iconTile,
    iconSize: Int? = null,
) {
    val colors = TLifeTheme.colors
    Box(
        modifier =
            modifier
                .size(size.dp)
                .background(colors.soft, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = colors.brandText,
            modifier = Modifier.size(iconSize?.dp ?: (size * ICON_TO_TILE).dp),
        )
    }
}

/** Green pill confirming a finished step (05b: "ตั้งรหัส PIN เรียบร้อย"). */
@Composable
fun SuccessBadge(text: String, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    Row(
        modifier =
            modifier
                .background(colors.successBackground, TLifeTheme.shapes.pill)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(TLifeIcons.Check, contentDescription = null, tint = colors.success, modifier = Modifier.size(16.dp))
        Text(
            text = text,
            style = TLifeTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
            color = colors.success,
        )
    }
}

/**
 * V6 checkbox row: no card, orange box, 14sp text aligned to the top of the box. The whole row is the touch target.
 * [note] is appended in the muted colour (e.g. "(optional)").
 */
@Composable
fun CheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    note: String? = null,
    annotated: AnnotatedString? = null,
) {
    val colors = TLifeTheme.colors
    val label =
        buildAnnotatedString {
            if (annotated != null) append(annotated) else append(text)
            if (note != null) {
                append(' ')
                withStyle(SpanStyle(color = colors.textMuted)) { append(note) }
            }
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
                .heightIn(min = TLifeSpacing.touchTarget)
                .alpha(if (enabled) 1f else DISABLED_ALPHA),
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors =
                CheckboxDefaults.colors(
                    checkedColor = colors.primary,
                    checkmarkColor = colors.onPrimary,
                    uncheckedColor = colors.textMuted,
                    disabledUncheckedColor = colors.textMuted,
                ),
        )
        Text(
            text = label,
            style = TLifeTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = colors.text,
            modifier = Modifier.padding(top = 2.dp, end = 4.dp),
        )
    }
}

/** Equal-width tabs; now the V6 segmented control. */
@Composable
fun PillTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedControl(labels = labels, selectedIndex = selectedIndex, onSelect = onSelect, modifier = modifier)
}

/** Rounded-square brand mark. */
@Composable
fun AppLogo(mark: String, description: String, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    Box(
        modifier =
            modifier
                .size(96.dp)
                .background(colors.primary, TLifeTheme.shapes.logo)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = mark, style = TLifeTheme.typography.logo, color = colors.onPrimary)
    }
}

private const val ICON_CIRCLE_GLOW_ALPHA = 0.35f

/**
 * V6 hero icon: 84dp circle with the diagonal orange gradient, a soft orange glow and a white icon
 * (lock on OTP, fingerprint on the biometric offer, check on "registration done").
 */
@Composable
fun HeroIconCircle(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Int = 84,
    iconSize: Int = 34,
) {
    val colors = TLifeTheme.colors
    val glow = colors.brand.copy(alpha = ICON_CIRCLE_GLOW_ALPHA)
    Box(
        modifier =
            modifier
                .shadow(14.dp, CircleShape, ambientColor = glow, spotColor = glow)
                .size(size.dp)
                .background(
                    Brush.linearGradient(listOf(colors.gradStart, colors.gradMid, colors.gradEnd)),
                    CircleShape,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.onHero, modifier = Modifier.size(iconSize.dp))
    }
}
