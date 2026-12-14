package org.tlife.electronicpolicy.feature.policy.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.policy.data.remote.PolicyApi
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.BeneficiaryDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PaymentDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDetailDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDocumentDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.PolicyListDto
import org.tlife.electronicpolicy.feature.policy.data.remote.dto.RiderDto

/** Fake policy backend for debug builds: the five sample policies of the V6.0 demo. */
internal class PolicyMockRoutes : MockRoute {
    override suspend fun handle(request: HttpRequestData): MockReply? {
        if (request.method != HttpMethod.Get) return null
        val path = request.url.encodedPath
        val match = ROUTE.matchEntire(path) ?: return null
        val id = match.groupValues[ID_GROUP]
        val tail = match.groupValues[TAIL_GROUP]
        return when {
            id.isEmpty() -> {
                MockResponses.success(
                    Json.encodeToJsonElement(PolicyListDto.serializer(), PolicyListDto(DETAILS.map { it.policy })),
                )
            }

            else -> {
                val detail = DETAILS.firstOrNull { it.policy.id == id }
                when {
                    detail == null -> {
                        MockResponses.failure(HttpStatusCode.NotFound, code = "POLICY_NOT_FOUND")
                    }

                    tail == "/document" -> {
                        MockResponses.success(
                            Json.encodeToJsonElement(PolicyDocumentDto.serializer(), document(detail.policy)),
                        )
                    }

                    else -> {
                        MockResponses.success(Json.encodeToJsonElement(PolicyDetailDto.serializer(), detail))
                    }
                }
            }
        }
    }

    private fun document(policy: PolicyDto) =
        PolicyDocumentDto(
            fileName = "${policy.number}${policy.certificate?.let { "_$it" }.orEmpty()}.pdf",
            passwordExample = PASSWORD_EXAMPLE,
        )

    private companion object {
        val ROUTE = Regex(".*/${PolicyApi.LIST}(?:/([^/]+?))?(/document)?")
        const val ID_GROUP = 1
        const val TAIL_GROUP = 2

        // Date of birth 15/08/1985 as ddMMyyyy in the Buddhist era.
        const val PASSWORD_EXAMPLE = "15082528"
        const val INSURED = "นายสมชาย ใจดี"
        const val SPOUSE = "นางสมหญิง ใจดี"
        const val BROKER = "บริษัท ตัวอย่างโบรกเกอร์ จำกัด (โบรกเกอร์)"
        const val BANK = "สถาบันการเงินตัวอย่าง จำกัด (มหาชน)"

        val DETAILS: List<PolicyDetailDto> =
            listOf(
                PolicyDetailDto(
                    policy =
                        PolicyDto(
                            id = "P1",
                            type = "OL",
                            typeName = "ประกันรายเดี่ยว (OL)",
                            plan = "ทีไลฟ์ สะสมทรัพย์ 20/10 (ตัวอย่าง)",
                            number = "5100012345",
                            insuredName = INSURED,
                            coverages = listOf("Life", "อุบัติเหตุ"),
                            sumAssured = 1_000_000.0,
                            startDate = "2022-12-15",
                            endDate = "2042-12-15",
                            status = "IN_FORCE",
                            billPayment = true,
                        ),
                    term = "20 ปี",
                    payTerm = "10 ปี",
                    taxRight = "ใช้สิทธิ",
                    agentName = "นางสาวพรทิพย์ ใจงาม (พนักงานขาย)",
                    beneficiaries =
                        listOf(
                            BeneficiaryDto(SPOUSE, "คู่สมรส", 50),
                            BeneficiaryDto("ด.ช.ภูมิ ใจดี", "บุตร", 50),
                        ),
                    riders =
                        listOf(
                            RiderDto("สัญญาหลัก สะสมทรัพย์ 20/10", 1_000_000.0, 24_300.0, "2042-12-15"),
                            RiderDto("สัญญาเพิ่มเติมอุบัติเหตุ (อ.บ.1)", 500_000.0, 1_500.0, "2042-12-15"),
                        ),
                    payment = PaymentDto(25_800.0, "รายปี", "Bill Payment", "2026-12-15"),
                ),
                PolicyDetailDto(
                    policy =
                        PolicyDto(
                            id = "P2",
                            type = "IPA",
                            typeName = "ประกันรายเดี่ยว (IPA)",
                            plan = "ทีไลฟ์ PA สุขใจ พลัส (ตัวอย่าง)",
                            number = "7200056789",
                            insuredName = INSURED,
                            coverages = listOf("Life", "Health", "อุบัติเหตุ"),
                            sumAssured = 300_000.0,
                            medicalLimit = "อุบัติเหตุ 30,000 บาท/ครั้ง",
                            startDate = "2026-06-10",
                            endDate = "2027-06-10",
                            status = "IN_FORCE",
                            billPayment = true,
                        ),
                    term = "1 ปี",
                    payTerm = "1 ปี",
                    taxRight = "ไม่ใช้สิทธิ",
                    agentName = "นายวีระ มั่นคง (พนักงานขาย)",
                    family = listOf("นายสมชาย ใจดี", SPOUSE, "ด.ช.ภูมิ ใจดี"),
                    beneficiaries = listOf(BeneficiaryDto(SPOUSE, "คู่สมรส", 100)),
                    riders =
                        listOf(
                            RiderDto("สัญญาหลัก PA สุขใจ พลัส", 300_000.0, 3_200.0, "2027-06-10"),
                            RiderDto("ค่ารักษาพยาบาลจากอุบัติเหตุ", 30_000.0, 800.0, "2027-06-10"),
                            RiderDto("ค่ารักษาพยาบาล OPD", 5_000.0, 500.0, "2027-06-10"),
                        ),
                    payment = PaymentDto(4_500.0, "รายปี", "Bill Payment", "2027-06-10"),
                ),
                PolicyDetailDto(
                    policy =
                        PolicyDto(
                            id = "P3",
                            type = "GL",
                            typeName = "ประกันกลุ่ม (GL / GPA)",
                            plan = "ประกันกลุ่มพนักงาน (ตัวอย่าง)",
                            number = "GL-880021",
                            certificate = "000154",
                            insuredName = INSURED,
                            holder = "บริษัท ตัวอย่างพัฒนา จำกัด",
                            coverages = listOf("Life", "Health"),
                            sumAssured = 200_000.0,
                            medicalLimit = "IPD 20,000 / OPD 1,000",
                            startDate = "2026-01-01",
                            endDate = "2026-12-31",
                            status = "IN_FORCE",
                        ),
                    term = "1 ปี",
                    payTerm = "-",
                    taxRight = "-",
                    agentName = BROKER,
                    beneficiaries = listOf(BeneficiaryDto(SPOUSE, "คู่สมรส", 100)),
                    riders =
                        listOf(
                            RiderDto("ประกันชีวิตกลุ่ม", 200_000.0, null, "2026-12-31"),
                            RiderDto("ค่ารักษาพยาบาลผู้ป่วยใน", 20_000.0, null, "2026-12-31"),
                            RiderDto("ค่ารักษาพยาบาลผู้ป่วยนอก", 1_000.0, null, "2026-12-31"),
                        ),
                ),
                PolicyDetailDto(
                    policy =
                        PolicyDto(
                            id = "P4",
                            type = "GMRTA",
                            typeName = "ประกันคุ้มครองสินเชื่อ (GMRTA)",
                            plan = "คุ้มครองสินเชื่อที่อยู่อาศัย (ตัวอย่าง)",
                            number = "MR-330019",
                            certificate = "0045871",
                            insuredName = INSURED,
                            holder = BANK,
                            coverages = listOf("Life"),
                            sumAssured = 2_500_000.0,
                            startDate = "2024-03-01",
                            endDate = "2049-03-01",
                            status = "IN_FORCE",
                        ),
                    term = "25 ปี",
                    payTerm = "ชำระครั้งเดียว",
                    taxRight = "ใช้สิทธิ",
                    agentName = BROKER,
                    beneficiaries = listOf(BeneficiaryDto(BANK, "ผู้ให้สินเชื่อ", 100)),
                    riders = listOf(RiderDto("คุ้มครองชีวิต ลดลงตามยอดสินเชื่อ", 2_500_000.0, 62_000.0, "2049-03-01")),
                ),
                PolicyDetailDto(
                    policy =
                        PolicyDto(
                            id = "P5",
                            type = "OL",
                            typeName = "ประกันรายเดี่ยว (OL)",
                            plan = "ทีไลฟ์ คุ้มครองชีวิต 10 (ตัวอย่าง)",
                            number = "5100004321",
                            insuredName = INSURED,
                            coverages = listOf("Life"),
                            sumAssured = 500_000.0,
                            startDate = "2014-05-01",
                            endDate = "2024-05-01",
                            status = "ENDED",
                        ),
                    term = "10 ปี",
                    payTerm = "10 ปี",
                    taxRight = "-",
                    agentName = "-",
                ),
            )
    }
}
