package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_back
import org.tlife.electronicpolicy.core.resources.step_progress

private const val BACK_BUTTON_TINT_ALPHA = 0.18f

/** Hero-colored header with an optional 44dp back button and an optional trailing text action. */
@Composable
fun TLifeTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = TLifeTheme.colors
    StatusBarIcons(light = true) // the hero background is dark in both themes
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.hero)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp)
                .heightIn(min = TLifeSpacing.touchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) {
            val backLabel = stringResource(Res.string.action_back)
            Box(
                modifier =
                    Modifier
                        .size(TLifeSpacing.touchTarget)
                        .clip(CircleShape)
                        .background(colors.onHero.copy(alpha = BACK_BUTTON_TINT_ALPHA))
                        .clickable(role = Role.Button, onClickLabel = backLabel, onClick = onBack)
                        .semantics { contentDescription = backLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    TLifeIcons.ArrowBack,
                    contentDescription = null,
                    tint = colors.onHero,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = title,
            style = TLifeTheme.typography.title,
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

/** Sticky bottom area with a top divider; pads for the navigation bar. */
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
                .background(colors.surface)
                .drawBehind {
                    drawLine(colors.line, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
                }.windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
        content = content,
    )
}

/** "Step n of total" bar used across onboarding. */
@Composable
fun StepProgress(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val description = stringResource(Res.string.step_progress, current, total)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.xs),
    ) {
        repeat(total) { index ->
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(TLifeTheme.shapes.pill)
                        .background(if (index < current) colors.brand else colors.skeleton),
            )
        }
    }
}
