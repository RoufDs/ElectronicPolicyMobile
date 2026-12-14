package org.tlife.electronicpolicy.feature.policy.presentation.card.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_close
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.card_menu_change
import org.tlife.electronicpolicy.core.resources.card_menu_claim
import org.tlife.electronicpolicy.core.resources.card_menu_expand
import org.tlife.electronicpolicy.core.resources.card_menu_hint
import org.tlife.electronicpolicy.core.resources.card_menu_history
import org.tlife.electronicpolicy.core.resources.card_menu_info
import org.tlife.electronicpolicy.core.resources.card_menu_pay
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyCardUi
import org.tlife.electronicpolicy.feature.policy.presentation.card.CardAction
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardComponent
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardStore
import org.tlife.electronicpolicy.feature.policy.presentation.ui.PolicyCardView

@Composable
fun PolicyCardContent(component: PolicyCardComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    PolicyCardScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun PolicyCardScreen(
    state: PolicyCardStore.State,
    onIntent: (PolicyCardStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = state.card
    Box(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        Column(Modifier.fillMaxSize()) {
            TLifeTopBar(title = card?.plan.orEmpty(), onBack = onBack)
            val error = state.error
            when {
                card != null -> {
                    CardMenu(card, state.actions, onSelect = { onIntent(PolicyCardStore.Intent.Select(it)) })
                }

                error != null -> {
                    ScreenMessage(
                        message = stringResource(error.message),
                        reference = error.reference,
                        actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                        onAction = { onIntent(PolicyCardStore.Intent.Retry) },
                    )
                }

                else -> {
                    Skeleton(
                        Modifier.padding(TLifeSpacing.lg).fillMaxWidth().height(CARD_SKELETON_HEIGHT),
                        TLifeTheme.shapes.policyCard,
                    )
                }
            }
        }
        if (state.showLandscape && card != null) {
            LandscapeCard(card, onClose = { onIntent(PolicyCardStore.Intent.CloseLandscape) })
        }
    }
}

@Composable
private fun CardMenu(card: PolicyCardUi, actions: List<CardAction>, onSelect: (CardAction) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        PolicyCardView(card = card, large = true)
        actions.chunked(MENU_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { action ->
                    ActionButton(action, onClick = { onSelect(action) }, modifier = Modifier.weight(1f))
                }
                // Keeps the last row's buttons the same width as the others.
                repeat(MENU_COLUMNS - row.size) { Box(Modifier.weight(1f)) }
            }
        }
        Alert(text = stringResource(Res.string.card_menu_hint))
    }
}

@Composable
private fun ActionButton(action: CardAction, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val shape = TLifeTheme.shapes.policyCard
    Column(
        modifier =
            modifier
                .clip(shape)
                .background(colors.surface)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = TLifeSpacing.touchTarget)
                .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconTile(icon = action.icon(), size = ACTION_ICON, shape = CircleShape)
        Text(
            text = stringResource(action.label()),
            style = TLifeTheme.typography.caption,
            color = colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

/** V6 `showLandscape`: the card turned sideways on a dark background, closed with the X. */
@Composable
private fun LandscapeCard(card: PolicyCardUi, onClose: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color(LANDSCAPE_BACKDROP))) {
        val cardLength = maxHeight - LANDSCAPE_MARGIN * 2
        val cardThickness = (maxWidth - LANDSCAPE_MARGIN).coerceAtMost(LANDSCAPE_MAX_THICKNESS)
        Box(Modifier.align(Alignment.Center).requiredSize(cardLength, cardThickness).rotate(ROTATE_DEGREES)) {
            PolicyCardView(card = card, large = true, modifier = Modifier.fillMaxSize())
        }
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(TLifeSpacing.lg)
                    .size(TLifeSpacing.touchTarget)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                TLifeFilledIcons.Close,
                contentDescription = stringResource(Res.string.action_close),
                tint = Color(CLOSE_ICON),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun CardAction.icon(): ImageVector =
    when (this) {
        CardAction.Expand -> TLifeFilledIcons.Expand
        CardAction.Info -> TLifeFilledIcons.Policy
        CardAction.Claim -> TLifeFilledIcons.Claim
        CardAction.ChangeInfo -> TLifeFilledIcons.Edit
        CardAction.Pay -> TLifeFilledIcons.Pay
        CardAction.History -> TLifeFilledIcons.History
    }

private fun CardAction.label() =
    when (this) {
        CardAction.Expand -> Res.string.card_menu_expand
        CardAction.Info -> Res.string.card_menu_info
        CardAction.Claim -> Res.string.card_menu_claim
        CardAction.ChangeInfo -> Res.string.card_menu_change
        CardAction.Pay -> Res.string.card_menu_pay
        CardAction.History -> Res.string.card_menu_history
    }

private const val MENU_COLUMNS = 3
private const val ACTION_ICON = 44
private const val ROTATE_DEGREES = 90f
private const val LANDSCAPE_BACKDROP = 0xFF111111
private const val CLOSE_ICON = 0xFF1E1E1E
private val LANDSCAPE_MARGIN = 24.dp
private val LANDSCAPE_MAX_THICKNESS = 330.dp
private val CARD_SKELETON_HEIGHT = 220.dp

@Preview
@Composable
private fun PolicyCardPreview() {
    TLifeTheme {
        PolicyCardScreen(
            state =
                PolicyCardStore.State(
                    isLoading = false,
                    card =
                        PolicyCardUi(
                            "P1",
                            "ประกันรายเดี่ยว (OL)",
                            "ทีไลฟ์ สะสมทรัพย์ 20/10",
                            "5100012345",
                            null,
                            "นายสมชาย ใจดี",
                            null,
                            listOf("Life", "อุบัติเหตุ"),
                            "1,000,000",
                            null,
                            "15/12/2565 – 15/12/2585",
                            true,
                        ),
                    actions = CardAction.entries,
                ),
            onIntent = {},
            onBack = {},
        )
    }
}
