package org.tlife.electronicpolicy.feature.consent.presentation.consent.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.CheckboxRow
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.FullScreenLoading
import org.tlife.electronicpolicy.core.designsystem.component.PillTabs
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.StepProgress
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.consent_accept_last
import org.tlife.electronicpolicy.core.resources.consent_accept_next
import org.tlife.electronicpolicy.core.resources.consent_counter
import org.tlife.electronicpolicy.core.resources.consent_read_to_end_hint
import org.tlife.electronicpolicy.core.resources.consent_tab_label
import org.tlife.electronicpolicy.core.resources.consent_title
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentDocumentUi
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentStore
import org.tlife.electronicpolicy.feature.consent.presentation.consent.toUi

private const val ONBOARDING_STEP = 1
private const val ONBOARDING_STEPS = 4

@Composable
fun ConsentContent(component: ConsentComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ConsentScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun ConsentScreen(
    state: ConsentStore.State,
    onIntent: (ConsentStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background),
    ) {
        TLifeTopBar(title = stringResource(Res.string.consent_title), onBack = onBack)
        val selected = state.selected
        val loadError = state.loadError
        when {
            state.isLoading -> {
                FullScreenLoading(Modifier.weight(1f))
            }

            loadError != null -> {
                ScreenMessage(
                    message = stringResource(loadError.message),
                    reference = loadError.reference,
                    actionLabel = stringResource(Res.string.action_retry),
                    onAction = { onIntent(ConsentStore.Intent.Retry) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Empty: nothing pending; the store is already moving on.
            selected == null -> {
                FullScreenLoading(Modifier.weight(1f))
            }

            else -> {
                ConsentBody(state = state, selected = selected, onIntent = onIntent, modifier = Modifier.weight(1f))
                BottomActionBar {
                    val acceptLabel =
                        if (state.isLastPending) Res.string.consent_accept_last else Res.string.consent_accept_next
                    PrimaryButton(
                        text = stringResource(acceptLabel),
                        onClick = { onIntent(ConsentStore.Intent.Accept) },
                        enabled = state.canAccept,
                        loading = state.isAccepting,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsentBody(
    state: ConsentStore.State,
    selected: ConsentDocumentUi,
    onIntent: (ConsentStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        StepProgress(current = ONBOARDING_STEP, total = ONBOARDING_STEPS)
        Text(
            text = stringResource(Res.string.consent_counter, state.selectedIndex + 1, state.documents.size),
            style = typography.label,
            color = colors.textSecondary,
        )
        val tabLabels =
            state.documents.mapIndexed { index, document ->
                stringResource(Res.string.consent_tab_label, index + 1, stringResource(document.shortName))
            }
        PillTabs(
            labels = tabLabels,
            selectedIndex = state.selectedIndex,
            onSelect = { onIntent(ConsentStore.Intent.SelectDocument(it)) },
        )
        key(selected.document.id) {
            DocumentCard(
                document = selected,
                onReadToEnd = { onIntent(ConsentStore.Intent.ScrolledToEnd(state.selectedIndex)) },
                modifier = Modifier.weight(1f),
            )
        }
        CheckboxRow(
            checked = selected.checked,
            onCheckedChange = { onIntent(ConsentStore.Intent.ToggleAccepted(it)) },
            text = stringResource(selected.checkboxLabel),
            enabled = state.canCheck,
        )
        if (!selected.readToEnd) {
            Text(
                text = stringResource(Res.string.consent_read_to_end_hint),
                style = typography.caption,
                color = colors.textSecondary,
            )
        }
        state.acceptError?.let { error ->
            ErrorPanel(
                message = stringResource(error.message),
                reference = error.reference,
                onRetry = { onIntent(ConsentStore.Intent.Accept) },
            )
        }
    }
}

@Composable
private fun DocumentCard(
    document: ConsentDocumentUi,
    onReadToEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val scrollState = rememberScrollState()
    if (!document.readToEnd) {
        LaunchedEffect(scrollState) {
            // Fires once the end is visible, including when the text fits without scrolling.
            snapshotFlow { scrollState.maxValue != Int.MAX_VALUE && !scrollState.canScrollForward }.first { it }
            onReadToEnd()
        }
    }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.surface, TLifeTheme.shapes.card)
                .border(1.dp, colors.line, TLifeTheme.shapes.card)
                .verticalScroll(scrollState)
                .padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
    ) {
        Text(
            text = stringResource(document.title),
            style = typography.titleSmall,
            color = colors.text,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = stringResource(document.meta), style = typography.caption, color = colors.textSecondary)
        Text(text = stringResource(document.body), style = typography.body, color = colors.text)
    }
}

@Preview
@Composable
private fun ConsentScreenPreview() {
    val documents =
        persistentListOf(
            toUi(ConsentDocument(ConsentDocumentId.AppUsage, "2")).copy(readToEnd = true, checked = true),
            toUi(ConsentDocument(ConsentDocumentId.Claim, "1")),
        )
    TLifeTheme {
        ConsentScreen(
            state = ConsentStore.State(documents = documents, isLoading = false),
            onIntent = {},
            onBack = {},
        )
    }
}
