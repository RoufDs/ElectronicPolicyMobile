package org.tlife.electronicpolicy.feature.claim.presentation.common

import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimReceipt

private const val KB = 1024L
private const val MB = KB * KB
private const val TENTH = 10
private const val ACCOUNT_VISIBLE_TAIL = 4

/** `850 KB`, `1.4 MB`: file sizes are shown the same in every language. */
internal fun formatFileSize(bytes: Long): String =
    when {
        bytes >= MB -> "${bytes * TENTH / MB / TENTH}.${bytes * TENTH / MB % TENTH} MB"
        else -> "${(bytes + KB - 1) / KB} KB"
    }

/** `1234567890` -> `xxxxxx7890`: only the last four digits are ever shown. */
internal fun maskAccountNumber(account: String): String {
    val digits = account.filter(Char::isDigit)
    if (digits.length <= ACCOUNT_VISIBLE_TAIL) return "x".repeat(digits.length)
    return "x".repeat(digits.length - ACCOUNT_VISIBLE_TAIL) + digits.takeLast(ACCOUNT_VISIBLE_TAIL)
}

/**
 * The receipt of the claim just sent, handed from the wizard to the "success" screen (the screen's route only carries
 * the claim number). Kept in memory only.
 */
internal class ClaimReceiptHolder {
    private var last: ClaimReceipt? = null

    fun put(receipt: ClaimReceipt) {
        last = receipt
    }

    fun get(claimNo: String): ClaimReceipt? = last?.takeIf { it.no == claimNo }
}
