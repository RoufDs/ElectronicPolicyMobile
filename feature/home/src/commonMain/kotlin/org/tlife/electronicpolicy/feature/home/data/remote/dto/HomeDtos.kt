package org.tlife.electronicpolicy.feature.home.data.remote.dto

import kotlinx.serialization.Serializable

/** Proposed shape, pending API Core: one aggregate call for the Home page. */
@Serializable
internal data class HomeSummaryDto(
    val firstName: String = "",
    val lastName: String = "",
    val policyCount: Int = 0,
    val activeCount: Int = 0,
    val nextDue: DueDto? = null,
    val todos: List<TodoDto> = emptyList(),
)

@Serializable
internal data class DueDto(val dueDate: String = "", val amount: Double = 0.0, val policyNumber: String = "")

/** [type] is DUE_PREMIUM or CLAIM_DOCS; unknown types are skipped so a newer backend cannot break Home. */
@Serializable
internal data class TodoDto(
    val type: String = "",
    val dueDate: String = "",
    val amount: Double = 0.0,
    val policyNumber: String = "",
    val claimNo: String = "",
)

@Serializable
internal data class PromoListDto(val items: List<PromoDto> = emptyList())

@Serializable
internal data class PromoDto(val id: String = "", val text: String = "", val tag: String = "")

/** Proposed shape, pending API Core: entry counts of the three histories. */
@Serializable
internal data class HistoryCountsDto(val claims: Int = 0, val changes: Int = 0, val payments: Int = 0)
