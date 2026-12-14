package org.tlife.electronicpolicy.feature.claim

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWork
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWorkScope
import org.tlife.electronicpolicy.core.network.BlobUploader
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.testing.FakeAttachmentStore
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.claim.data.local.ClaimDraftLocalDataSource
import org.tlife.electronicpolicy.feature.claim.data.remote.ClaimApi
import org.tlife.electronicpolicy.feature.claim.data.remote.mock.ClaimMockRoutes
import org.tlife.electronicpolicy.feature.claim.data.repository.ClaimRepositoryImpl
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimAttachment
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDraft
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The repository against the in-app mock backend, with fakes for storage, upload and the unit of work. */
class ClaimRepositoryTest {
    private var now = Instant.fromEpochSeconds(1_800_000_000)
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val session =
        SessionManager(
            FakeTokenStore(AuthTokens("a", "r", "C-1")),
            FakePinStore(),
            BiometricPreference(FakeSecureStorage()),
            UserDataCleaner {},
            clock,
            5.minutes,
        )

    private class MemoryDrafts : ClaimDraftLocalDataSource {
        val rows = mutableMapOf<String, ClaimDraft>()

        override suspend fun load(customerId: String) = rows[customerId]

        override suspend fun save(customerId: String, form: ClaimForm, savedAtMillis: Long) {
            rows[customerId] = ClaimDraft(form, savedAtMillis)
        }

        override suspend fun delete(customerId: String) {
            rows.remove(customerId)
        }
    }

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

    private val drafts = MemoryDrafts()
    private val store = FakeAttachmentStore()
    private val uploader = FakeUploader()
    private val deletedBlobs = mutableListOf<String>()
    private val repository =
        ClaimRepositoryImpl(
            api =
                ClaimApi(
                    mockHttpClient(ClaimMockRoutes()) {
                        if (it.method.value ==
                            "DELETE"
                        ) {
                            deletedBlobs += it.url.encodedPath
                        }
                    },
                ),
            uploader = uploader,
            drafts = drafts,
            attachments = store,
            unitOfWork = FakeUnitOfWork(),
            session = session,
            clock = clock,
        )

    private suspend fun attachment(id: String): ClaimAttachment {
        store.files[id] = ByteArray(10)
        return ClaimAttachment(id, "$id.jpg", "image/jpeg", 10)
    }

    private suspend fun readyForm(): ClaimForm {
        val receipt = attachment("receipt")
        val cert = attachment("cert")
        return ClaimForm(
            policyId = "P2",
            mainType = "อุบัติเหตุ",
            subType = "ค่ารักษาพยาบาล",
            cause = "ลื่นล้ม",
            hospital = "โรงพยาบาลกรุงเทพ",
            admitDate = "2026-12-01",
            dischargeDate = "2026-12-02",
            amount = "1500",
            payout = PayoutMethod.Cheque,
            attachments = mapOf(AttachmentSlot.Receipt to listOf(receipt), AttachmentSlot.MedicalCert to listOf(cert)),
            certified = true,
        )
    }

    private suspend fun otp(): org.tlife.electronicpolicy.feature.claim.domain.model.OtpChallenge =
        (repository.requestOtp() as AppResult.Success).data

    @Test
    fun submitSendsTheClaimAndCleansUp() =
        runTest {
            val form = readyForm()
            repository.saveDraft(form)
            val result = repository.submit(form, "123456", otp())
            val receipt = (result as AppResult.Success).data
            assertTrue(receipt.no.startsWith("CL"))
            assertEquals(2, uploader.uploaded.size)
            // The draft and the files are gone once the claim is accepted.
            assertNull((repository.draft() as AppResult.Success).data)
            assertTrue(store.files.isEmpty())
            // It shows up in the history, newest first.
            val page = (repository.history(0) as AppResult.Success).data
            assertEquals(receipt.no, page.items.first().no)
        }

    @Test
    fun aWrongCodeUploadsNothingAndKeepsEverything() =
        runTest {
            val form = readyForm()
            repository.saveDraft(form)
            val result = repository.submit(form, "000000", otp())
            assertIs<AppResult.Failure>(result)
            assertTrue(uploader.uploaded.isEmpty())
            assertNotNull((repository.draft() as AppResult.Success).data)
            assertEquals(2, store.files.size)
        }

    @Test
    fun aFailedUploadKeepsTheDraftAndTheFiles() =
        runTest {
            val form = readyForm()
            repository.saveDraft(form)
            uploader.fail = true
            val result = repository.submit(form, "123456", otp())
            assertEquals(AppError.NoInternet, (result as AppResult.Failure).error)
            assertNotNull((repository.draft() as AppResult.Success).data)
            assertEquals(2, store.files.size)
        }

    @Test
    fun aDraftExpiresAfterThirtyDays() =
        runTest {
            val form = readyForm()
            repository.saveDraft(form)
            now += 29.days
            assertNotNull((repository.draft() as AppResult.Success).data)
            now += 2.days
            assertNull((repository.draft() as AppResult.Success).data)
            // Its files go with it.
            assertTrue(store.files.isEmpty())
        }

    @Test
    fun savingAgainDeletesFilesTheFormNoLongerUses() =
        runTest {
            val form = readyForm()
            repository.saveDraft(form)
            repository.saveDraft(form.copy(attachments = form.attachments - AttachmentSlot.MedicalCert))
            assertEquals(setOf("receipt"), store.files.keys)
        }

    @Test
    fun historyIsPagedAndDetailMasksTheAccount() =
        runTest {
            val first = (repository.history(0) as AppResult.Success).data
            assertTrue(first.items.isNotEmpty())
            var last = first
            while (last.nextPage !=
                null
            ) {
                last = (repository.history(checkNotNull(last.nextPage)) as AppResult.Success).data
            }
            assertNull(last.nextPage)
            val paid = (repository.detail("CL6990005") as AppResult.Success).data
            assertEquals(ClaimStatus.Paid, paid.summary.status)
            val masked = paid.maskedAccount.orEmpty()
            assertTrue(masked.startsWith("x") && masked.takeLast(4).all(Char::isDigit), masked)
            val more = (repository.detail("CL6990012") as AppResult.Success).data
            assertEquals(ClaimStatus.MoreDocuments, more.summary.status)
            assertTrue(more.requestedDocuments.isNotEmpty())
        }

    @Test
    fun sendingMoreDocumentsMovesTheClaimOn() =
        runTest {
            val file = attachment("extra")
            assertIs<AppResult.Success<Unit>>(repository.sendMoreDocuments("CL6990012", listOf(file)))
            assertEquals(1, uploader.uploaded.size)
            assertTrue(store.files.isEmpty())
            val detail = (repository.detail("CL6990012") as AppResult.Success).data
            assertEquals(ClaimStatus.InProgress, detail.summary.status)
        }
}
