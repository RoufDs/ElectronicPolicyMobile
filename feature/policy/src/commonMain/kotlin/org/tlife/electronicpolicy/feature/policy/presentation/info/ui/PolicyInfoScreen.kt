@file:Suppress("TooManyFunctions") // one small composable per tab

package org.tlife.electronicpolicy.feature.policy.presentation.info.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.Alert
import org.tlife.electronicpolicy.core.designsystem.component.AlertKind
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.KeyValueRow
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PillTone
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.ScreenMessage
import org.tlife.electronicpolicy.core.designsystem.component.Skeleton
import org.tlife.electronicpolicy.core.designsystem.component.StatusPill
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeFilledIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.action_close
import org.tlife.electronicpolicy.core.resources.action_retry
import org.tlife.electronicpolicy.core.resources.amount_baht
import org.tlife.electronicpolicy.core.resources.card_status_active
import org.tlife.electronicpolicy.core.resources.card_status_ended
import org.tlife.electronicpolicy.core.resources.download_file_note
import org.tlife.electronicpolicy.core.resources.download_password_note
import org.tlife.electronicpolicy.core.resources.download_save
import org.tlife.electronicpolicy.core.resources.download_title_certificate
import org.tlife.electronicpolicy.core.resources.download_title_policy
import org.tlife.electronicpolicy.core.resources.error_reference
import org.tlife.electronicpolicy.core.resources.info_as_of
import org.tlife.electronicpolicy.core.resources.info_beneficiary_relation
import org.tlife.electronicpolicy.core.resources.info_download_certificate
import org.tlife.electronicpolicy.core.resources.info_download_policy
import org.tlife.electronicpolicy.core.resources.info_empty
import org.tlife.electronicpolicy.core.resources.info_family_member
import org.tlife.electronicpolicy.core.resources.info_family_title
import org.tlife.electronicpolicy.core.resources.info_field_agent
import org.tlife.electronicpolicy.core.resources.info_field_broker
import org.tlife.electronicpolicy.core.resources.info_field_certificate_no
import org.tlife.electronicpolicy.core.resources.info_field_end
import org.tlife.electronicpolicy.core.resources.info_field_holder
import org.tlife.electronicpolicy.core.resources.info_field_insured_name
import org.tlife.electronicpolicy.core.resources.info_field_pay_term
import org.tlife.electronicpolicy.core.resources.info_field_payer
import org.tlife.electronicpolicy.core.resources.info_field_plan
import org.tlife.electronicpolicy.core.resources.info_field_policy_no
import org.tlife.electronicpolicy.core.resources.info_field_start
import org.tlife.electronicpolicy.core.resources.info_field_status
import org.tlife.electronicpolicy.core.resources.info_field_sum_assured
import org.tlife.electronicpolicy.core.resources.info_field_tax
import org.tlife.electronicpolicy.core.resources.info_field_term
import org.tlife.electronicpolicy.core.resources.info_group_notice
import org.tlife.electronicpolicy.core.resources.info_heading_beneficiary
import org.tlife.electronicpolicy.core.resources.info_heading_coverage
import org.tlife.electronicpolicy.core.resources.info_heading_insured
import org.tlife.electronicpolicy.core.resources.info_heading_payment
import org.tlife.electronicpolicy.core.resources.info_heading_policy
import org.tlife.electronicpolicy.core.resources.info_payment_channel
import org.tlife.electronicpolicy.core.resources.info_payment_mode
import org.tlife.electronicpolicy.core.resources.info_payment_next_due
import org.tlife.electronicpolicy.core.resources.info_payment_total
import org.tlife.electronicpolicy.core.resources.info_rider_end
import org.tlife.electronicpolicy.core.resources.info_rider_premium
import org.tlife.electronicpolicy.core.resources.info_rider_sum
import org.tlife.electronicpolicy.core.resources.info_tab_beneficiary
import org.tlife.electronicpolicy.core.resources.info_tab_coverage
import org.tlife.electronicpolicy.core.resources.info_tab_insured
import org.tlife.electronicpolicy.core.resources.info_tab_payment
import org.tlife.electronicpolicy.core.resources.info_tab_policy
import org.tlife.electronicpolicy.core.resources.info_title
import org.tlife.electronicpolicy.core.resources.state_loading
import org.tlife.electronicpolicy.feature.policy.presentation.info.BeneficiaryUi
import org.tlife.electronicpolicy.feature.policy.presentation.info.DownloadState
import org.tlife.electronicpolicy.feature.policy.presentation.info.GeneralUi
import org.tlife.electronicpolicy.feature.policy.presentation.info.InfoTab
import org.tlife.electronicpolicy.feature.policy.presentation.info.InsuredUi
import org.tlife.electronicpolicy.feature.policy.presentation.info.PaymentUi
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoComponent
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoStore
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoUi
import org.tlife.electronicpolicy.feature.policy.presentation.info.RiderUi

@Composable
fun PolicyInfoContent(component: PolicyInfoComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    PolicyInfoScreen(state = state, onIntent = component::onIntent, onBack = component::onBack, modifier = modifier)
}

@Composable
internal fun PolicyInfoScreen(
    state: PolicyInfoStore.State,
    onIntent: (PolicyInfoStore.Intent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
        TLifeTopBar(title = stringResource(Res.string.info_title), onBack = onBack)
        val info = state.info
        val error = state.error
        when {
            info != null -> {
                InfoBody(state, info, onIntent)
            }

            error != null -> {
                ScreenMessage(
                    message = stringResource(error.message),
                    reference = error.reference,
                    actionLabel = if (error.retryable) stringResource(Res.string.action_retry) else null,
                    onAction = { onIntent(PolicyInfoStore.Intent.Retry) },
                )
            }

            else -> {
                Column(Modifier.padding(TLifeSpacing.lg), verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md)) {
                    Skeleton(Modifier.fillMaxWidth().height(72.dp))
                    Skeleton(Modifier.fillMaxWidth().height(280.dp))
                }
            }
        }
    }
    DownloadDialog(state, onIntent)
}

@Composable
private fun InfoBody(state: PolicyInfoStore.State, info: PolicyInfoUi, onIntent: (PolicyInfoStore.Intent) -> Unit) {
    val colors = TLifeTheme.colors
    val tab = state.currentTab ?: InfoTab.Policy
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(TLifeSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
    ) {
        InfoTabs(
            info.tabs,
            selected = tab,
            onSelect = { onIntent(PolicyInfoStore.Intent.SelectTab(info.tabs.indexOf(it))) },
        )
        Text(
            text = stringResource(tab.heading()),
            style = TLifeTheme.typography.title,
            color = colors.text,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        if (info.isGroup && tab != InfoTab.Policy) {
            Alert(text = stringResource(Res.string.info_group_notice, info.certificate.orEmpty()))
        }
        when (tab) {
            InfoTab.Policy -> PolicyTab(info.general, info.isGroup)
            InfoTab.Insured -> InsuredTab(info.insured)
            InfoTab.Beneficiary -> BeneficiaryTab(info.beneficiaries)
            InfoTab.Coverage -> CoverageTab(info.riders)
            InfoTab.Payment -> info.payment?.let { PaymentTab(it) }
        }
        OutlinedPillButton(
            text =
                stringResource(
                    if (info.isGroup) Res.string.info_download_certificate else Res.string.info_download_policy,
                ),
            onClick = { onIntent(PolicyInfoStore.Intent.Download) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(Res.string.info_as_of, info.asOf),
            style = TLifeTheme.typography.caption,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** V6 `.ptabs`: equal-width icon tabs; the selected one is filled with the orange gradient. */
@Composable
private fun InfoTabs(tabs: List<InfoTab>, selected: InfoTab, onSelect: (InfoTab) -> Unit) {
    val colors = TLifeTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(TLifeTheme.shapes.policyCard)
                .background(colors.surface)
                .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { tab ->
            val on = tab == selected
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(TLifeTheme.shapes.input)
                        .background(
                            if (on) {
                                Brush.verticalGradient(
                                    listOf(colors.heroStart, colors.heroMid, colors.heroEnd),
                                )
                            } else {
                                Brush.verticalGradient(listOf(colors.surface, colors.surface))
                            },
                        ).semantics { this.selected = on }
                        .clickable(role = Role.Tab, onClick = { onSelect(tab) })
                        .heightIn(min = TLifeSpacing.touchTarget)
                        .padding(horizontal = 2.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(
                                34.dp,
                            ).clip(CircleShape)
                            .background(if (on) colors.onHero.copy(alpha = 0.22f) else colors.soft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon(),
                        contentDescription = null,
                        tint = if (on) colors.onHero else colors.brandText,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = stringResource(tab.label()),
                    style = TLifeTheme.typography.caption,
                    color = if (on) colors.onHero else colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PolicyTab(general: GeneralUi, isGroup: Boolean) {
    TLifeCard {
        KeyValueRow(stringResource(Res.string.info_field_policy_no), general.number)
        general.certificate?.let { KeyValueRow(stringResource(Res.string.info_field_certificate_no), it) }
        KeyValueRow(stringResource(Res.string.info_field_plan), general.plan)
        KeyValueRow(stringResource(Res.string.info_field_start), general.start)
        KeyValueRow(stringResource(Res.string.info_field_end), general.end)
        KeyValueRow(stringResource(Res.string.info_field_term), general.term)
        KeyValueRow(stringResource(Res.string.info_field_pay_term), general.payTerm)
        KeyValueRow(
            stringResource(Res.string.info_field_sum_assured),
            stringResource(Res.string.amount_baht, general.sumAssured),
        )
        val status =
            stringResource(if (general.inForce) Res.string.card_status_active else Res.string.card_status_ended)
        KeyValueRow(stringResource(Res.string.info_field_status), status) {
            StatusPill(status, if (general.inForce) PillTone.Brand else PillTone.Neutral)
        }
        KeyValueRow(
            stringResource(if (isGroup) Res.string.info_field_broker else Res.string.info_field_agent),
            general.agentName,
        )
        KeyValueRow(stringResource(Res.string.info_field_tax), general.taxRight)
    }
}

@Composable
private fun InsuredTab(insured: InsuredUi) {
    TLifeCard {
        KeyValueRow(stringResource(Res.string.info_field_insured_name), insured.name)
        insured.holder?.let { KeyValueRow(stringResource(Res.string.info_field_holder), it) }
        if (insured.showPayer) KeyValueRow(stringResource(Res.string.info_field_payer), insured.payer ?: "-")
        if (insured.family.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.info_family_title),
                style = TLifeTheme.typography.titleSmall,
                color = TLifeTheme.colors.text,
                modifier = Modifier.padding(top = 12.dp),
            )
            insured.family.forEach { KeyValueRow(stringResource(Res.string.info_family_member), it) }
        }
    }
}

@Composable
private fun BeneficiaryTab(items: List<BeneficiaryUi>) {
    if (items.isEmpty()) {
        EmptyCard()
        return
    }
    items.forEach { item ->
        TLifeCard(background = TLifeTheme.colors.soft) {
            Text(item.name, style = TLifeTheme.typography.titleSmall, color = TLifeTheme.colors.text)
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.info_beneficiary_relation, item.relation),
                    style = TLifeTheme.typography.label,
                    color = TLifeTheme.colors.textSecondary,
                )
                StatusPill(item.share, PillTone.Brand)
            }
        }
    }
}

@Composable
private fun CoverageTab(riders: List<RiderUi>) {
    if (riders.isEmpty()) {
        EmptyCard()
        return
    }
    riders.forEach { rider ->
        TLifeCard(background = TLifeTheme.colors.soft) {
            Text(rider.name, style = TLifeTheme.typography.titleSmall, color = TLifeTheme.colors.text)
            KeyValueRow(
                stringResource(Res.string.info_rider_sum),
                stringResource(Res.string.amount_baht, rider.sumAssured),
            )
            rider.premium?.let { premium ->
                KeyValueRow(
                    stringResource(Res.string.info_rider_premium),
                    if (premium == "-") premium else stringResource(Res.string.amount_baht, premium),
                )
            }
            KeyValueRow(stringResource(Res.string.info_rider_end), rider.end)
        }
    }
}

@Composable
private fun PaymentTab(payment: PaymentUi) {
    TLifeCard {
        KeyValueRow(
            stringResource(Res.string.info_payment_total),
            stringResource(Res.string.amount_baht, payment.totalPremium),
        )
        KeyValueRow(stringResource(Res.string.info_payment_mode), payment.mode)
        KeyValueRow(stringResource(Res.string.info_payment_channel), payment.channel)
        KeyValueRow(stringResource(Res.string.info_payment_next_due), payment.nextDue)
    }
}

@Composable
private fun EmptyCard() {
    TLifeCard {
        Text(
            text = stringResource(Res.string.info_empty),
            style = TLifeTheme.typography.body,
            color = TLifeTheme.colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = TLifeSpacing.lg),
        )
    }
}

@Composable
private fun DownloadDialog(state: PolicyInfoStore.State, onIntent: (PolicyInfoStore.Intent) -> Unit) {
    val download = state.download
    if (download == DownloadState.Hidden) return
    val isGroup = state.info?.isGroup == true
    val dismiss = { onIntent(PolicyInfoStore.Intent.DismissDownload) }
    CenterModal(onDismiss = if (download == DownloadState.Preparing) null else dismiss) {
        when (download) {
            DownloadState.Hidden -> {
                // Nothing to draw: the early return above already handles it.
            }

            DownloadState.Preparing -> {
                ModalTitle(stringResource(Res.string.state_loading))
                Skeleton(Modifier.fillMaxWidth().height(64.dp))
            }

            is DownloadState.Ready -> {
                ModalTitle(
                    stringResource(
                        if (isGroup) Res.string.download_title_certificate else Res.string.download_title_policy,
                    ),
                )
                TLifeCard(background = TLifeTheme.colors.soft) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            TLifeFilledIcons.Document,
                            null,
                            tint = TLifeTheme.colors.brandText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(download.fileName, style = TLifeTheme.typography.body, color = TLifeTheme.colors.text)
                    }
                    Text(
                        stringResource(Res.string.download_file_note),
                        style = TLifeTheme.typography.caption,
                        color = TLifeTheme.colors.textMuted,
                    )
                }
                Alert(
                    text = stringResource(Res.string.download_password_note, download.passwordExample),
                    kind = AlertKind.Warning,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                PrimaryButton(text = stringResource(Res.string.download_save), onClick = {
                    onIntent(PolicyInfoStore.Intent.SaveFile)
                }, modifier = Modifier.fillMaxWidth())
                TextActionButton(
                    text = stringResource(Res.string.action_close),
                    onClick = dismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            is DownloadState.Failed -> {
                ModalTitle(stringResource(download.error.message))
                download.error.reference?.let {
                    Text(
                        stringResource(Res.string.error_reference, it),
                        style = TLifeTheme.typography.caption,
                        color = TLifeTheme.colors.textMuted,
                    )
                }
                if (download.error.retryable) {
                    PrimaryButton(text = stringResource(Res.string.action_retry), onClick = {
                        onIntent(PolicyInfoStore.Intent.Download)
                    }, modifier = Modifier.fillMaxWidth())
                }
                TextActionButton(
                    text = stringResource(Res.string.action_cancel),
                    onClick = dismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun InfoTab.icon(): ImageVector =
    when (this) {
        InfoTab.Policy -> TLifeFilledIcons.Document
        InfoTab.Insured -> TLifeFilledIcons.User
        InfoTab.Beneficiary -> TLifeFilledIcons.People
        InfoTab.Coverage -> TLifeFilledIcons.Claim
        InfoTab.Payment -> TLifeFilledIcons.Pay
    }

private fun InfoTab.label(): StringResource =
    when (this) {
        InfoTab.Policy -> Res.string.info_tab_policy
        InfoTab.Insured -> Res.string.info_tab_insured
        InfoTab.Beneficiary -> Res.string.info_tab_beneficiary
        InfoTab.Coverage -> Res.string.info_tab_coverage
        InfoTab.Payment -> Res.string.info_tab_payment
    }

private fun InfoTab.heading(): StringResource =
    when (this) {
        InfoTab.Policy -> Res.string.info_heading_policy
        InfoTab.Insured -> Res.string.info_heading_insured
        InfoTab.Beneficiary -> Res.string.info_heading_beneficiary
        InfoTab.Coverage -> Res.string.info_heading_coverage
        InfoTab.Payment -> Res.string.info_heading_payment
    }

@Preview
@Composable
private fun PolicyInfoPreview() {
    TLifeTheme {
        PolicyInfoScreen(
            state =
                PolicyInfoStore.State(
                    isLoading = false,
                    info =
                        PolicyInfoUi(
                            isGroup = false,
                            certificate = null,
                            tabs = InfoTab.entries,
                            general =
                                GeneralUi(
                                    "5100012345",
                                    null,
                                    "ทีไลฟ์ สะสมทรัพย์ 20/10",
                                    "15/12/2565",
                                    "15/12/2585",
                                    "20 ปี",
                                    "10 ปี",
                                    "1,000,000",
                                    true,
                                    "นางสาวพรทิพย์ ใจงาม",
                                    "ใช้สิทธิ",
                                ),
                            insured = InsuredUi("นายสมชาย ใจดี", null, null, true, emptyList()),
                            beneficiaries = listOf(BeneficiaryUi("นางสมหญิง ใจดี", "คู่สมรส", "50%")),
                            riders = listOf(RiderUi("สัญญาหลัก", "1,000,000", "24,300.00", "15/12/2585")),
                            payment = PaymentUi("25,800.00", "รายปี", "Bill Payment", "15/12/2569"),
                            asOf = "14/12/2569",
                        ),
                ),
            onIntent = {},
            onBack = {},
        )
    }
}
