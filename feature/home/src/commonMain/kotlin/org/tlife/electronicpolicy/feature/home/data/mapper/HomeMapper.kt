package org.tlife.electronicpolicy.feature.home.data.mapper

import org.tlife.electronicpolicy.feature.home.data.remote.dto.DueDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.HomeSummaryDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.PromoDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.TodoDto
import org.tlife.electronicpolicy.feature.home.domain.model.DueBill
import org.tlife.electronicpolicy.feature.home.domain.model.HomeSummary
import org.tlife.electronicpolicy.feature.home.domain.model.PromoContent
import org.tlife.electronicpolicy.feature.home.domain.model.PromoTag
import org.tlife.electronicpolicy.feature.home.domain.model.Todo

internal fun HomeSummaryDto.toDomain() =
    HomeSummary(
        firstName = firstName,
        lastName = lastName,
        policyCount = policyCount,
        activeCount = activeCount,
        nextDue = nextDue?.toDomain(),
        todos = todos.mapNotNull { it.toDomain() },
    )

private fun DueDto.toDomain() = DueBill(dueDate = dueDate, amount = amount, policyNumber = policyNumber)

private fun TodoDto.toDomain(): Todo? =
    when (type.uppercase()) {
        "DUE_PREMIUM" -> Todo.DuePremium(DueBill(dueDate, amount, policyNumber))
        "CLAIM_DOCS" -> Todo.ClaimDocuments(claimNo)
        else -> null
    }

internal fun PromoDto.toDomain() =
    PromoContent(
        id = id,
        text = text,
        tag =
            when (tag.uppercase()) {
                "HEALTH" -> PromoTag.Health
                "TAX" -> PromoTag.Tax
                else -> PromoTag.New
            },
    )
