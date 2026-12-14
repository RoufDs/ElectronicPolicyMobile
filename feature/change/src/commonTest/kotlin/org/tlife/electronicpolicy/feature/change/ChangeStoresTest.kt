package org.tlife.electronicpolicy.feature.change

import app.cash.turbine.test
import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.media.PickedFile
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.error_no_internet
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.testing.FakeAttachmentStore
import org.tlife.electronicpolicy.core.testing.FakeFilePicker
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.change.domain.model.AddressType
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetAddressCatalogUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeRequestUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeRequestsUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeablePoliciesUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetCurrentAddressUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.PickAttachmentUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.RemoveAttachmentUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.SubmitAddressChangeUseCase
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressError
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressField
import org.tlife.electronicpolicy.feature.change.presentation.address.AddressEdit
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressMsg
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressReducer
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressStore
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressUseCases
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneMsg
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneReducer
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneStore
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryMsg
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryReducer
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryStore
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectMsg
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectReducer
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectStore
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.select.PolicyOptionUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

@Suppress("LargeClass") // reducers and stores of the four screens
class ChangeStoresTest {
    private val session =
        SessionManager(
            FakeTokenStore(),
            FakePinStore(),
            BiometricPreference(FakeSecureStorage()),
            UserDataCleaner {},
            Clock.System,
            5.minutes,
        )
    private val repository = FakeChangeRepository()
    private val attachments = FakeAttachmentStore()
    private val picker = FakeFilePicker(attachments)

    private fun <S : Any, M : Any> reduce(reducer: Reducer<S, M>, state: S, msg: M): S =
        with(reducer) { state.reduce(msg) }

    // ---- reducers

    @Test
    fun historyReducerCoversLoadingFailedAndLoaded() {
        var state = ChangeHistoryStore.State()
        assertTrue(state.showSkeleton)
        state = reduce(ChangeHistoryReducer, state, ChangeHistoryMsg.Loaded(emptyList()))
        assertTrue(state.isEmpty)
        state = reduce(ChangeHistoryReducer, state, ChangeHistoryMsg.Loading)
        assertFalse(state.isEmpty)
        state = reduce(ChangeHistoryReducer, state, ChangeHistoryMsg.Failed(ErrorUi(Res.string.error_no_internet)))
        assertFalse(state.isEmpty)
        assertNotNull(state.error)
        state = reduce(ChangeHistoryReducer, state, ChangeHistoryMsg.Loading)
        assertNull(state.error)
    }

    @Test
    fun selectReducerKeepsTheChosenIndexInRange() {
        val options = listOf(PolicyOptionUi("P1", "5100012345 • x"), PolicyOptionUi(null, null))
        var state = reduce(ChangeSelectReducer, ChangeSelectStore.State(), ChangeSelectMsg.Loaded(options))
        assertEquals("P1", state.selected?.policyId)
        state = reduce(ChangeSelectReducer, state, ChangeSelectMsg.Selected(1))
        assertNull(state.selected?.policyId)
        state = reduce(ChangeSelectReducer, state, ChangeSelectMsg.Selected(9))
        assertEquals(1, state.selectedIndex)
    }

    @Test
    fun editingAFieldClearsOnlyItsError() {
        val state =
            ChangeAddressStore.State(
                errors =
                    mapOf(
                        AddressField.HouseNo to AddressError.Required,
                        AddressField.Province to AddressError.Required,
                    ),
            )
        val next =
            reduce(
                ChangeAddressReducer,
                state,
                ChangeAddressMsg.Form(state.form, emptyList(), setOf(AddressField.HouseNo)),
            )
        assertEquals(setOf(AddressField.Province), next.errors.keys)
    }

    @Test
    fun doneReducerShowsAndHidesTheDownloadNote() {
        var state = ChangeDoneStore.State("EN1")
        state = reduce(ChangeDoneReducer, state, ChangeDoneMsg.Download(true))
        assertTrue(state.downloadShown)
        state = reduce(ChangeDoneReducer, state, ChangeDoneMsg.Download(false))
        assertFalse(state.downloadShown)
    }

    // ---- stores

    private fun selectStore(main: TestDispatcher) =
        ChangeSelectStoreFactory(
            DefaultStoreFactory(),
            session,
            main,
            GetChangeablePoliciesUseCase(repository, main),
        ).create()

    @Test
    fun selectLoadsThePoliciesAndAddsTheAllOption() =
        runStoreTest { main ->
            val store = selectStore(main)
            advanceUntilIdle()
            val options = store.state.options
            assertEquals(listOf("P1", null), options.map { it.policyId })
            assertEquals("5100012345 • ทีไลฟ์ สะสมทรัพย์", options.first().label)
            assertFalse(store.state.isLoading)
            store.dispose()
        }

    @Test
    fun selectOpensOnlyTheAddressForm() =
        runStoreTest { main ->
            val store = selectStore(main)
            advanceUntilIdle()
            store.labels.test {
                store.accept(ChangeSelectStore.Intent.SelectPolicy(1))
                store.accept(ChangeSelectStore.Intent.OpenItem(ChangeItem.AddressRegistered))
                assertEquals(ChangeSelectStore.Label.OpenAddress(null), awaitItem())
                store.accept(ChangeSelectStore.Intent.SelectPolicy(0))
                store.accept(ChangeSelectStore.Intent.OpenItem(ChangeItem.AddressRegistered))
                assertEquals(ChangeSelectStore.Label.OpenAddress("P1"), awaitItem())
                for (item in listOf(
                    ChangeItem.Name,
                    ChangeItem.Mobile,
                    ChangeItem.Email,
                    ChangeItem.RefundAccount,
                    ChangeItem.Consent,
                )) {
                    store.accept(ChangeSelectStore.Intent.OpenItem(item))
                    assertEquals(ChangeSelectStore.Label.ComingSoon, awaitItem())
                }
            }
            store.dispose()
        }

    @Test
    fun selectShowsAnErrorAndRetries() =
        runStoreTest { main ->
            repository.policiesResult = AppResult.Failure(AppError.NoInternet)
            val store = selectStore(main)
            advanceUntilIdle()
            assertEquals(Res.string.error_no_internet, store.state.error?.message)
            repository.policiesResult = AppResult.Success(emptyList())
            store.accept(ChangeSelectStore.Intent.Refresh)
            advanceUntilIdle()
            assertNull(store.state.error)
            // No changeable policy: the "all policies" choice is still there.
            assertEquals(listOf(null), store.state.options.map { it.policyId })
            store.dispose()
        }

    @Test
    fun historyLoadsFormatsAndRetries() =
        runStoreTest { main ->
            repository.requestsResult = AppResult.Failure(AppError.NoInternet)
            val store =
                ChangeHistoryStoreFactory(
                    DefaultStoreFactory(),
                    session,
                    main,
                    GetChangeRequestsUseCase(repository, main),
                ).create()
            advanceUntilIdle()
            assertNotNull(store.state.error)
            repository.requestsResult =
                AppResult.Success(
                    listOf(
                        ChangeRequest(
                            "EN6900119",
                            ChangeItem.AddressRegistered,
                            "5100012345",
                            "2026-12-11T12:58:00",
                            ChangeStatus.InProgress,
                        ),
                    ),
                )
            store.accept(ChangeHistoryStore.Intent.Refresh)
            advanceUntilIdle()
            val row = store.state.items.single()
            assertEquals("11/12/2569", row.dateText)
            assertEquals("5100012345", row.policyNumber)
            assertNull(store.state.error)
            store.dispose()
        }

    @Test
    fun historyIsEmptyWhenThereAreNoRequests() =
        runStoreTest { main ->
            val store =
                ChangeHistoryStoreFactory(
                    DefaultStoreFactory(),
                    session,
                    main,
                    GetChangeRequestsUseCase(repository, main),
                ).create()
            advanceUntilIdle()
            assertTrue(store.state.isEmpty)
            store.dispose()
        }

    @Test
    fun doneFormatsTheSubmissionTimeAndShowsTheDownloadNote() =
        runStoreTest { main ->
            repository.requestsResult =
                AppResult.Success(
                    listOf(
                        ChangeRequest(
                            "EN6900119",
                            ChangeItem.AddressRegistered,
                            "5100012345",
                            "2026-12-11T12:58:00",
                            ChangeStatus.InProgress,
                        ),
                    ),
                )
            val store =
                ChangeDoneStoreFactory(
                    DefaultStoreFactory(),
                    session,
                    main,
                    GetChangeRequestUseCase(repository, main),
                ).create("EN6900119")
            advanceUntilIdle()
            assertEquals("11/12/2569 12:58", store.state.request?.submittedText)
            store.accept(ChangeDoneStore.Intent.Download)
            assertTrue(store.state.downloadShown)
            store.accept(ChangeDoneStore.Intent.DismissDownload)
            assertFalse(store.state.downloadShown)
            store.labels.test {
                store.accept(ChangeDoneStore.Intent.OpenHistory)
                assertEquals(ChangeDoneStore.Label.OpenHistory, awaitItem())
                store.accept(ChangeDoneStore.Intent.OpenHome)
                assertEquals(ChangeDoneStore.Label.OpenHome, awaitItem())
            }
            store.dispose()
        }

    private fun addressStore(main: TestDispatcher, policyId: String? = "P1") =
        ChangeAddressStoreFactory(
            DefaultStoreFactory(),
            session,
            main,
            ChangeAddressUseCases(
                getCurrent = GetCurrentAddressUseCase(repository, main),
                getCatalog = GetAddressCatalogUseCase(repository, main),
                pickAttachment = PickAttachmentUseCase(picker, main),
                removeAttachment = RemoveAttachmentUseCase(attachments, main),
                submit = SubmitAddressChangeUseCase(repository, main),
            ),
        ).create(policyId)

    private fun ChangeAddressStore.fill() {
        accept(ChangeAddressStore.Intent.Edit(AddressEdit.HouseNo("99/9")))
        accept(ChangeAddressStore.Intent.Edit(AddressEdit.Province("กรุงเทพมหานคร")))
        accept(ChangeAddressStore.Intent.Edit(AddressEdit.District("เขตจตุจักร")))
        accept(ChangeAddressStore.Intent.Edit(AddressEdit.Subdistrict("แขวงจตุจักร")))
    }

    @Test
    fun addressLoadsTheCurrentDataAndTheCatalog() =
        runStoreTest { main ->
            val store = addressStore(main)
            advanceUntilIdle()
            assertEquals(ChangeAddressStore.Phase.Ready, store.state.phase)
            assertEquals("5100012345 • OL", store.state.policyLabel)
            assertEquals("P1", store.state.form.policyId)
            assertNotNull(store.state.catalog)
            store.dispose()
        }

    @Test
    fun addressFailsToLoadAndRetriesKeepingWhatWasTyped() =
        runStoreTest { main ->
            repository.catalogResult = AppResult.Failure(AppError.Timeout)
            val store = addressStore(main)
            advanceUntilIdle()
            assertEquals(ChangeAddressStore.Phase.Failed, store.state.phase)
            store.accept(ChangeAddressStore.Intent.Edit(AddressEdit.HouseNo("12")))
            repository.catalogResult = FakeChangeRepository().catalogResult
            store.accept(ChangeAddressStore.Intent.Retry)
            advanceUntilIdle()
            assertEquals(ChangeAddressStore.Phase.Ready, store.state.phase)
            assertEquals("12", store.state.form.houseNo)
            store.dispose()
        }

    @Test
    fun theCascadeFillsThePostalCode() =
        runStoreTest { main ->
            val store = addressStore(main)
            advanceUntilIdle()
            store.fill()
            assertEquals("10900", store.state.form.postalCode)
            store.accept(ChangeAddressStore.Intent.Edit(AddressEdit.Type(AddressType.Contact)))
            assertEquals(AddressType.Contact, store.state.form.type)
            store.dispose()
        }

    @Test
    fun submittingAnIncompleteFormShowsTheErrorsAndSendsNothing() =
        runStoreTest { main ->
            val store = addressStore(main)
            advanceUntilIdle()
            store.accept(ChangeAddressStore.Intent.Submit)
            advanceUntilIdle()
            assertEquals(AddressError.Required, store.state.errors[AddressField.HouseNo])
            assertEquals(AddressError.Required, store.state.errors[AddressField.Document])
            assertTrue(repository.submitted.isEmpty())
            store.dispose()
        }

    @Test
    fun aPickedFileIsListedAndRemovable() =
        runStoreTest { main ->
            picker.next = AppResult.Success(PickedFile("f1", "house.pdf", "application/pdf", 2048))
            val store = addressStore(main)
            advanceUntilIdle()
            store.accept(ChangeAddressStore.Intent.Pick(PickSource.Document))
            advanceUntilIdle()
            assertEquals(
                "2 KB",
                store.state.files
                    .single()
                    .sizeText,
            )
            assertFalse(store.state.picking)
            store.accept(ChangeAddressStore.Intent.RemoveFile("f1"))
            advanceUntilIdle()
            assertTrue(store.state.files.isEmpty())
            assertTrue(attachments.files.isEmpty())
            store.dispose()
        }

    @Test
    fun aRejectedFileShowsANoticeAndKeepsTheForm() =
        runStoreTest { main ->
            picker.next = AppResult.Failure(AppError.FileTooLarge)
            val store = addressStore(main)
            advanceUntilIdle()
            store.accept(ChangeAddressStore.Intent.Pick(PickSource.Photos))
            advanceUntilIdle()
            assertNotNull(store.state.notice)
            store.accept(ChangeAddressStore.Intent.DismissNotice)
            assertNull(store.state.notice)
            store.dispose()
        }

    @Test
    fun aCompleteFormIsSubmittedAndTheReferenceIsPublished() =
        runStoreTest { main ->
            picker.next = AppResult.Success(PickedFile("f1", "house.pdf", "application/pdf", 2048))
            val store = addressStore(main)
            advanceUntilIdle()
            store.fill()
            store.accept(ChangeAddressStore.Intent.Pick(PickSource.Document))
            advanceUntilIdle()
            store.labels.test {
                store.accept(ChangeAddressStore.Intent.Submit)
                advanceUntilIdle()
                assertEquals(ChangeAddressStore.Label.Submitted("EN6900120"), awaitItem())
            }
            assertEquals("99/9", repository.submitted.single().houseNo)
            store.dispose()
        }

    @Test
    fun aFailedSubmitKeepsTheFormAndShowsANotice() =
        runStoreTest { main ->
            picker.next = AppResult.Success(PickedFile("f1", "house.pdf", "application/pdf", 2048))
            repository.submitResult = AppResult.Failure(AppError.NoInternet)
            val store = addressStore(main)
            advanceUntilIdle()
            store.fill()
            store.accept(ChangeAddressStore.Intent.Pick(PickSource.Document))
            advanceUntilIdle()
            store.accept(ChangeAddressStore.Intent.Submit)
            advanceUntilIdle()
            assertFalse(store.state.submitting)
            assertEquals(Res.string.error_no_internet, store.state.notice?.message)
            assertEquals("99/9", store.state.form.houseNo)
            store.dispose()
        }

    @Test
    fun leavingDropsTheFilesPickedSoFar() =
        runStoreTest { main ->
            picker.next = AppResult.Success(PickedFile("f1", "house.pdf", "application/pdf", 2048))
            val store = addressStore(main)
            advanceUntilIdle()
            store.accept(ChangeAddressStore.Intent.Pick(PickSource.Document))
            advanceUntilIdle()
            assertTrue(attachments.files.isNotEmpty())
            store.labels.test {
                store.accept(ChangeAddressStore.Intent.Back)
                advanceUntilIdle()
                assertEquals(ChangeAddressStore.Label.Leave, awaitItem())
            }
            assertTrue(attachments.files.isEmpty())
            store.dispose()
        }
}
