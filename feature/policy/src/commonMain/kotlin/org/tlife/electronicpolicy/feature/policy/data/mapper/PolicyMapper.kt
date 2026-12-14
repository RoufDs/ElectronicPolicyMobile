package org.tlife.electronicpolicy.feature.policy.data.mapper

import org.tlife.electronicpolicy.feature.policy.data.remote.dto.BeneficiaryDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PaymentDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDetailDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDocumentDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.RiderDto
import org.tlife.electronicpolicy.feature.policy.domain.model.Beneficiary
import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDetail
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyDocument
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyPayment
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyStatus
import org.tlife.electronicpolicy.feature.policy.domain.model.PolicyType
import org.tlife.electronicpolicy.feature.policy.domain.model.Rider

internal fun PolicyDto.toDomain(): Policy =
    Policy(
        id = id,
        type = type.toPolicyType(),
        typeName = typeName,
        plan = plan,
        number = number,
        certificate = certificate?.takeIf { it.isNotBlank() },
        insuredName = insuredName,
        holder = holder?.takeIf { it.isNotBlank() },
        coverages = coverages,
        sumAssured = sumAssured,
        medicalLimit = medicalLimit?.takeIf { it.isNotBlank() },
        startDate = startDate,
        endDate = endDate,
        status = status.toPolicyStatus(),
        billPayment = billPayment,
    )

internal fun PolicyDetailDto.toDomain(): PolicyDetail =
    PolicyDetail(
        policy = policy.toDomain(),
        term = term,
        payTerm = payTerm,
        taxRight = taxRight,
        agentName = agentName,
        payer = payer?.takeIf { it.isNotBlank() },
        family = family,
        beneficiaries = beneficiaries.map { it.toDomain() },
        riders = riders.map { it.toDomain() },
        payment = payment?.toDomain(),
    )

internal fun PolicyDocumentDto.toDomain() = PolicyDocument(fileName = fileName, passwordExample = passwordExample)

private fun BeneficiaryDto.toDomain() = Beneficiary(name = name, relation = relation, percent = percent)

private fun RiderDto.toDomain() = Rider(name = name, sumAssured = sumAssured, premium = premium, endDate = endDate)

private fun PaymentDto.toDomain() = PolicyPayment(premium = premium, mode = mode, channel = channel, nextDue = nextDue)

// An unknown type from a newer backend is treated as an individual policy: it still shows, with the basic menu.
internal fun String.toPolicyType(): PolicyType =
    PolicyType.entries.firstOrNull { it.name.equals(this, ignoreCase = true) } ?: PolicyType.OL

internal fun String.toPolicyStatus(): PolicyStatus =
    if (equals("IN_FORCE", ignoreCase = true)) PolicyStatus.InForce else PolicyStatus.Ended
