package org.tlife.electronicpolicy.core.common.mask

/** Masks personal data before it is logged or shown partially. */
object Masking {
    private const val VISIBLE_TAIL = 4
    private const val PHONE_LENGTH = 10
    private const val TOKEN_VISIBLE = 4
    private val digitRun = Regex("\\d{4,}")

    /** `1101700203450` -> `*********3450`. */
    fun citizenId(value: String): String {
        val digits = value.filter(Char::isDigit)
        if (digits.length <= VISIBLE_TAIL) return "*".repeat(digits.length)
        return "*".repeat(digits.length - VISIBLE_TAIL) + digits.takeLast(VISIBLE_TAIL)
    }

    /** `0891235678` -> `08x-xxx-5678` (the format shown on the OTP screen). */
    fun phone(value: String): String {
        val digits = value.filter(Char::isDigit)
        if (digits.length != PHONE_LENGTH) return "x".repeat(digits.length)
        return "${digits.take(2)}x-xxx-${digits.takeLast(VISIBLE_TAIL)}"
    }

    fun token(value: String): String =
        if (value.length <= TOKEN_VISIBLE) "****" else value.take(TOKEN_VISIBLE) + "****"

    /** Replaces every run of 4+ digits (ids, phones, OTPs, PINs) inside free text. */
    fun digitRuns(text: String): String = digitRun.replace(text) { "#".repeat(it.value.length) }

    /**
     * Replaces every digit. Needed where input arrives one key at a time (a PIN typed digit by digit,
     * an OTP or citizen id being typed): run-length masking would let the value be rebuilt from logs.
     */
    fun allDigits(text: String): String = text.map { if (it.isDigit()) '#' else it }.joinToString("")
}
