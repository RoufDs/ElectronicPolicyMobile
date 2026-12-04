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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

private const val DISABLED_ALPHA = 0.5f
private const val ICON_TO_TILE = 0.56f

/** Blue information box (e.g. "contact the Call Center if your number is wrong"). */
@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.infoBackground, TLifeTheme.shapes.input)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
    ) {
        Icon(
            TLifeIcons.Info,
            contentDescription = null,
            tint = colors.info,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
        )
        Text(text = text, style = TLifeTheme.typography.label, color = colors.info)
    }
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

/** A whole-row checkbox (the row is the touch target). */
@Composable
fun CheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = TLifeTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(TLifeTheme.shapes.input)
                .background(colors.surface)
                .border(1.dp, colors.line, TLifeTheme.shapes.input)
                .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
                .heightIn(min = TLifeSpacing.touchTarget)
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .alpha(if (enabled) 1f else DISABLED_ALPHA),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors =
                CheckboxDefaults.colors(
                    checkedColor = colors.primary,
                    checkmarkColor = colors.onPrimary,
                    uncheckedColor = colors.fieldLine,
                    disabledUncheckedColor = colors.fieldLine,
                ),
        )
        Text(
            text = text,
            style = TLifeTheme.typography.body,
            color = colors.text,
            modifier = Modifier.padding(end = 8.dp),
        )
    }
}

/** Pill tabs (e.g. one per consent document). Each tab is at least 44dp tall. */
@Composable
fun PillTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier =
                    Modifier
                        .clip(TLifeTheme.shapes.pill)
                        .background(if (selected) colors.primary else colors.surface)
                        .border(1.dp, if (selected) colors.primary else colors.line, TLifeTheme.shapes.pill)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .heightIn(min = TLifeSpacing.touchTarget)
                        .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = TLifeTheme.typography.label,
                    color = if (selected) colors.onPrimary else colors.text,
                )
            }
        }
    }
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
