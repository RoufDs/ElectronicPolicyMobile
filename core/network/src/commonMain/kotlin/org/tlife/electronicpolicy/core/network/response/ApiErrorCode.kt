package org.tlife.electronicpolicy.core.network.response

/** error.code values, spelled exactly as the backend sends them. */
object ApiErrorCode {
    /** Spelled ATTEMP (sic) by the backend: do not "fix" it. */
    const val ATTEMPT_EXCEED = "ATTEMP_EXCEED"

    // Proposed codes for the onboarding APIs — ยืนยันกับ API Core ก่อนใช้งานจริง
    const val CUSTOMER_NOT_FOUND = "CUSTOMER_NOT_FOUND"
    const val OTP_INVALID = "OTP_INVALID"
    const val OTP_EXPIRED = "OTP_EXPIRED"
}
