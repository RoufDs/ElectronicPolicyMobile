package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

private const val HIGHLIGHT_ALPHA = 0.14f
private const val RING_BASE_ALPHA = 0.22f
private const val AVATAR_HALO_ALPHA = 0.22f
private const val TRACK_ALPHA = 0.3f
private const val INACTIVE_DOT_ALPHA = 0.5f
private const val RING_PERIOD_MS = 2600
private const val RING_PULSE_DP = 6
private const val BAR_PERIOD_MS = 1200
private const val BAR_REDUCED_POSITION = 0.3f
private const val BAR_START = -0.4f
private const val BAR_WIDTH_FRACTION = 0.4f
private const val RING_CENTER_Y = 0.44f
private val RING_RADII = listOf(130, 200, 280)
private val RING_ALPHAS = listOf(0.22f, 0.14f, 0.08f)
private const val HERO_MID_STOP = 0.55f
private const val GLOW_FADE_AT = 0.7f
private const val GLOW_ALPHA = 0.55f
private const val LOWER_BAR_ALPHA = 0.18f

/** V6 vertical hero gradient: F38A3F, EE7125 at 55%, E2671B. */
@Composable
fun heroBrush(): Brush {
    val colors = TLifeTheme.colors
    return Brush.verticalGradient(0f to colors.heroStart, HERO_MID_STOP to colors.heroMid, 1f to colors.heroEnd)
}

/** V6 splash gradient: like the hero but ending in the deeper D85E14. */
@Composable
fun splashBrush(): Brush {
    val colors = TLifeTheme.colors
    return Brush.verticalGradient(0f to colors.heroStart, HERO_MID_STOP to colors.heroMid, 1f to colors.primary)
}

/**
 * V6 hero: orange gradient with rounded bottom corners and a soft light swoosh in the top-right corner
 * (kept away from the text column). Pads for the status bar.
 */
@Composable
fun HeroHeader(
    modifier: Modifier = Modifier,
    shape: Shape = TLifeTheme.shapes.hero,
    content: @Composable ColumnScope.() -> Unit,
) {
    StatusBarIcons(light = true)
    val brush = heroBrush()
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(brush)
                .drawBehind {
                    val glowRadius = 130.dp.toPx()
                    val center = Offset(size.width - 40.dp.toPx(), 40.dp.toPx())
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                0f to Color(0xFFFFE2C8).copy(alpha = GLOW_ALPHA),
                                1f to Color(0xFFFFE2C8).copy(alpha = 0f),
                                center = center,
                                radius = glowRadius / GLOW_FADE_AT,
                            ),
                        radius = glowRadius,
                        center = center,
                    )
                    drawSkewedSlab(
                        left = -140.dp.toPx(),
                        top = size.height - 40.dp.toPx() - 120.dp.toPx(),
                        width = 380.dp.toPx(),
                        height = 120.dp.toPx(),
                        radius = 110.dp.toPx(),
                        startAlpha = LOWER_BAR_ALPHA,
                        endAlpha = 0f,
                    )
                }.windowInsetsPadding(WindowInsets.statusBars),
        content = content,
    )
}

/** White surface with rounded top corners and a grab handle, overlapping a hero (V6 sheet). */
@Composable
fun BottomSheetSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TLifeTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(TLifeTheme.shapes.sheet)
                .background(colors.surface)
                .padding(top = 18.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .background(colors.line, TLifeTheme.shapes.pill),
        )
        content()
    }
}

/** Carousel dots: the selected dot grows from 8dp to 26dp (V6 welcome). Each dot is a 44dp tall target. */
@Composable
fun PagerDots(
    count: Int,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: ((Int) -> Unit)? = null,
    description: String? = null,
    onColor: Color = TLifeTheme.colors.onHero,
) {
    val reduced = rememberReducedMotion()
    Row(
        modifier = modifier.semantics { description?.let { contentDescription = it } },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val on = index == selected
            val dotWidth by animateDpAsState(if (on) 26.dp else 8.dp, TLifeMotion.dot(reduced))
            val color by animateColorAsState(
                if (on) onColor else onColor.copy(alpha = INACTIVE_DOT_ALPHA),
                TLifeMotion.dot(reduced),
            )
            val tap =
                if (onSelect != null) {
                    Modifier.clickable(role = Role.Button) { onSelect(index) }
                } else {
                    Modifier
                }
            Box(
                modifier = Modifier.heightIn(min = TLifeSpacing.touchTarget).padding(horizontal = 2.dp).then(tap),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(dotWidth).height(8.dp).background(color, TLifeTheme.shapes.pill))
            }
        }
    }
}

/** Circle with an initial and a soft halo, used on Login. */
@Composable
fun AvatarCircle(
    initial: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    val colors = TLifeTheme.colors
    Box(
        modifier = modifier.size(size + 12.dp).background(Color.White.copy(alpha = AVATAR_HALO_ALPHA), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(size).background(colors.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = initial, style = TLifeTheme.typography.headlineLarge, color = colors.primary)
        }
    }
}

/** Three concentric thin rings behind the splash logo; they breathe slowly unless motion is reduced. */
@Composable
fun RingsBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val reduced = rememberReducedMotion()
    val pulse: Float
    if (reduced) {
        pulse = 0f
    } else {
        val transition = rememberInfiniteTransition(label = "rings")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(RING_PERIOD_MS, easing = LinearEasing), RepeatMode.Reverse),
            label = "ringsPulse",
        )
        pulse = value
    }
    Box(
        modifier =
            modifier.drawBehind {
                val center = Offset(size.width / 2f, size.height * RING_CENTER_Y)
                RING_RADII.forEachIndexed { index, dp ->
                    drawCircle(
                        color = Color.White.copy(alpha = RING_ALPHAS[index]),
                        radius = (dp + pulse * RING_PULSE_DP * (index + 1)).dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** 120dp track with a white bar sliding left to right forever (splash "checking..." indicator). */
@Composable
fun IndeterminateSlideBar(
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val reduced = rememberReducedMotion()
    val progress: Float
    if (reduced) {
        progress = BAR_REDUCED_POSITION
    } else {
        val transition = rememberInfiniteTransition(label = "slideBar")
        val value by transition.animateFloat(
            initialValue = BAR_START,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    tween(BAR_PERIOD_MS, easing = TLifeMotion.emphasized),
                    RepeatMode.Restart,
                ),
            label = "slideBarProgress",
        )
        progress = value
    }
    Canvas(
        modifier =
            modifier
                .size(width = 120.dp, height = 4.dp)
                .clip(TLifeTheme.shapes.pill)
                .semantics { description?.let { contentDescription = it } },
    ) {
        drawRect(Color.White.copy(alpha = TRACK_ALPHA), size = size)
        drawRect(
            Color.White,
            topLeft = Offset(size.width * progress, 0f),
            size = Size(size.width * BAR_WIDTH_FRACTION, size.height),
        )
    }
}
