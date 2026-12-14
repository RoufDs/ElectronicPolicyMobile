package org.tlife.electronicpolicy.feature.home.domain.model

/** How many entries each transaction history holds (V6 33 shows them next to the three rows). */
internal data class HistoryCounts(val claims: Int, val changes: Int, val payments: Int)
