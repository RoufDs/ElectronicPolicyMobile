package org.tlife.electronicpolicy.feature.home.domain.model

/** A premium that is due. [dueDate] is ISO `yyyy-MM-dd`. */
internal data class DueBill(val dueDate: String, val amount: Double, val policyNumber: String)

/** Something the customer has to do, shown under "รายการที่ต้องดำเนินการ". */
internal sealed interface Todo {
    data class DuePremium(val bill: DueBill) : Todo

    /** The company asked for more documents on a claim. */
    data class ClaimDocuments(val claimNo: String) : Todo
}

internal data class HomeSummary(
    val firstName: String,
    val lastName: String,
    val policyCount: Int,
    val activeCount: Int,
    val nextDue: DueBill?,
    val todos: List<Todo>,
)

enum class PromoTag { Health, Tax, New }

internal data class PromoContent(val id: String, val text: String, val tag: PromoTag)
