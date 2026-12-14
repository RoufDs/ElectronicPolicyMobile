package org.tlife.electronicpolicy.feature.notification.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.feature.notification.data.remote.NotificationApi
import org.tlife.electronicpolicy.feature.notification.data.remote.dto.NoticeDto
import org.tlife.electronicpolicy.feature.notification.data.remote.dto.NoticeListDto

/** Fake inbox for debug builds: the three sample messages of the V6.0 demo; read marks persist until the app exits. */
internal class NotificationMockRoutes : MockRoute {
    private var items: List<NoticeDto> = SEED

    override suspend fun handle(request: HttpRequestData): MockReply? {
        val path = request.url.encodedPath
        return when {
            request.method == HttpMethod.Get && path.endsWith("/${NotificationApi.LIST}") -> {
                MockResponses.success(Json.encodeToJsonElement(NoticeListDto.serializer(), NoticeListDto(items)))
            }

            request.method == HttpMethod.Post && path.endsWith("/${NotificationApi.READ_ALL}") -> {
                items = items.map { it.copy(read = true) }
                MockResponses.success(JsonNull)
            }

            request.method == HttpMethod.Post -> {
                val id =
                    READ_PATH
                        .matchEntire(path)
                        ?.groupValues
                        ?.get(1)
                        ?.toLongOrNull() ?: return null
                items = items.map { if (it.id == id) it.copy(read = true) else it }
                MockResponses.success(JsonNull)
            }

            else -> {
                null
            }
        }
    }

    private companion object {
        val READ_PATH = Regex(".*/${NotificationApi.LIST}/(\\d+)/read$")

        val SEED =
            listOf(
                NoticeDto(
                    id = 4,
                    type = "promo",
                    title = "สิทธิพิเศษตรวจสุขภาพประจำปี",
                    body =
                        "ลูกค้าทีไลฟ์ตรวจสุขภาพประจำปีที่โรงพยาบาลคู่สัญญาในราคาพิเศษ " +
                            "ตั้งแต่ 1 ธ.ค. 2569 – 31 ม.ค. 2570 จำกัด 1 สิทธิ์ต่อกรมธรรม์ (ตัวอย่าง)",
                    at = "2026-12-09T14:45:00",
                    go = "news",
                    imageUrl = MockImages.HEALTH_PROMO,
                ),
                NoticeDto(
                    id = 1,
                    type = "pay",
                    title = "แจ้งเตือนชำระเบี้ยประกัน",
                    body = "กรมธรรม์ 5100012345 ครบกำหนดชำระ 15/12/2569 จำนวน 25,800.00 บาท",
                    at = "2026-11-30T09:00:00",
                    go = "payList",
                ),
                NoticeDto(
                    id = 2,
                    type = "claim",
                    title = "มีความคืบหน้าเรื่องเคลมของท่าน",
                    body =
                        "บริษัทขอเอกสารเพิ่มเติมสำหรับเคลมเลขที่ CL6990012 " +
                            "กรุณาเข้าไปส่งเอกสารเพิ่มในเมนูประวัติเคลม",
                    at = "2026-11-15T14:20:00",
                    go = "claimHistory",
                ),
                NoticeDto(
                    id = 3,
                    type = "change",
                    title = "คำขอเปลี่ยนแปลงข้อมูลดำเนินการเรียบร้อย",
                    body = "คำขอเลขที่ EN6900118 (Email) ดำเนินการเรียบร้อยแล้ว",
                    at = "2026-10-05T10:00:00",
                    read = true,
                    go = "changeHistory",
                ),
            )
    }
}

/**
 * Banner URLs for the mock backend: a bundled file, so debug builds show images without a network.
 * Host tests have no resource environment: the sample then simply has no image.
 */
internal object MockImages {
    val HEALTH_PROMO: String? = runCatching { Res.getUri("files/promo_health_mock.png") }.getOrNull()
}
