package org.tlife.electronicpolicy.feature.change

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWork
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWorkScope
import org.tlife.electronicpolicy.core.network.BlobUploader
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.testing.FakeAttachmentStore
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.change.data.remote.ChangeApi
import org.tlife.electronicpolicy.feature.change.data.remote.mock.ChangeMockRoutes
import org.tlife.electronicpolicy.feature.change.data.repository.ChangeRepositoryImpl
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.AddressType
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeAttachment
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The repository against the in-app mock backend, with fakes for storage, upload and the unit of work. */
class ChangeRepositoryTest {
    /** Runs like the real one: failures run the registered compensations in reverse; commits run on success. */
    private class FakeUnitOfWork : UnitOfWork {
        override suspend fun <T> execute(block: suspend UnitOfWorkScope.() -> T): AppResult<T> {
            val rollbacks = mutableListOf<suspend () -> Unit>()
            val commits = mutableListOf<suspend () -> Unit>()
            val scope =
                object : UnitOfWorkScope {
                    override fun onRollback(action: suspend () -> Unit) {
                        rollbacks += action
                    }

                    override fun onCommit(action: suspend () -> Unit) {
                        commits += action
                    }

                    override suspend fun <T> dbTransaction(
                        block: app.cash.sqldelight.TransactionWithReturn<T>.() -> T,
                    ): T = error("no database in this test")
                }
            return try {
                val value = scope.block()
                commits.forEach { it() }
                AppResult.Success(value)
            } catch (e: AppException) {
                rollbacks.asReversed().forEach { it() }
                AppResult.Failure(e.error)
            }
        }
    }

    private class FakeUploader : BlobUploader {
        val uploaded = mutableListOf<String>()
        var fail = false

        override suspend fun put(url: String, bytes: ByteArray, mimeType: String): AppResult<Unit> {
            if (fail) return AppResult.Failure(AppError.NoInternet)
            uploaded += url
            return AppResult.Success(Unit)
        }
    }

    private val store = FakeAttachmentStore()
    private val uploader = FakeUploader()
    private val requests = mutableListOf<String>()
    private val keys = mutableListOf<String?>()

    private fun repository(vararg routes: MockRoute) =
        ChangeRepositoryImpl(
            api =
                ChangeApi(
                    mockHttpClient(*routes) {
                        requests += "${it.method.value} ${it.url.encodedPath}"
                        if (it.method.value == "POST") keys += it.headers["Idempotency-Key"]
                    },
                ),
            uploader = uploader,
            attachments = store,
            unitOfWork = FakeUnitOfWork(),
        )

    private val repository = repository(ChangeMockRoutes())

    private fun form(): AddressForm {
        store.files["doc"] = ByteArray(10)
        return AddressForm(
            policyId = "P1",
            houseNo = "99/9",
            province = "กรุงเทพมหานคร",
            district = "เขตจตุจักร",
            subdistrict = "แขวงจตุจักร",
            postalCode = "10900",
            documents = listOf(ChangeAttachment("doc", "house.pdf", "application/pdf", 10)),
        )
    }

    @Test
    fun policiesAndCatalogCome() =
        runTest {
            val policies = (repository.policies() as AppResult.Success).data
            assertEquals(listOf("5100012345", "7200056789", "MR-330019"), policies.map { it.number })
            val catalog = (repository.addressCatalog() as AppResult.Success).data
            assertEquals("10900", catalog.postalCodeOf("กรุงเทพมหานคร", "เขตจตุจักร", "แขวงจตุจักร"))
            assertTrue(catalog.provinces.map { it.name }.containsAll(listOf("นนทบุรี", "เชียงใหม่")))
        }

    @Test
    fun theCatalogIsFetchedOnlyOnce() =
        runTest {
            repository.addressCatalog()
            repository.addressCatalog()
            assertEquals(1, requests.count { it.endsWith("change/address-catalog") })
        }

    @Test
    fun currentAddressNamesThePolicyOrAllPolicies() =
        runTest {
            val one = (repository.currentAddress("P1") as AppResult.Success).data
            assertEquals("5100012345 • ประกันรายเดี่ยว (OL)", one.policyLabel)
            assertTrue(one.registered.contains("10900"))
            assertNull((repository.currentAddress(null) as AppResult.Success).data.policyLabel)
        }

    @Test
    fun historyStartsWithTheTwoSeededRequests() =
        runTest {
            val list = (repository.requests() as AppResult.Success).data
            assertEquals(listOf("EN6900119", "EN6900118"), list.map { it.refNo })
            assertEquals(ChangeStatus.InProgress, list[0].status)
            assertEquals(ChangeItem.AddressRegistered, list[0].item)
            assertEquals("5100012345", list[0].policyNumber)
            assertEquals(ChangeStatus.Completed, list[1].status)
            assertNull(list[1].policyNumber)
        }

    @Test
    fun submitUploadsSendsAndShowsUpInTheHistory() =
        runTest {
            val result = repository.submitAddress(form())
            val request = (result as AppResult.Success).data
            assertEquals("EN6900120", request.refNo)
            assertEquals(ChangeItem.AddressRegistered, request.item)
            assertEquals("5100012345", request.policyNumber)
            assertEquals(ChangeStatus.InProgress, request.status)
            assertEquals(1, uploader.uploaded.size)
            // The POSTs (upload url + request) carry an Idempotency-Key; the sent file leaves the store.
            assertTrue(keys.isNotEmpty() && keys.all { !it.isNullOrBlank() })
            assertTrue(store.files.isEmpty())
            val list = (repository.requests() as AppResult.Success).data
            assertEquals("EN6900120", list.first().refNo)
            assertEquals(request, (repository.request("EN6900120") as AppResult.Success).data)
        }

    @Test
    fun aContactAddressForAllPoliciesIsRecordedAsSuch() =
        runTest {
            val request =
                (
                    repository.submitAddress(
                        form().copy(policyId = null, type = AddressType.Contact),
                    ) as AppResult.Success
                ).data
            assertEquals(ChangeItem.AddressContact, request.item)
            assertNull(request.policyNumber)
        }

    @Test
    fun referenceNumbersContinue() =
        runTest {
            val first = (repository.submitAddress(form()) as AppResult.Success).data
            val second = (repository.submitAddress(form()) as AppResult.Success).data
            assertEquals("EN6900120", first.refNo)
            assertEquals("EN6900121", second.refNo)
        }

    @Test
    fun aFailedUploadSendsNothingAndKeepsTheFile() =
        runTest {
            uploader.fail = true
            val result = repository.submitAddress(form())
            assertEquals(AppError.NoInternet, (result as AppResult.Failure).error)
            assertTrue(requests.none { it == "POST /change/requests" || it.endsWith("POST change/requests") })
            assertEquals(1, store.files.size)
        }

    @Test
    fun aRejectedRequestRollsTheUploadBack() =
        runTest {
            val rejecting =
                MockRoute { request ->
                    if (request.method.value == "POST" && request.url.encodedPath.endsWith("change/requests")) {
                        MockResponses.failure(HttpStatusCode.BadRequest, code = "CHANGE_REJECTED")
                    } else {
                        null
                    }
                }
            val repo = repository(rejecting, ChangeMockRoutes())
            val result = repo.submitAddress(form())
            assertIs<AppError.Api>((result as AppResult.Failure).error)
            // The uploaded blob is deleted again, and the picked file stays for another try.
            assertTrue(requests.any { it.startsWith("DELETE") && it.contains("change/attachments/") })
            assertEquals(1, store.files.size)
        }

    @Test
    fun aMissingFileFailsBeforeAnyRequest() =
        runTest {
            val withMissing = form().copy(documents = listOf(ChangeAttachment("gone", "x.pdf", "application/pdf", 1)))
            val result = repository.submitAddress(withMissing)
            assertIs<AppError.Local>((result as AppResult.Failure).error)
            assertTrue(requests.isEmpty())
        }

    @Test
    fun anUnknownRequestIsNotFound() =
        runTest {
            val result = repository.request("EN0")
            assertIs<AppResult.Failure>(result)
        }

    @Test
    fun aServerErrorReachesTheCaller() =
        runTest {
            val failing = MockRoute { MockResponses.failure(HttpStatusCode.InternalServerError, code = "99999") }
            val result = repository(failing).requests()
            assertIs<AppResult.Failure>(result)
        }
}
