package org.tlife.electronicpolicy.feature.home.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.home.data.remote.HomeApi
import org.tlife.electronicpolicy.feature.home.data.remote.dto.DueDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.HistoryCountsDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.HomeSummaryDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.PromoDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.PromoListDto
import org.tlife.electronicpolicy.feature.home.data.remote.dto.TodoDto

/** Fake Home backend for debug builds, with the sample customer of the V6.0 demo. */
internal class HomeMockRoutes : MockRoute {
    override suspend fun handle(request: HttpRequestData): MockReply? {
        if (request.method != HttpMethod.Get) return null
        val path = request.url.encodedPath
        return when {
            path.endsWith("/${HomeApi.SUMMARY}") -> {
                MockResponses.success(Json.encodeToJsonElement(HomeSummaryDto.serializer(), SUMMARY))
            }

            path.endsWith("/${HomeApi.PROMOTIONS}") -> {
                MockResponses.success(Json.encodeToJsonElement(PromoListDto.serializer(), PROMOS))
            }

            path.endsWith("/${HomeApi.HISTORY_COUNTS}") -> {
                MockResponses.success(Json.encodeToJsonElement(HistoryCountsDto.serializer(), HISTORY_COUNTS))
            }

            else -> {
                null
            }
        }
    }

    private companion object {
        // Matches the demo data of the claim, change and payment mocks (the hub shows what those histories hold).
        val HISTORY_COUNTS = HistoryCountsDto(claims = 4, changes = 2, payments = 3)

        val SUMMARY =
            HomeSummaryDto(
                firstName = "สมชาย",
                lastName = "ใจดี",
                policyCount = 5,
                activeCount = 4,
                nextDue = DueDto(dueDate = "2026-12-15", amount = 25_800.0, policyNumber = "5100012345"),
                todos =
                    listOf(
                        TodoDto(
                            type = "DUE_PREMIUM",
                            dueDate = "2026-12-15",
                            amount = 25_800.0,
                            policyNumber = "5100012345",
                        ),
                        TodoDto(type = "CLAIM_DOCS", claimNo = "CL6990012"),
                    ),
            )

        val PROMOS =
            PromoListDto(
                listOf(
                    PromoDto(
                        "n1",
                        "ทีไลฟ์ห่วงใยคุณ: ตรวจสุขภาพประจำปีได้ที่โรงพยาบาลคู่สัญญา (ตัวอย่างข่าวสาร)",
                        "HEALTH",
                    ),
                    PromoDto(
                        "n2",
                        "ลดหย่อนภาษีได้สูงสุด 100,000 บาท กับแบบประกันชีวิตที่เข้าเงื่อนไข (ตัวอย่าง)",
                        "TAX",
                    ),
                    PromoDto("n3", "ดาวน์โหลดหนังสือรับรองการชำระเบี้ยประกันได้แล้ววันนี้", "NEW"),
                ),
            )
    }
}
