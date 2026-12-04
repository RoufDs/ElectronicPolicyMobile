package org.tlife.electronicpolicy.feature.auth.domain.model

enum class CitizenIdError { Length, Checksum }

/** Thai citizen id: 13 digits, the last one is the mod-11 check digit of the first 12. */
object CitizenIdValidator {
    const val LENGTH = 13
    private const val MOD = 11
    private const val CHECK_INDEX = 12

    fun validate(digits: String): CitizenIdError? {
        if (digits.length != LENGTH || !digits.all(Char::isDigit)) return CitizenIdError.Length
        val sum = (0 until CHECK_INDEX).sumOf { index -> (digits[index] - '0') * (LENGTH - index) }
        val check = (MOD - sum % MOD) % 10
        return if (check == digits[CHECK_INDEX] - '0') null else CitizenIdError.Checksum
    }
}

/** Thai mobile: 10 digits starting with 06, 08 or 09. */
object MobileNumberValidator {
    const val LENGTH = 10
    private val pattern = Regex("^0[689]\\d{8}$")

    fun isValid(digits: String): Boolean = pattern.matches(digits)
}

/** PIN: 6 digits, not all the same digit, not an ascending or descending run (design rule). */
object PinPolicy {
    const val LENGTH = 6

    fun isAcceptable(pin: String): Boolean {
        if (pin.length != LENGTH || !pin.all(Char::isDigit)) return false
        if (pin.all { it == pin[0] }) return false
        val steps = pin.zipWithNext { a, b -> b - a }
        return !(steps.all { it == 1 } || steps.all { it == -1 })
    }
}

/** OTP: 6 digits. */
object OtpPolicy {
    const val LENGTH = 6
}
