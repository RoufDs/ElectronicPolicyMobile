package org.tlife.electronicpolicy.feature.policy.presentation.info

import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatMoneyWhole
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDetail
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyType

internal fun PolicyDetail.toInfoUi(asOf: String): PolicyInfoUi {
    val type = policy.type
    val individual = type == PolicyType.OL || type == PolicyType.IPA
    val payment = payment?.takeIf { individual }
    return PolicyInfoUi(
        isGroup = type.isGroup,
        certificate = policy.certificate,
        tabs =
            buildList {
                addAll(listOf(InfoTab.Policy, InfoTab.Insured, InfoTab.Beneficiary, InfoTab.Coverage))
                if (payment != null) add(InfoTab.Payment)
            },
        general =
            GeneralUi(
                number = policy.number,
                certificate = policy.certificate,
                plan = policy.plan,
                start = formatThaiDate(policy.startDate),
                end = formatThaiDate(policy.endDate),
                term = term,
                payTerm = payTerm,
                sumAssured = formatMoneyWhole(policy.sumAssured),
                inForce = policy.isInForce,
                agentName = agentName,
                taxRight = taxRight,
            ),
        insured =
            InsuredUi(
                name = policy.insuredName,
                holder = policy.holder,
                payer = payer,
                showPayer = individual,
                family = family,
            ),
        beneficiaries = beneficiaries.map { BeneficiaryUi(it.name, it.relation, "${it.percent}%") },
        riders =
            riders.map { rider ->
                RiderUi(
                    name = rider.name,
                    sumAssured = formatMoneyWhole(rider.sumAssured),
                    // Group life does not show premiums; elsewhere a missing premium is shown as "-".
                    premium = if (type == PolicyType.GL) null else rider.premium?.let { formatMoney(it) } ?: "-",
                    end = formatThaiDate(rider.endDate),
                )
            },
        payment =
            payment?.let {
                PaymentUi(
                    totalPremium = formatMoney(it.premium),
                    mode = it.mode,
                    channel = it.channel,
                    nextDue = formatThaiDate(it.nextDue),
                )
            },
        asOf = asOf,
    )
}
