package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

private const val SHIMMER_MS = 900
private const val SHIMMER_LOW = 0.45f
private const val CARD_SHADOW_ALPHA = 0.08f
private const val TAB_SHADOW_ALPHA = 0.13f
private const val BADGE_MAX = 99
private const val ROW_LABEL_WEIGHT = 0.45f

/** One tab of [BottomTabBar]. [badge] 0 hides the count. */
data class TabItem(val label: String, val icon: ImageVector, val badge: Int = 0, val badgeDescription: String? = null)

/**
 * V6 floating tab bar: a white pill with a soft shadow; the selected tab shows its icon on a peach pill.
 * Every tab is at least 44dp high; unselected colours use the muted text token so the labels stay AA.
 */
@Composable
fun BottomTabBar(items: List<TabItem>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val shape =
        androidx.compose.foundation.shape
            .RoundedCornerShape(26.dp)
    Row(
        modifier =
            modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                .shadow(
                    10.dp,
                    shape,
                    ambientColor = colors.text.copy(alpha = TAB_SHADOW_ALPHA),
                    spotColor = colors.text.copy(alpha = TAB_SHADOW_ALPHA),
                ).background(colors.surface, shape)
                .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = TLifeSpacing.touchTarget)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .semantics { item.badgeDescription?.let { contentDescription = "${item.label}, $it" } },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Box(
                        modifier =
                            Modifier
                                .background(if (selected) colors.peach else Color.Transparent, TLifeTheme.shapes.input)
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = null,
                            tint = if (selected) colors.brandText else colors.textMuted,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    if (item.badge > 0) CountBadge(item.badge, modifier = Modifier.padding(end = 8.dp))
                }
                Text(
                    text = item.label,
                    style = TLifeTheme.typography.caption,
                    color = if (selected) colors.brandText else colors.textMuted,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Orange count bubble (tab bar, bell). [onBrand] flips the colours for use on the orange header. */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier, onBrand: Boolean = false) {
    val colors = TLifeTheme.colors
    val background = if (onBrand) Color.White else colors.primary
    val foreground = if (onBrand) colors.primary else colors.onPrimary
    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = BADGE_SIZE, minHeight = BADGE_SIZE)
                .background(background, TLifeTheme.shapes.pill)
                .border(2.dp, if (onBrand) colors.primary else colors.surface, TLifeTheme.shapes.pill)
                .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > BADGE_MAX) "$BADGE_MAX+" else count.toString(),
            style =
                TLifeTheme.typography.caption.copy(
                    lineHeight = BADGE_TEXT_SIZE,
                    // Kanit's tall ascent/descent would push the digit off centre; trim it away.
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                ),
            color = foreground,
        )
    }
}

private val BADGE_SIZE = 20.dp
private val BADGE_TEXT_SIZE = 12.sp

/** White rounded card with the V6 soft shadow; content is laid out in a padded column. */
@Composable
fun TLifeCard(
    modifier: Modifier = Modifier,
    background: Color = TLifeTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = TLifeTheme.shapes.card
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .shadow(
                    6.dp,
                    shape,
                    ambientColor = TLifeTheme.colors.text.copy(alpha = CARD_SHADOW_ALPHA),
                    spotColor = TLifeTheme.colors.text.copy(alpha = CARD_SHADOW_ALPHA),
                ).background(background, shape)
                .padding(TLifeSpacing.lg),
        content = content,
    )
}

/** Section heading ("บริการ", "รายการที่ต้องดำเนินการ 2"): a semantic heading with an optional count pill. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, count: Int? = null) {
    Row(
        modifier = modifier.padding(start = 2.dp, top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            style = TLifeTheme.typography.title,
            color = TLifeTheme.colors.text,
            modifier = Modifier.semantics { heading() },
        )
        if (count != null) StatusPill(count.toString(), PillTone.Brand)
    }
}

/** Label on the left (45%), value on the right, with a dashed-looking hairline between rows. */
@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueContent: (@Composable () -> Unit)? = null,
) {
    val colors = TLifeTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = TLifeTheme.typography.body,
                color = colors.textMuted,
                modifier = Modifier.weight(ROW_LABEL_WEIGHT),
            )
            Box(modifier = Modifier.weight(1f - ROW_LABEL_WEIGHT), contentAlignment = Alignment.CenterEnd) {
                if (valueContent != null) {
                    valueContent()
                } else {
                    Text(
                        text = value,
                        style = TLifeTheme.typography.body,
                        color = colors.text,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    }
}

enum class PillTone { Brand, Success, Error, Neutral }

/** Small rounded status label (V6 `.pill`). Colours are AA text on their tinted background. */
@Composable
fun StatusPill(text: String, tone: PillTone, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val (background, foreground) =
        when (tone) {
            PillTone.Brand -> colors.peach to colors.brandText
            PillTone.Success -> colors.successBackground to colors.success
            PillTone.Error -> colors.errBackground to colors.bad
            PillTone.Neutral -> colors.segTrack to colors.textSecondary
        }
    Text(
        text = text,
        style = TLifeTheme.typography.caption,
        color = foreground,
        maxLines = 1,
        modifier = modifier.background(background, TLifeTheme.shapes.pill).padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

/** Placeholder block for loading screens; pulses unless the user asked for reduced motion. */
@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = TLifeTheme.shapes.card) {
    val reduced = rememberReducedMotion()
    val pulse =
        if (reduced) {
            1f
        } else {
            val transition = rememberInfiniteTransition(label = "skeleton")
            val value by transition.animateFloat(
                initialValue = SHIMMER_LOW,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(SHIMMER_MS), RepeatMode.Reverse),
                label = "skeleton-alpha",
            )
            value
        }
    Box(modifier = modifier.alpha(pulse).background(TLifeTheme.colors.skeleton, shape))
}
