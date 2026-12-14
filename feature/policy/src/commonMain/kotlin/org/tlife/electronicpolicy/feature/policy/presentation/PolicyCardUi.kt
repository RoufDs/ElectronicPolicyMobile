package org.tlife.electronicpolicy.feature.policy.presentation

import org.tlife.electronicpolicy.core.common.format.formatMoneyWhole
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.common.format.thailandIsoDate
import org.tlife.electronicpolicy.feature.policy.domain.model.Policy
import kotlin.time.Instant

/** A policy card ready to draw. Dates and money are already formatted (done in the Executor, not in a Composable). */
data class PolicyCardUi(
    val id: String,
    val typeName: String,
    val plan: String,
    val number: String,
    val certificate: String?,
    val insuredName: String,
    val holder: String?,
    val coverages: List<String>,
    val sumAssuredText: String,
    val medicalLimit: String?,
    val periodText: String,
    val inForce: Boolean,
)

internal fun Policy.toCardUi() =
    PolicyCardUi(
        id = id,
        typeName = typeName,
        plan = plan,
        number = number,
        certificate = certificate,
        insuredName = insuredName,
        holder = holder,
        coverages = coverages,
        sumAssuredText = formatMoneyWhole(sumAssured),
        // The medical limit is only shown for policies that have one (IPA, GL).
        medicalLimit = medicalLimit,
        periodText = "${formatThaiDate(startDate)} – ${formatThaiDate(endDate)}",
        inForce = isInForce,
    )

/** "ข้อมูล ณ วันที่ ..." from the moment the data was fetched. */
internal fun asOfText(fetchedAtMillis: Long): String =
    formatThaiDate(thailandIsoDate(Instant.fromEpochMilliseconds(fetchedAtMillis)))
