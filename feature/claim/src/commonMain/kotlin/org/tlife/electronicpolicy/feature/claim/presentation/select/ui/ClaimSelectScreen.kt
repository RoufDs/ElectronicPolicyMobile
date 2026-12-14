package org.tlife.electronicpolicy.feature.claim.presentation.select.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.SectionTitle
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.claim_draft_banner
import org.tlife.electronicpolicy.core.resources.claim_draft_banner_hint
import org.tlife.electronicpolicy.core.resources.claim_select_empty
import org.tlife.electronicpolicy.core.resources.claim_select_how_1
import org.tlife.electronicpolicy.core.resources.claim_select_how_2
import org.tlife.electronicpolicy.core.resources.claim_select_how_3
import org.tlife.electronicpolicy.core.resources.claim_select_how_title
import org.tlife.electronicpolicy.core.resources.claim_select_policies
import org.tlife.electronicpolicy.core.resources.claim_title
import org.tlife.electronicpolicy.feature.claim.presentation.select.ClaimPolicyUi
import org.tlife.electronicpolicy.feature.claim.presentation.select.ClaimSelectComponent
import org.tlife.electronicpolicy.feature.claim.presentation.select.ClaimSelectStore

@Composable
fun ClaimSelectContent(component: ClaimSelectComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ClaimSelectScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun ClaimSelectScreen(
    state: ClaimSelectStore.State,
    onIntent: (ClaimSelectStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.claim_title), onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        ) {
            HowToCard()
            state.draftSavedText?.let { saved ->
                DraftBanner(saved = saved, onClick = { onIntent(ClaimSelectStore.Intent.ResumeDraft) })
            }
            SectionTitle(stringResource(Res.string.claim_select_policies))
            when {
                state.isLoading -> {
                    repeat(2) { Skeleton(Modifier.fillMaxWidth().height(76.dp)) }
                }

                state.error != null -> {
                    val error = state.error
                    ErrorPanel(
                        message = stringResource(error.message),
                        reference = error.reference,
                        onRetry = if (error.retryable) ({ onIntent(ClaimSelectStore.Intent.Refresh) }) else null,
                    )
                }

                state.isEmpty -> {
                    ScreenMessageInline(stringResource(Res.string.claim_select_empty))
                }

                else -> {
                    state.policies.forEach { policy ->
                        PolicyCard(policy = policy, onClick = { onIntent(ClaimSelectStore.Intent.Open(policy.id)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenMessageInline(text: String) {
    Alert(text = text, kind = AlertKind.Info)
}

@Composable
private fun HowToCard() {
    val colors = TLifeTheme.colors
    TLifeCard {
        Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
            Text(
                stringResource(Res.string.claim_select_how_title),
                style = TLifeTheme.typography.titleSmall,
                color = colors.text,
            )
            listOf(
                Res.string.claim_select_how_1,
                Res.string.claim_select_how_2,
                Res.string.claim_select_how_3,
            ).forEachIndexed { index, text ->
                Row(horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
                    Text("${index + 1}.", style = TLifeTheme.typography.body, color = colors.brandText)
                    Text(stringResource(text), style = TLifeTheme.typography.body, color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun DraftBanner(saved: String, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    val shape = TLifeTheme.shapes.card
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.peach, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(TLifeSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon = TLifeFilledIcons.Document)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.claim_draft_banner),
                style = TLifeTheme.typography.titleSmall,
                color = colors.brandText,
            )
            Text(
                stringResource(Res.string.claim_draft_banner_hint, saved),
                style = TLifeTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
        Icon(
            TLifeFilledIcons.ChevronDown,
            contentDescription = null,
            tint = colors.brandText,
            modifier = Modifier.padding(4.dp),
        )
    }
}

@Composable
private fun PolicyCard(policy: ClaimPolicyUi, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    TLifeCard(modifier = Modifier.clip(TLifeTheme.shapes.card).clickable(role = Role.Button, onClick = onClick)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon = TLifeFilledIcons.Claim)
            Column(modifier = Modifier.weight(1f)) {
                Text(policy.title, style = TLifeTheme.typography.titleSmall, color = colors.text)
                Text(policy.subtitle, style = TLifeTheme.typography.caption, color = colors.textSecondary)
            }
        }
    }
}
