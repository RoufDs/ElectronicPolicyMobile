package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

private const val GLASS_ALPHA = 0.2f
private const val SELECTED_SHADOW_ALPHA = 0.08f

/**
 * V6 segmented control: warm-grey track (radius 14, padding 3) with 38dp items; the selected item is a white
 * pill with orange text and a soft shadow. [onGlass] is the translucent-white variant used on the orange hero
 * (language switch): white text, selected item white with dark-orange text.
 */
@Composable
fun SegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onGlass: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = TLifeTheme.colors
    Row(
        modifier =
            modifier
                .background(
                    if (onGlass) Color.White.copy(alpha = GLASS_ALPHA) else colors.segTrack,
                    TLifeTheme.shapes.alert,
                ).padding(3.dp)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val fill by animateColorAsState(
                if (selected) colors.surface else Color.Transparent,
                animationSpec = tween(TLifeMotion.FIELD_FOCUS_MS),
                label = "segFill",
            )
            val textColor =
                when {
                    selected -> colors.primary
                    onGlass -> colors.onHero
                    else -> colors.textSecondary
                }
            val itemShape = RoundedCornerShape(11.dp)
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = TLifeSpacing.touchTarget)
                        .then(
                            if (selected) {
                                Modifier.shadow(
                                    1.dp,
                                    itemShape,
                                    ambientColor = Color.Black.copy(alpha = SELECTED_SHADOW_ALPHA),
                                    spotColor = Color.Black.copy(alpha = SELECTED_SHADOW_ALPHA),
                                )
                            } else {
                                Modifier
                            },
                        ).clip(itemShape)
                        .background(fill)
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(index) },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style =
                        TLifeTheme.typography.label.copy(
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Light,
                        ),
                    color = textColor,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
