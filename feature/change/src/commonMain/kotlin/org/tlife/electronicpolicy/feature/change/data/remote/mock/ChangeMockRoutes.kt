package org.tlife.electronicpolicy.feature.change.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tlife.electronicpolicy.core.common.format.thailandIsoDateTime
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.network.mock.jsonBody
import org.tlife.electronicpolicy.feature.change.data.remote.dto.AddressCatalogDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeRequestDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeRequestsDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeablePoliciesDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeablePolicyDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.CurrentAddressDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.DistrictDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ProvinceDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.SubdistrictDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.UploadUrlDto
import kotlin.time.Clock

/**
 * Fake change-request backend for debug builds, with the V6.0 demo's data: three changeable policies, a small
 * province / district / subdistrict catalog, two requests in the history (EN6900119 in progress, EN6900118
 * completed) and a working submit that adds a request (EN6900120, ...) to the history until the app exits.
 */
internal class ChangeMockRoutes(private val clock: Clock = Clock.System) : MockRoute {
    private var requests: List<ChangeRequestDto> = SEED
    private var sequence = FIRST_SEQUENCE
    private var blobs = 0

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

    private fun get(tail: String, request: HttpRequestData): MockReply? =
        when (tail) {
            "policies" -> {
                MockResponses.success(json(ChangeablePoliciesDto.serializer(), ChangeablePoliciesDto(POLICIES)))
            }

            "address-catalog" -> {
                MockResponses.success(json(AddressCatalogDto.serializer(), CATALOG))
            }

            "address/current" -> {
                val label = POLICIES.firstOrNull { it.id == request.url.parameters["policyId"] }?.let(::policyLabel)
                MockResponses.success(json(CurrentAddressDto.serializer(), CurrentAddressDto(label, ADDRESS, ADDRESS)))
            }

            "requests" -> {
                val sorted = requests.sortedByDescending { it.submittedAt }
                MockResponses.success(json(ChangeRequestsDto.serializer(), ChangeRequestsDto(sorted)))
            }

            else -> {
                null
            }
        }

    private fun post(tail: String, request: HttpRequestData): MockReply? =
        when (tail) {
            "attachments/upload-url" -> uploadUrl()
            "requests" -> submit(request.jsonBody()?.let { runCatching { it.jsonObject }.getOrNull() })
            else -> null
        }

    private fun uploadUrl(): MockReply {
        blobs++
        val id = "change-blob-$blobs"
        return MockResponses.success(
            json(UploadUrlDto.serializer(), UploadUrlDto(id, "https://mock-storage.invalid$BLOB_PATH$id")),
        )
    }

    private fun submit(body: JsonObject?): MockReply {
        sequence++
        val refNo = "EN690${sequence.toString().padStart(SEQUENCE_DIGITS, '0')}"
        val policy = POLICIES.firstOrNull { it.id == body.string("policyId") }
        val item = if (body.string("addressType") == "CONTACT") "ADDRESS_CONTACT" else "ADDRESS_REGISTERED"
        val created = ChangeRequestDto(refNo, item, policy?.number, thailandIsoDateTime(clock.now()), "IN_PROGRESS")
        requests = listOf(created) + requests
        return MockResponses.success(json(ChangeRequestDto.serializer(), created))
    }

    private fun <T> json(serializer: KSerializer<T>, value: T): JsonElement =
        Json.encodeToJsonElement(
            serializer,
            value,
        )

    private fun JsonObject?.string(key: String): String? = this?.get(key)?.jsonPrimitive?.contentOrNull

    private companion object {
        val ROUTE = Regex(".*/change(?:/(.*))?")
        const val BLOB_PATH = "/mock-blob/"
        const val FIRST_SEQUENCE = 119
        const val SEQUENCE_DIGITS = 4
        const val ADDRESS = "99/9 หมู่บ้านสุขสันต์ ถนนพหลโยธิน แขวงจตุจักร เขตจตุจักร กรุงเทพมหานคร 10900"

        val POLICIES =
            listOf(
                ChangeablePolicyDto("P1", "5100012345", "ทีไลฟ์ สะสมทรัพย์ 20/10 (ตัวอย่าง)"),
                ChangeablePolicyDto("P2", "7200056789", "ทีไลฟ์ PA สุขใจ พลัส (ตัวอย่าง)"),
                ChangeablePolicyDto("P3", "MR-330019", "คุ้มครองสินเชื่อที่อยู่อาศัย (ตัวอย่าง)"),
            )

        // The label under the title of the address form: the number and the kind of insurance.
        fun policyLabel(policy: ChangeablePolicyDto): String =
            when (policy.id) {
                "P1" -> "${policy.number} • ประกันรายเดี่ยว (OL)"
                "P2" -> "${policy.number} • ประกันรายเดี่ยว (IPA)"
                else -> "${policy.number} • ประกันสินเชื่อ (MRTA)"
            }

        val CATALOG =
            AddressCatalogDto(
                listOf(
                    ProvinceDto(
                        "กรุงเทพมหานคร",
                        listOf(
                            DistrictDto(
                                "เขตจตุจักร",
                                listOf(
                                    SubdistrictDto("แขวงจตุจักร", "10900"),
                                    SubdistrictDto("แขวงลาดยาว", "10900"),
                                    SubdistrictDto("แขวงเสนานิคม", "10900"),
                                ),
                            ),
                            DistrictDto(
                                "เขตบางรัก",
                                listOf(
                                    SubdistrictDto("แขวงมหาพฤฒาราม", "10500"),
                                    SubdistrictDto("แขวงสีลม", "10500"),
                                    SubdistrictDto("แขวงสุริยวงศ์", "10500"),
                                ),
                            ),
                        ),
                    ),
                    ProvinceDto(
                        "นนทบุรี",
                        listOf(
                            DistrictDto(
                                "อำเภอเมืองนนทบุรี",
                                listOf(SubdistrictDto("ตำบลสวนใหญ่", "11000"), SubdistrictDto("ตำบลตลาดขวัญ", "11000")),
                            ),
                            DistrictDto(
                                "อำเภอปากเกร็ด",
                                listOf(
                                    SubdistrictDto("ตำบลปากเกร็ด", "11120"),
                                    SubdistrictDto("ตำบลบ้านใหม่", "11120"),
                                ),
                            ),
                        ),
                    ),
                    ProvinceDto(
                        "เชียงใหม่",
                        listOf(
                            DistrictDto(
                                "อำเภอเมืองเชียงใหม่",
                                listOf(SubdistrictDto("ตำบลศรีภูมิ", "50200"), SubdistrictDto("ตำบลช้างม่อย", "50300")),
                            ),
                            DistrictDto(
                                "อำเภอสารภี",
                                listOf(SubdistrictDto("ตำบลยางเนิ้ง", "50140"), SubdistrictDto("ตำบลสารภี", "50140")),
                            ),
                        ),
                    ),
                ),
            )

        val SEED =
            listOf(
                ChangeRequestDto("EN6900119", "ADDRESS_REGISTERED", "5100012345", "2026-12-11T12:58:00", "IN_PROGRESS"),
                ChangeRequestDto("EN6900118", "EMAIL", null, "2026-10-02T10:15:00", "COMPLETED"),
            )
    }
}
