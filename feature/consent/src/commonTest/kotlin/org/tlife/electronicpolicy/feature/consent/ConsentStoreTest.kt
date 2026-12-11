package org.tlife.electronicpolicy.feature.consent

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId
import org.tlife.electronicpolicy.feature.consent.domain.repository.ConsentRepository
import org.tlife.electronicpolicy.feature.consent.domain.usecase.AcceptConsentUseCase
import org.tlife.electronicpolicy.feature.consent.domain.usecase.GetPendingConsentsUseCase
import org.tlife.electronicpolicy.feature.consent.domain.usecase.SaveMarketingOptInUseCase
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentStore
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentStoreFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

class ConsentStoreTest {
    private class FakeRepository(var pending: List<ConsentDocument>) : ConsentRepository {
        val accepted = mutableListOf<ConsentDocument>()
        var marketing: Boolean? = null

        override suspend fun saveMarketingOptIn(optIn: Boolean): AppResult<Unit> {
            marketing = optIn
            return AppResult.Success(Unit)
        }

        override suspend fun getPendingDocuments(): AppResult<List<ConsentDocument>> = AppResult.Success(pending)

        override suspend fun accept(document: ConsentDocument): AppResult<Unit> {
            accepted += document
            return AppResult.Success(Unit)
        }
    }

    private val documents =
        listOf(
            // Two editions of the one document: exercises the "next pending document" flow.
            ConsentDocument(ConsentDocumentId.TermsAndPrivacy, "1.1"),
            ConsentDocument(ConsentDocumentId.TermsAndPrivacy, "1.2"),
        )

    private fun TestScope.store(repository: FakeRepository): ConsentStore {
        val io = StandardTestDispatcher(testScheduler)
        return ConsentStoreFactory(
            storeFactory = DefaultStoreFactory(),
            session =
                SessionManager(
                    FakeTokenStore(),
                    FakePinStore(),
                    BiometricPreference(FakeSecureStorage()),
                    UserDataCleaner {},
                    Clock.System,
                    5.minutes,
                ),
            mainContext = StandardTestDispatcher(testScheduler),
            getPendingConsents = GetPendingConsentsUseCase(repository, io),
            acceptConsent = AcceptConsentUseCase(repository, io),
            saveMarketingOptIn = SaveMarketingOptInUseCase(repository, io),
        ).create()
    }

    private fun ConsentStore.readAndAcceptSelected() {
        accept(ConsentStore.Intent.ScrolledToEnd(state.selectedIndex))
        accept(ConsentStore.Intent.ToggleAccepted(true))
        accept(ConsentStore.Intent.Accept)
    }

    @Test
    fun acceptingEveryDocumentPublishesAllAccepted() =
        runStoreTest {
            val repository = FakeRepository(documents)
            val store = store(repository)
            store.labels.test {
                advanceUntilIdle()
                assertFalse(store.state.isLoading)

                store.readAndAcceptSelected()
                advanceUntilIdle()
                store.readAndAcceptSelected()
                advanceUntilIdle()

                assertEquals(ConsentStore.Label.AllAccepted, awaitItem())
                assertEquals(documents, repository.accepted)
            }
        }

    @Test
    fun marketingChoiceIsStoredWhenTheLastDocumentIsAccepted() =
        runStoreTest {
            val repository = FakeRepository(documents)
            val store = store(repository)
            store.labels.test {
                advanceUntilIdle()
                store.accept(ConsentStore.Intent.ToggleMarketing(true))
                store.readAndAcceptSelected()
                advanceUntilIdle()
                store.readAndAcceptSelected()
                advanceUntilIdle()
                assertEquals(ConsentStore.Label.AllAccepted, awaitItem())
                assertEquals(true, repository.marketing)
            }
        }

    @Test
    fun cannotAcceptWithoutReadingToEnd() =
        runStoreTest {
            val repository = FakeRepository(documents)
            val store = store(repository)
            advanceUntilIdle()

            store.accept(ConsentStore.Intent.ToggleAccepted(true))
            store.accept(ConsentStore.Intent.Accept)
            advanceUntilIdle()

            assertFalse(store.state.documents[0].checked)
            assertEquals(emptyList(), repository.accepted)
        }

    @Test
    fun nothingPendingSkipsStraightOn() =
        runStoreTest {
            val store = store(FakeRepository(emptyList()))
            store.labels.test {
                advanceUntilIdle()
                assertEquals(ConsentStore.Label.AllAccepted, awaitItem())
            }
        }
}
