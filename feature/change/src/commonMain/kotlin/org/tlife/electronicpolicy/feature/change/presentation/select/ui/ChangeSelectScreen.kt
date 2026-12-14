package org.tlife.electronicpolicy.feature.change.presentation.select.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.ErrorPanel
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.OptionDialog
import org.tlife.electronicpolicy.core.designsystem.component.SectionTitle
import org.tlife.electronicpolicy.core.designsystem.component.SelectField
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.change_pick_option
import org.tlife.electronicpolicy.core.resources.change_policy_all_option
import org.tlife.electronicpolicy.core.resources.change_policy_label
import org.tlife.electronicpolicy.core.resources.change_row_address
import org.tlife.electronicpolicy.core.resources.change_row_address_sub
import org.tlife.electronicpolicy.core.resources.change_row_consent
import org.tlife.electronicpolicy.core.resources.change_row_consent_sub
import org.tlife.electronicpolicy.core.resources.change_row_email
import org.tlife.electronicpolicy.core.resources.change_row_email_sub
import org.tlife.electronicpolicy.core.resources.change_row_mobile
import org.tlife.electronicpolicy.core.resources.change_row_mobile_sub
import org.tlife.electronicpolicy.core.resources.change_row_name
import org.tlife.electronicpolicy.core.resources.change_row_name_sub
import org.tlife.electronicpolicy.core.resources.change_row_refund
import org.tlife.electronicpolicy.core.resources.change_row_refund_sub
import org.tlife.electronicpolicy.core.resources.change_select_footnote
import org.tlife.electronicpolicy.core.resources.change_select_items
import org.tlife.electronicpolicy.core.resources.change_title
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectComponent
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectStore
import org.tlife.electronicpolicy.feature.change.presentation.select.PolicyOptionUi

@Composable
fun ChangeSelectContent(component: ChangeSelectComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ChangeSelectScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun ChangeSelectScreen(
    state: ChangeSelectStore.State,
    onIntent: (ChangeSelectStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.change_title), onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        ) {
            when {
                state.isLoading -> {
                    Skeleton(Modifier.fillMaxWidth().height(76.dp))
                    repeat(ROW_COUNT) { Skeleton(Modifier.fillMaxWidth().height(64.dp)) }
                }

                state.error != null -> {
                    val error = state.error
                    ErrorPanel(
                        message = stringResource(error.message),
                        reference = error.reference,
                        onRetry = if (error.retryable) ({ onIntent(ChangeSelectStore.Intent.Refresh) }) else null,
                    )
                }

                else -> {
                    PolicyPicker(state, onSelect = { onIntent(ChangeSelectStore.Intent.SelectPolicy(it)) })
                    SectionTitle(stringResource(Res.string.change_select_items))
                    ROWS.forEach { row ->
                        ItemRow(row, onClick = { onIntent(ChangeSelectStore.Intent.OpenItem(row.item)) })
                    }
                    Alert(text = stringResource(Res.string.change_select_footnote), kind = AlertKind.Info)
                }
            }
        }
    }
}

@Composable
private fun PolicyPicker(state: ChangeSelectStore.State, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val allText = stringResource(Res.string.change_policy_all_option)
    val texts = state.options.map { it.text(allText) }
    SelectField(
        label = stringResource(Res.string.change_policy_label),
        value = state.selected?.text(allText).orEmpty(),
        placeholder = stringResource(Res.string.change_pick_option),
        onClick = { open = true },
    )
    if (open) {
        OptionDialog(
            title = stringResource(Res.string.change_policy_label),
            options = texts,
            selected = state.selected?.text(allText),
            onSelect = {
                open = false
                onSelect(texts.indexOf(it))
            },
            onDismiss = { open = false },
        )
    }
}

private fun PolicyOptionUi.text(allText: String): String = label ?: allText

private data class ItemRowSpec(
    val item: ChangeItem,
    val icon: ImageVector,
    val title: StringResource,
    val subtitle: StringResource,
)

private const val ROW_COUNT = 6

private val ROWS =
    listOf(
        ItemRowSpec(ChangeItem.Name, TLifeFilledIcons.User, Res.string.change_row_name, Res.string.change_row_name_sub),
        ItemRowSpec(
            ChangeItem.AddressRegistered,
            TLifeFilledIcons.Home,
            Res.string.change_row_address,
            Res.string.change_row_address_sub,
        ),
        ItemRowSpec(
            ChangeItem.Mobile,
            TLifeFilledIcons.Phone,
            Res.string.change_row_mobile,
            Res.string.change_row_mobile_sub,
        ),
        ItemRowSpec(
            ChangeItem.Email,
            TLifeFilledIcons.Edit,
            Res.string.change_row_email,
            Res.string.change_row_email_sub,
        ),
        ItemRowSpec(
            ChangeItem.RefundAccount,
            TLifeFilledIcons.Money,
            Res.string.change_row_refund,
            Res.string.change_row_refund_sub,
        ),
        ItemRowSpec(
            ChangeItem.Consent,
            TLifeFilledIcons.Certificate,
            Res.string.change_row_consent,
            Res.string.change_row_consent_sub,
        ),
    )

@Composable
private fun ItemRow(row: ItemRowSpec, onClick: () -> Unit) {
    val colors = TLifeTheme.colors
    TLifeCard(
        modifier =
            Modifier
                .clip(TLifeTheme.shapes.card)
                .heightIn(min = TLifeSpacing.touchTarget)
                .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon = row.icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(row.title), style = TLifeTheme.typography.titleSmall, color = colors.text)
                Text(
                    stringResource(row.subtitle),
                    style = TLifeTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
            Icon(
                TLifeFilledIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
