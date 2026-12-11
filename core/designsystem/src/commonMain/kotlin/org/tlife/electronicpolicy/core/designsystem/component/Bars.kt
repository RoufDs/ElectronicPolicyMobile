package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_back
import org.tlife.electronicpolicy.core.resources.step_label
import org.tlife.electronicpolicy.core.resources.step_progress
import kotlin.math.PI
import kotlin.math.tan

private const val BACK_FILL_ALPHA = 0.18f
private const val BACK_BORDER_ALPHA = 0.38f
private const val HEADER_SHADOW_ALPHA = 0.18f
private const val SWOOSH_ALPHA = 0.2f
private const val FOOT_SHADOW_ALPHA = 0.07f
private const val SWOOSH_SKEW_DEGREES = 28f
private const val STEP_LABEL_SP = 12.5f

/**
 * V6 header slab: vertical orange gradient with 26dp rounded bottom corners, a soft skewed swoosh in the top-right
 * corner and an optional 40dp back button (44dp touch target). [big] is the no-back variant used on PIN and
 * biometric screens (26sp title). White text on the orange is the accepted exception documented in TLifeColors.
 */
@Composable
fun TLifeTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    big: Boolean = onBack == null,
) {
    val colors = TLifeTheme.colors
    StatusBarIcons(light = true) // the header is orange in both themes
    val shape = TLifeTheme.shapes.hero
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .shadow(
                    8.dp,
                    shape,
                    ambientColor = colors.brand.copy(alpha = HEADER_SHADOW_ALPHA),
                    spotColor = colors.brand.copy(alpha = HEADER_SHADOW_ALPHA),
                ).clip(shape)
                .background(Brush.verticalGradient(listOf(colors.heroStart, colors.heroMid, colors.heroEnd)))
                .drawBehind { drawSwoosh() }
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(
                    start = if (big) 18.dp else 12.dp,
                    end = if (big) 18.dp else 12.dp,
                    top = if (big) 6.dp else 4.dp,
                    bottom = if (big) 20.dp else 16.dp,
                ).heightIn(min = TLifeSpacing.touchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) BackButton(onBack)
        Text(
            text = title,
            style = if (big) TLifeTheme.typography.display else TLifeTheme.typography.title,
            color = colors.onHero,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .semantics { heading() },
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier =
                    Modifier
                        .heightIn(min = TLifeSpacing.touchTarget)
                        .clip(TLifeTheme.shapes.input)
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = TLifeTheme.typography.body.copy(textDecoration = TextDecoration.Underline),
                    color = colors.onHero,
                )
            }
        }
    }
}

/** Translucent circular back button on an orange header: 40dp drawn, 44dp to tap. */
@Composable
fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val backLabel = stringResource(Res.string.action_back)
    Box(
        modifier =
            modifier
                .size(TLifeSpacing.touchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = backLabel, onClick = onBack)
                .semantics { contentDescription = backLabel },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.onHero.copy(alpha = BACK_FILL_ALPHA))
                    .border(1.dp, colors.onHero.copy(alpha = BACK_BORDER_ALPHA), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(TLifeIcons.ArrowBack, contentDescription = null, tint = colors.onHero, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * A translucent slab sheared like CSS `skewX(-28deg)` about its vertical centre: corners `0 r 0 r` (top-right and
 * bottom-left rounded), filled with a left-to-right white fade from [startAlpha] to [endAlpha]. Used for the
 * header swoosh (V6: right -80, top -26, 250x86, r 80) and the Welcome hero's lower-left bar.
 */
internal fun DrawScope.drawSkewedSlab(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    radius: Float,
    startAlpha: Float,
    endAlpha: Float,
) {
    val centerY = top + height / 2f
    val skew = tan(SWOOSH_SKEW_DEGREES * PI.toFloat() / 180f)

    fun x(px: Float, py: Float) = px + skew * (centerY - py)
    val r = radius.coerceAtMost(height)
    val right = left + width
    val bottom = top + height
    val path =
        Path().apply {
            moveTo(x(left, top), top)
            lineTo(x(right - r, top), top)
            quadraticTo(x(right, top), top, x(right, top + r), top + r)
            lineTo(x(right, bottom), bottom)
            lineTo(x(left + r, bottom), bottom)
            quadraticTo(x(left, bottom), bottom, x(left, bottom - r), bottom - r)
            close()
        }
    drawPath(
        path,
        brush =
            Brush.horizontalGradient(
                listOf(Color.White.copy(alpha = startAlpha), Color.White.copy(alpha = endAlpha)),
                startX = left,
                endX = right,
            ),
    )
}

private fun DrawScope.drawSwoosh() {
    val w = 250.dp.toPx()
    drawSkewedSlab(
        left = size.width + 80.dp.toPx() - w,
        top = -26.dp.toPx(),
        width = w,
        height = 86.dp.toPx(),
        radius = 80.dp.toPx(),
        startAlpha = 0f,
        endAlpha = SWOOSH_ALPHA,
    )
}

/**
 * V6 foot: white sheet with 24dp rounded top corners and a soft upward shadow, holding the primary action.
 * Pads for the navigation bar.
 */
@Composable
fun BottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TLifeTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .shadow(
                    12.dp,
                    TLifeTheme.shapes.foot,
                    ambientColor = Color(0xFF281405).copy(alpha = FOOT_SHADOW_ALPHA),
                    spotColor = Color(0xFF281405).copy(alpha = FOOT_SHADOW_ALPHA),
                ).background(colors.surface, TLifeTheme.shapes.foot)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** "Step n of total": optional orange step name above four 6dp bars (filled ones use the V6 diagonal gradient). */
@Composable
fun StepProgress(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier,
    label: String? = stringResource(Res.string.step_label, current, total),
) {
    val colors = TLifeTheme.colors
    val description = stringResource(Res.string.step_progress, current, total)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (label != null) {
            Text(
                text = label,
                style = TLifeTheme.typography.label.copy(fontSize = TextUnit(STEP_LABEL_SP, TextUnitType.Sp)),
                color = colors.primary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.xs)) {
            repeat(total) { index ->
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (index < current) {
                                    Brush.linearGradient(listOf(colors.gradStart, colors.gradMid, colors.gradEnd))
                                } else {
                                    SolidColor(colors.skeleton)
                                },
                            ),
                )
            }
        }
    }
}
