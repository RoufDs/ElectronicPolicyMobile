package org.tlife.electronicpolicy.feature.claim.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.common.message.AppPush
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.network.mock.jsonBody
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.feature.claim.data.remote.ClaimApi
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.CatalogDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimDetailDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimListDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimOtpTokenDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimReceiptDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimSummaryDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.EligiblePoliciesDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.EligiblePolicyDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.MainTypeDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.OtpChallengeDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.SubTypeDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.UploadUrlDto
import kotlin.random.Random

/**
 * Fake claim backend for debug builds, with the V6.0 demo's data: three claims (more documents requested, paid,
 * rejected), the claim catalog, and a working submit that adds a claim to the history until the app exits.
 * OTP: 000000 -> OTP_INVALID, 999999 -> OTP_EXPIRED, any other code is accepted (like the onboarding mock).
 */
internal class ClaimMockRoutes(private val messages: AppMessages = AppMessages()) : MockRoute {
    private var claims: List<ClaimDetailDto> = SEED
    private var sequence = FIRST_SEQUENCE
    private var blobs = 0
    private var references = 0

    override suspend fun handle(request: HttpRequestData): MockReply? {
        val path = request.url.encodedPath
        if (request.method == HttpMethod.Put && path.contains(BLOB_PATH)) return MockResponses.success(JsonNull)
        val tail = ROUTE.matchEntire(path)?.groupValues?.get(1) ?: return null
        return when (request.method) {
            HttpMethod.Get -> get(tail, request)
            HttpMethod.Post -> post(tail, request)
            HttpMethod.Delete -> if (tail.startsWith("attachments/")) MockResponses.success(JsonNull) else null
            else -> null
        }
    }

    private fun get(tail: String, request: HttpRequestData): MockReply =
        when {
            tail == "eligible-policies" -> {
                MockResponses.success(json(EligiblePoliciesDto.serializer(), EligiblePoliciesDto(ELIGIBLE)))
            }

            tail == "catalog" -> {
                MockResponses.success(json(CatalogDto.serializer(), CATALOG))
            }

            tail.isEmpty() -> {
                val page = request.url.parameters["page"]?.toIntOrNull() ?: 0
                val sorted = claims.sortedByDescending { it.summary.admitDate }
                val items = sorted.drop(page * ClaimApi.PAGE_SIZE).take(ClaimApi.PAGE_SIZE).map { it.summary }
                val more = sorted.size > (page + 1) * ClaimApi.PAGE_SIZE
                val list = ClaimListDto(items, nextPage = if (more) page + 1 else null)
                MockResponses.success(json(ClaimListDto.serializer(), list))
            }

            else -> {
                claims.firstOrNull { it.summary.no == tail }?.let {
                    MockResponses.success(json(ClaimDetailDto.serializer(), it))
                } ?: MockResponses.failure(HttpStatusCode.NotFound, code = "CLAIM_NOT_FOUND")
            }
        }

    private fun post(tail: String, request: HttpRequestData): MockReply? {
        val body = request.jsonBody()?.let { runCatching { it.jsonObject }.getOrNull() }
        return when {
            tail == "otp" -> requestOtp()
            tail == "otp/verify" -> verifyOtp(body)
            tail == "attachments/upload-url" -> uploadUrl()
            tail.isEmpty() -> submit(body)
            tail.endsWith("/documents") -> sendDocuments(tail.removeSuffix("/documents"))
            else -> null
        }
    }

    private fun requestOtp(): MockReply {
        references++
        val reference = REFERENCES[references % REFERENCES.size]
        val code = Random.nextInt(SMS_CODE_MIN, SMS_CODE_MAX)
        messages.push(AppPush(SMS_TITLE, "รหัส OTP ของท่านคือ $code (Ref. $reference) ใช้ได้ภายใน 5 นาที"))
        return MockResponses.success(
            json(OtpChallengeDto.serializer(), OtpChallengeDto(reference, RESEND_AFTER_SECONDS)),
        )
    }

    private fun verifyOtp(body: JsonObject?): MockReply =
        when (body.string("otp")) {
            OTP_INVALID -> MockResponses.failure(HttpStatusCode.BadRequest, code = ApiErrorCode.OTP_INVALID)
            OTP_EXPIRED -> MockResponses.failure(HttpStatusCode.BadRequest, code = ApiErrorCode.OTP_EXPIRED)
            else -> MockResponses.success(json(ClaimOtpTokenDto.serializer(), ClaimOtpTokenDto("mock-otp-token")))
        }

    private fun uploadUrl(): MockReply {
        blobs++
        val id = "blob-$blobs"
        return MockResponses.success(
            json(UploadUrlDto.serializer(), UploadUrlDto(id, "https://mock-storage.invalid$BLOB_PATH$id")),
        )
    }

    private fun submit(body: JsonObject?): MockReply {
        sequence++
        val no = "CL699${sequence.toString().padStart(SEQUENCE_DIGITS, '0')}"
        val amount = body?.get("amount")?.jsonPrimitive?.doubleOrNull ?: 0.0
        val sub = body.string("subType").orEmpty()
        val hospital = body.string("hospital").orEmpty()
        val summary =
            ClaimSummaryDto(no, "RECEIVED", sub, body.string("admitDate").orEmpty(), hospital, amount, paid = null)
        val policy = ELIGIBLE.firstOrNull { it.id == body.string("policyId") }
        val detail =
            ClaimDetailDto(
                summary = summary,
                policyNumber = policy?.number.orEmpty(),
                mainType = body.string("mainType").orEmpty(),
                receivedDate = TODAY,
                payout = body.string("payout"),
                bank = body.string("bank"),
                accountNumber = body.string("accountNumber"),
            )
        claims = listOf(detail) + claims
        val receipt =
            ClaimReceiptDto(no, "${TODAY}T10:00:00", policy?.number.orEmpty(), sub, amount, "RECEIVED", MOCK_EMAIL)
        return MockResponses.success(json(ClaimReceiptDto.serializer(), receipt))
    }

    private fun sendDocuments(no: String): MockReply {
        val found =
            claims.firstOrNull { it.summary.no == no }
                ?: return MockResponses.failure(HttpStatusCode.NotFound, code = "CLAIM_NOT_FOUND")
        claims =
            claims.map {
                if (it === found) {
                    it.copy(summary = it.summary.copy(status = "IN_PROGRESS"), requestedDocuments = emptyList())
                } else {
                    it
                }
            }
        return MockResponses.success(JsonNull)
    }

    private fun <T> json(serializer: kotlinx.serialization.KSerializer<T>, value: T): JsonElement =
        Json.encodeToJsonElement(serializer, value)

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private companion object {
        val ROUTE = Regex(".*/claims(?:/(.*))?")
        const val BLOB_PATH = "/mock-blob/"
        const val OTP_INVALID = "000000"
        const val OTP_EXPIRED = "999999"
        const val SMS_TITLE = "SMS จาก T-LIFE"
        const val SMS_CODE_MIN = 100_000
        const val SMS_CODE_MAX = 1_000_000
        const val RESEND_AFTER_SECONDS = 45
        const val FIRST_SEQUENCE = 12
        const val SEQUENCE_DIGITS = 4
        const val TODAY = "2026-12-14"
        const val INSURED = "นายสมชาย ใจดี"
        const val MOCK_EMAIL = "so*****@example.com"
        val REFERENCES = listOf("C4F8", "H2L7", "W9R3")

        val ELIGIBLE =
            listOf(
                EligiblePolicyDto(
                    "P2",
                    "ทีไลฟ์ PA สุขใจ พลัส (ตัวอย่าง)",
                    "ประกันรายเดี่ยว (IPA)",
                    "7200056789",
                    null,
                    INSURED,
                ),
                EligiblePolicyDto(
                    "P3",
                    "ประกันกลุ่มพนักงาน (ตัวอย่าง)",
                    "ประกันกลุ่ม (GL / GPA)",
                    "GL-880021",
                    "000154",
                    INSURED,
                ),
            )

        val CATALOG =
            CatalogDto(
                types =
                    listOf(
                        MainTypeDto("ประกันอุบัติเหตุ", listOf(SubTypeDto("ค่ารักษาพยาบาลจากอุบัติเหตุ", 5000.0))),
                        MainTypeDto(
                            "ประกันสุขภาพ",
                            listOf(
                                SubTypeDto("IPD ผู้ป่วยใน", 20000.0),
                                SubTypeDto("OPD ผู้ป่วยนอก", 5000.0),
                                SubTypeDto("HB ค่าชดเชยรายวัน", null),
                                SubTypeDto("DENT ทันตกรรม", 5000.0),
                                SubTypeDto("LABTEST ตรวจวินิจฉัยโรคด้านรังสีเอกซ์", 5000.0),
                            ),
                        ),
                    ),
                hospitals =
                    listOf(
                        "โรงพยาบาลสุขใจเวชการ (ตัวอย่าง)",
                        "โรงพยาบาลรักษ์ชีวิต (ตัวอย่าง)",
                        "โรงพยาบาลเมืองใหม่การแพทย์ (ตัวอย่าง)",
                        "คลินิกทันตกรรมยิ้มสวย (ตัวอย่าง)",
                        "ศูนย์ตรวจวินิจฉัยเอกซเรย์ดี (ตัวอย่าง)",
                    ),
                banks =
                    listOf(
                        "ธนาคารกรุงเทพ",
                        "ธนาคารกสิกรไทย",
                        "ธนาคารกรุงไทย",
                        "ธนาคารไทยพาณิชย์",
                        "ธนาคารกรุงศรีอยุธยา",
                        "ธนาคารทหารไทยธนชาต",
                        "ธนาคารออมสิน",
                    ),
            )

        val SEED =
            listOf(
                ClaimDetailDto(
                    summary =
                        ClaimSummaryDto(
                            "CL6990012",
                            "MORE_DOCS",
                            "OPD ผู้ป่วยนอก",
                            "2026-11-12",
                            "โรงพยาบาลสุขใจเวชการ (ตัวอย่าง)",
                            3200.0,
                            null,
                        ),
                    policyNumber = "7200056789",
                    mainType = "ประกันสุขภาพ",
                    receivedDate = "2026-11-13",
                    payout = "TRANSFER",
                    bank = "ธนาคารกสิกรไทย",
                    accountNumber = "1234567890",
                    requestedDocuments = listOf("ใบแจ้งค่าใช้จ่ายแยกรายการ"),
                ),
                ClaimDetailDto(
                    summary =
                        ClaimSummaryDto(
                            "CL6990005",
                            "PAID",
                            "IPD ผู้ป่วยใน",
                            "2026-09-02",
                            "โรงพยาบาลรักษ์ชีวิต (ตัวอย่าง)",
                            18500.0,
                            18500.0,
                        ),
                    policyNumber = "GL-880021 / 000154",
                    mainType = "ประกันสุขภาพ",
                    receivedDate = "2026-09-08",
                    payDate = "2026-09-20",
                    payout = "TRANSFER",
                    bank = "ธนาคารกสิกรไทย",
                    accountNumber = "1234567890",
                ),
                ClaimDetailDto(
                    summary =
                        ClaimSummaryDto(
                            "CL6990001",
                            "REJECTED",
                            "ค่ารักษาพยาบาลจากอุบัติเหตุ",
                            "2026-07-05",
                            "โรงพยาบาลเมืองใหม่การแพทย์ (ตัวอย่าง)",
                            2800.0,
                            0.0,
                        ),
                    policyNumber = "7200056789",
                    mainType = "ประกันอุบัติเหตุ",
                    receivedDate = "2026-07-07",
                    rejectReason = "ค่าใช้จ่ายบางรายการไม่อยู่ในความคุ้มครองตามเงื่อนไขกรมธรรม์ (ตัวอย่าง)",
                ),
            )
    }
}
