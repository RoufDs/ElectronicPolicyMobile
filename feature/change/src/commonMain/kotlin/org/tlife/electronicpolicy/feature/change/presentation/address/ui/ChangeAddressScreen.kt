package org.tlife.electronicpolicy.feature.change.presentation.address.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.ToastHost
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.change_action_submit
import org.tlife.electronicpolicy.core.resources.change_address_title
import org.tlife.electronicpolicy.core.resources.change_err_document
import org.tlife.electronicpolicy.core.resources.change_err_postal
import org.tlife.electronicpolicy.core.resources.change_err_required
import org.tlife.electronicpolicy.core.resources.change_policy_all
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressError
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressField
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressComponent
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressStore
import org.tlife.electronicpolicy.feature.change.presentation.common.PickSourceDialog

@Composable
fun ChangeAddressContent(component: ChangeAddressComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    ChangeAddressScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@Composable
internal fun ChangeAddressScreen(
    state: ChangeAddressStore.State,
    onIntent: (ChangeAddressStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(TLifeTheme.colors.background).imePadding()) {
            TLifeTopBar(
                title = stringResource(Res.string.change_address_title),
                onBack = { onIntent(ChangeAddressStore.Intent.Back) },
            )
            when (state.phase) {
                ChangeAddressStore.Phase.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(TLifeSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                    ) {
                        repeat(SKELETON_ROWS) { Skeleton(Modifier.fillMaxWidth().height(72.dp)) }
                    }
                }

                ChangeAddressStore.Phase.Failed -> {
                    val error = state.error
                    if (error != null) {
                        ScreenMessage(
                            message = stringResource(error.message),
                            reference = error.reference,
                            actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                            onAction = { onIntent(ChangeAddressStore.Intent.Retry) },
                        )
                    }
                }

                ChangeAddressStore.Phase.Ready -> {
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = TLifeSpacing.lg, vertical = TLifeSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                    ) {
                        Text(
                            text = state.policyLabel ?: stringResource(Res.string.change_policy_all),
                            style = TLifeTheme.typography.titleSmall,
                            color = TLifeTheme.colors.text,
                        )
                        AddressFormBody(state, onIntent, onPick = { picking = true })
                    }
                    BottomActionBar {
                        PrimaryButton(
                            text = stringResource(Res.string.change_action_submit),
                            onClick = { onIntent(ChangeAddressStore.Intent.Submit) },
                            loading = state.submitting,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        if (picking) {
            PickSourceDialog(
                onPick = { source: PickSource ->
                    picking = false
                    onIntent(ChangeAddressStore.Intent.Pick(source))
                },
                onDismiss = { picking = false },
            )
        }
        ToastHost(
            message = state.notice?.let { stringResource(it.message) },
            onDismiss = { onIntent(ChangeAddressStore.Intent.DismissNotice) },
        )
    }
}

private const val SKELETON_ROWS = 4

/** The text of a field's error, or null when the field is fine. */
@Composable
internal fun ChangeAddressStore.State.errorText(field: AddressField): String? =
    when (errors[field]) {
        null -> {
            null
        }

        AddressError.Required -> {
            stringResource(
                if (field ==
                    AddressField.Document
                ) {
                    Res.string.change_err_document
                } else {
                    Res.string.change_err_required
                },
            )
        }

        AddressError.PostalCode -> {
            stringResource(Res.string.change_err_postal)
        }
    }
