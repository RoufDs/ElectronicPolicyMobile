package org.tlife.electronicpolicy.feature.auth.data.remote.dto

import kotlinx.serialization.Serializable

// Proposed contracts — confirm field names with API Core (OTP endpoints are not in the API list yet).

@Serializable
internal data class VerifyCustomerRequestDto(
    /** "CITIZEN_ID" or "PASSPORT". */
    val docType: String,
    val docNo: String,
    /** yyyy-MM-dd, CE. */
    val birthDate: String,
    val mobileNo: String,
) {
    override fun toString(): String = "VerifyCustomerRequestDto(****)"
}

@Serializable
internal data class OtpChallengeDto(
    val otpRef: String,
    val maskedMobileNo: String = "",
    val expiresInSec: Int = DEFAULT_EXPIRES_IN_SEC,
    val resendAfterSec: Int = DEFAULT_RESEND_AFTER_SEC,
) {
    companion object {
        const val DEFAULT_EXPIRES_IN_SEC = 300
        const val DEFAULT_RESEND_AFTER_SEC = 45
    }
}

@Serializable
internal data class ResendOtpRequestDto(val otpRef: String)

@Serializable
internal data class VerifyOtpRequestDto(val otpRef: String, val otp: String) {
    override fun toString(): String = "VerifyOtpRequestDto(otpRef=$otpRef, otp=****)"
}

@Serializable
internal data class TokenPairDto(
    val accessToken: String,
    val refreshToken: String,
    val customerId: String = "",
) {
    override fun toString(): String = "TokenPairDto(****)"
}
