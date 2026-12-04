package org.tlife.electronicpolicy.feature.auth.data.mapper

import org.tlife.electronicpolicy.core.common.mapper.Mapper
import org.tlife.electronicpolicy.feature.auth.data.remote.dto.OtpChallengeDto
import org.tlife.electronicpolicy.feature.auth.domain.model.OtpSession
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/** Relative server times (seconds) -> absolute instants, so countdowns survive recomposition. */
internal class OtpChallengeMapper(private val clock: Clock) : Mapper<OtpChallengeDto, OtpSession> {
    override fun map(input: OtpChallengeDto): OtpSession {
        val now = clock.now()
        val validFor = input.expiresInSec.coerceAtLeast(0).seconds
        return OtpSession(
            reference = input.otpRef,
            maskedPhone = input.maskedMobileNo,
            validFor = validFor,
            expiresAt = now + validFor,
            resendAvailableAt = now + input.resendAfterSec.coerceAtLeast(0).seconds,
        )
    }
}
