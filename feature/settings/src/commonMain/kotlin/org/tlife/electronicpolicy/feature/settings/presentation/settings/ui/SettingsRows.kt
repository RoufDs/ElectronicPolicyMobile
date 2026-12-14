package org.tlife.electronicpolicy.feature.settings.presentation.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.settings_switch_off
import org.tlife.electronicpolicy.core.resources.settings_switch_on

private const val DISABLED_ALPHA = 0.5f
private const val CHEVRON_ROTATION = 180f

/** Thin divider between the rows of a settings card. */
@Composable
internal fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(TLifeTheme.colors.line))
}

/** Right-pointing chevron (the back arrow turned around). */
@Composable
private fun Chevron() {
    Icon(
        imageVector = TLifeIcons.ArrowBack,
        contentDescription = null,
        tint = TLifeTheme.colors.textMuted,
        modifier = Modifier.size(18.dp).rotate(CHEVRON_ROTATION),
    )
}

@Composable
private fun RowTexts(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = TLifeTheme.typography.body, color = colors.text)
        if (subtitle != null) {
            Text(text = subtitle, style = TLifeTheme.typography.caption, color = colors.textSecondary)
        }
    }
}

/** A tappable row with a chevron: opens another screen. */
@Composable
internal fun NavigationRow(title: String, onClick: () -> Unit, subtitle: String? = null) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = TLifeSpacing.touchTarget)
                .padding(vertical = TLifeSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        RowTexts(title, subtitle, Modifier.weight(1f))
        Chevron()
    }
}

/**
 * A row with a switch; the whole row toggles. A disabled switch is dimmed (a save is in flight, or the setting cannot
 * be changed at all: security alerts).
 */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    subtitle: String? = null,
) {
    val state = stringResource(if (checked) Res.string.settings_switch_on else Res.string.settings_switch_off)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
                .semantics { stateDescription = state }
                .heightIn(min = TLifeSpacing.touchTarget)
                .padding(vertical = TLifeSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        RowTexts(title, subtitle, Modifier.weight(1f))
        TLifeSwitch(checked = checked, enabled = enabled)
    }
}

/** The switch itself; the row around it handles the tap, so this one is display-only. */
@Composable
private fun TLifeSwitch(checked: Boolean, enabled: Boolean) {
    val colors = TLifeTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = null,
        enabled = enabled,
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                checkedBorderColor = colors.primary,
                uncheckedThumbColor = colors.textMuted,
                uncheckedTrackColor = colors.surface,
                uncheckedBorderColor = colors.textMuted,
                disabledCheckedThumbColor = colors.onPrimary.copy(alpha = DISABLED_ALPHA),
                disabledCheckedTrackColor = colors.primary.copy(alpha = DISABLED_ALPHA),
                disabledCheckedBorderColor = colors.primary.copy(alpha = DISABLED_ALPHA),
                disabledUncheckedThumbColor = colors.textMuted.copy(alpha = DISABLED_ALPHA),
                disabledUncheckedTrackColor = colors.surface,
                disabledUncheckedBorderColor = colors.textMuted.copy(alpha = DISABLED_ALPHA),
            ),
    )
}

/** Round avatar with the customer's initial, on a card (the design-system avatar is for the orange hero). */
@Composable
internal fun ProfileAvatar(initial: String, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    Box(
        modifier = modifier.size(48.dp).clip(CircleShape).background(colors.soft),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = initial, style = TLifeTheme.typography.headline, color = colors.brandText)
    }
}
