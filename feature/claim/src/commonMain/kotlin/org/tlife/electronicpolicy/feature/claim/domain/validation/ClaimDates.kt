package org.tlife.electronicpolicy.feature.claim.domain.validation

import org.tlife.electronicpolicy.core.common.format.isoToEpochDay

/** Days in hospital: discharge minus admit, at least 1. Null if a date is missing, invalid or reversed. */
internal fun stayDays(admit: String, discharge: String): Int? {
    val from = isoToEpochDay(admit) ?: return null
    val to = isoToEpochDay(discharge) ?: return null
    if (to < from) return null
    return (to - from).toInt().coerceAtLeast(1)
}
