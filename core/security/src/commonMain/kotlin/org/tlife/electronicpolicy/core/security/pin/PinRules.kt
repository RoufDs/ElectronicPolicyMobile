package org.tlife.electronicpolicy.core.security.pin

/** Rules every 6-digit PIN follows, shared by registration (feature:auth) and change PIN (feature:settings). */
object PinRules {
    const val LENGTH = 6

    /** Wrong PINs in a row before the customer has to register again. */
    const val MAX_ATTEMPTS = 5

    private const val ASCENDING = "0123456789012"
    private const val DESCENDING = "9876543210987"

    /** [forbidden] holds extra PINs to refuse, e.g. the customer's date of birth written as DDMMYY. */
    fun isAcceptable(pin: String, forbidden: Collection<String> = emptyList()): Boolean {
        if (pin.length != LENGTH || !pin.all(Char::isDigit)) return false
        if (pin.all { it == pin[0] }) return false
        if (ASCENDING.contains(pin) || DESCENDING.contains(pin)) return false
        return pin !in forbidden
    }
}
