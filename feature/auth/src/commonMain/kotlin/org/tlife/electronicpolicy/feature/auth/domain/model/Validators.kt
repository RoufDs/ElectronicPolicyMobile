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

/** Passport: 6 to 12 letters or digits (V6 Register). */
object PassportValidator {
    const val MIN_LENGTH = 6
    const val MAX_LENGTH = 12
    private val pattern = Regex("^[A-Za-z0-9]{$MIN_LENGTH,$MAX_LENGTH}$")

    fun isValid(value: String): Boolean = pattern.matches(value)
}

enum class BirthDateError { NotARealDate, InFuture }

/** Date of birth: a real calendar date that is not after today. */
object BirthDateValidator {
    fun validate(date: BirthDate, today: BirthDate): BirthDateError? =
        when {
            !date.isRealDate -> BirthDateError.NotARealDate
            date > today -> BirthDateError.InFuture
            else -> null
        }
}

/**
 * PIN: 6 digits, not all the same digit, not a run (also across the 9 to 0 wrap, V6 demo rule) and, when the
 * date of birth is known, not that date as DDMMYY in either calendar (CE or Buddhist Era).
 */
object PinPolicy {
    const val LENGTH = 6

    /** Wrong PINs at the login screen before the customer has to register again. */
    const val MAX_ATTEMPTS = 5

    private const val ASCENDING = "0123456789012"
    private const val DESCENDING = "9876543210987"
    private const val BUDDHIST_ERA_OFFSET = 543
    private const val YEAR_DIGITS = 100

    fun isAcceptable(pin: String, birthDate: BirthDate? = null): Boolean {
        if (pin.length != LENGTH || !pin.all(Char::isDigit)) return false
        if (pin.all { it == pin[0] }) return false
        if (ASCENDING.contains(pin) || DESCENDING.contains(pin)) return false
        return birthDate == null || pin !in birthDateCandidates(birthDate)
    }

    private fun birthDateCandidates(date: BirthDate): List<String> {
        val dayMonth = date.day.toString().padStart(2, '0') + date.month.toString().padStart(2, '0')

        fun yy(year: Int) = (year % YEAR_DIGITS).toString().padStart(2, '0')
        return listOf(dayMonth + yy(date.year), dayMonth + yy(date.year + BUDDHIST_ERA_OFFSET))
    }
}

/** OTP: 6 digits. */
object OtpPolicy {
    const val LENGTH = 6
}
