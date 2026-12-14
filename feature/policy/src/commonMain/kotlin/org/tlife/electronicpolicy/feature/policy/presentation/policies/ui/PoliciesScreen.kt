package org.tlife.electronicpolicy.feature.policy.presentation.policies.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.policies_as_of
import org.tlife.electronicpolicy.core.resources.policies_cached_banner
import org.tlife.electronicpolicy.core.resources.policies_empty_body
import org.tlife.electronicpolicy.core.resources.policies_empty_title
import org.tlife.electronicpolicy.core.resources.service_my_policies
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyCardUi
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesComponent
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesStore
import org.tlife.electronicpolicy.feature.policy.presentation.ui.PolicyCardView

/** Room under the list so the floating tab bar never covers the last row. */
private val TAB_BAR_CLEARANCE = 120.dp

@Composable
fun PoliciesContent(component: PoliciesComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    PoliciesScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PoliciesScreen(
    state: PoliciesStore.State,
    onIntent: (PoliciesStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.service_my_policies), onBack = null)
        val error = state.error
        when {
            state.showSkeleton -> {
                Column(Modifier.padding(TLifeSpacing.lg), verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md)) {
                    repeat(
                        SKELETON_CARDS,
                    ) { Skeleton(Modifier.fillMaxWidth().height(196.dp), TLifeTheme.shapes.policyCard) }
                }
            }

            state.isEmpty -> {
                ScreenMessage(
                    message =
                        stringResource(Res.string.policies_empty_title) + "\n" +
                            stringResource(Res.string.policies_empty_body),
                )
            }

            error != null && state.items.isEmpty() -> {
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(PoliciesStore.Intent.Refresh) },
                )
            }

            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isLoading && state.items.isNotEmpty(),
                    onRefresh = { onIntent(PoliciesStore.Intent.Refresh) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        contentPadding =
                            PaddingValues(
                                TLifeSpacing.lg,
                                TLifeSpacing.lg,
                                TLifeSpacing.lg,
                                TAB_BAR_CLEARANCE,
                            ),
                        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (state.showingSavedCopy && error != null) {
                            item(key = "saved-copy") {
                                Alert(
                                    text = stringResource(Res.string.policies_cached_banner, state.asOf.orEmpty()),
                                    kind = AlertKind.Warning,
                                )
                            }
                        }
                        state.asOf?.let { asOf ->
                            item(key = "as-of") {
                                Text(
                                    text = stringResource(Res.string.policies_as_of, asOf),
                                    style = TLifeTheme.typography.label,
                                    color = TLifeTheme.colors.textMuted,
                                )
                            }
                        }
                        items(state.items, key = { it.id }) { card ->
                            PolicyCardView(card = card, onClick = { onIntent(PoliciesStore.Intent.Open(card.id)) })
                        }
                    }
                }
            }
        }
    }
}

private const val SKELETON_CARDS = 3

@Preview
@Composable
private fun PoliciesPreview() {
    TLifeTheme {
        PoliciesScreen(
            state =
                PoliciesStore.State(
                    isLoading = false,
                    asOf = "14/12/2569",
                    items =
                        listOf(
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
                            PolicyCardUi(
                                "P5",
                                "ประกันรายเดี่ยว (OL)",
                                "ทีไลฟ์ คุ้มครองชีวิต 10",
                                "5100004321",
                                null,
                                "นายสมชาย ใจดี",
                                null,
                                listOf("Life"),
                                "500,000",
                                null,
                                "01/05/2557 – 01/05/2567",
                                false,
                            ),
                        ),
                ),
            onIntent = {},
        )
    }
}
