package org.tlife.electronicpolicy.feature.consent.presentation.consent.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import org.tlife.electronicpolicy.core.resources.consent_marketing
import org.tlife.electronicpolicy.core.resources.consent_marketing_optional
import org.tlife.electronicpolicy.core.resources.consent_read_done
import org.tlife.electronicpolicy.core.resources.consent_read_to_end_hint
import org.tlife.electronicpolicy.core.resources.consent_tab_label
import org.tlife.electronicpolicy.core.resources.consent_title
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentBlock
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentBlockKind
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentDocumentUi
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentStore
import org.tlife.electronicpolicy.feature.consent.presentation.consent.toUi

private const val ONBOARDING_STEP = 1
private const val ONBOARDING_STEPS = 4
private const val DOCUMENT_HEIGHT = 300
private val BOX_SHAPE = RoundedCornerShape(12.dp)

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
                .verticalScroll(rememberScrollState())
                .padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        StepProgress(current = ONBOARDING_STEP, total = ONBOARDING_STEPS)
        if (state.documents.size > 1) DocumentPicker(state = state, onIntent = onIntent)
        key(selected.document.id) {
            DocumentCard(
                document = selected,
                onReadToEnd = { onIntent(ConsentStore.Intent.ScrolledToEnd(state.selectedIndex)) },
            )
        }
        Text(
            text =
                stringResource(
                    if (selected.readToEnd) Res.string.consent_read_done else Res.string.consent_read_to_end_hint,
                ),
            style = typography.caption,
            color = colors.textMuted,
        )
        CheckboxRow(
            checked = selected.checked,
            onCheckedChange = { onIntent(ConsentStore.Intent.ToggleAccepted(it)) },
            text = "",
            annotated = acceptLabel(selected),
            enabled = state.canCheck,
        )
        if (state.isLastPending) {
            CheckboxRow(
                checked = state.marketingOptIn,
                onCheckedChange = { onIntent(ConsentStore.Intent.ToggleMarketing(it)) },
                text = stringResource(Res.string.consent_marketing),
                note = stringResource(Res.string.consent_marketing_optional),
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
private fun DocumentPicker(state: ConsentStore.State, onIntent: (ConsentStore.Intent) -> Unit) {
    Text(
        text = stringResource(Res.string.consent_counter, state.selectedIndex + 1, state.documents.size),
        style = TLifeTheme.typography.label,
        color = TLifeTheme.colors.textSecondary,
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
}

/** The accept sentence, with the document names in bold. */
@Composable
private fun acceptLabel(document: ConsentDocumentUi): AnnotatedString {
    val parts = document.acceptLabel.map { it to stringResource(it.text) }
    return buildAnnotatedString {
        parts.forEach { (part, text) ->
            if (part.bold) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(text) } else append(text)
        }
    }
}

@Composable
internal fun BlockText(block: ConsentBlock) {
    val colors = TLifeTheme.colors
    val body = TLifeTheme.typography.body.copy(fontSize = 13.sp, lineHeight = 21.sp)
    val text = if (block.arg != null) stringResource(block.text, block.arg) else stringResource(block.text)
    when (block.kind) {
        ConsentBlockKind.Heading -> {
            Text(
                text = text,
                style = TLifeTheme.typography.titleSmall.copy(fontSize = 14.sp),
                color = colors.text,
                modifier = Modifier.padding(top = 6.dp).semantics { heading() },
            )
        }

        ConsentBlockKind.Paragraph -> {
            Text(text = text, style = body, color = colors.text)
        }

        ConsentBlockKind.Muted -> {
            Text(text = text, style = body, color = colors.textMuted)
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
                .height(DOCUMENT_HEIGHT.dp)
                .background(colors.surface, BOX_SHAPE)
                .border(1.5.dp, colors.boxLine, BOX_SHAPE)
                .verticalScroll(scrollState)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
    ) {
        document.blocks.forEach { block -> BlockText(block) }
    }
}

@Preview
@Composable
private fun ConsentScreenPreview() {
    val documents =
        persistentListOf(
            toUi(ConsentDocument(ConsentDocumentId.TermsAndPrivacy, "1.2")).copy(readToEnd = true, checked = true),
        )
    TLifeTheme {
        ConsentScreen(
            state = ConsentStore.State(documents = documents, isLoading = false),
            onIntent = {},
            onBack = {},
        )
    }
}
