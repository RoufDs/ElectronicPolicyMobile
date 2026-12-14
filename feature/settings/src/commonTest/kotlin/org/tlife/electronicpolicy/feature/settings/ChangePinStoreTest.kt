package org.tlife.electronicpolicy.feature.settings

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.test.advanceUntilIdle
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.error_no_internet
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.pin.PinRules
import org.tlife.electronicpolicy.core.testing.FakeBiometricAuthenticator
import org.tlife.electronicpolicy.core.testing.FakeDeviceSettingsLauncher
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.settings.data.repository.SecurityRepositoryImpl
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SavePinUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.VerifyPinUseCase
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinMsg
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinReducer
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinStore
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinStoreFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChangePinStoreTest {
    private val pinStore = FakePinStore("135790")
    private val security =
        SecurityRepositoryImpl(
            FakeBiometricAuthenticator(),
            BiometricPreference(FakeSecureStorage()),
            FakeDeviceSettingsLauncher(),
            pinStore,
        )
    private val session = TestSession()
    private val io = TestDispatcherProvider().io
    private val error = ErrorUi(Res.string.error_no_internet)

    private fun store(main: kotlin.coroutines.CoroutineContext) =
        ChangePinStoreFactory(
            DefaultStoreFactory(),
            session.manager,
            main,
            VerifyPinUseCase(security, io),
            SavePinUseCase(security, io),
        ).create()

    private fun ChangePinStore.type(pin: String) =
        pin.forEach {
            accept(
                ChangePinStore.Intent.EnterDigit(it.digitToInt()),
            )
        }

    // ---- reducers

    @Test
    fun reducerMovesThroughTheThreeSteps() {
        var state = ChangePinStore.State()
        assertEquals(ChangePinStore.Step.Old, state.step)
        state = with(ChangePinReducer) { state.reduce(ChangePinMsg.Entered(3)) }
        assertEquals(3, state.enteredCount)
        state = with(ChangePinReducer) { state.reduce(ChangePinMsg.OldAccepted) }
        assertEquals(ChangePinStore.Step.New, state.step)
        assertEquals(0, state.enteredCount)
        state = with(ChangePinReducer) { state.reduce(ChangePinMsg.NewAccepted) }
        assertEquals(ChangePinStore.Step.Confirm, state.step)
        state = with(ChangePinReducer) { state.reduce(ChangePinMsg.Mismatch) }
        assertEquals(ChangePinStore.Step.New, state.step)
        assertEquals(ChangePinStore.Message.Mismatch, state.message)
        assertEquals(1, state.rejectedCount)
    }

    @Test
    fun reducerKeepsAttemptsLeftWhileTypingButClearsRuleMessages() {
        var state = with(ChangePinReducer) { ChangePinStore.State().reduce(ChangePinMsg.WrongOld(3)) }
        state = with(ChangePinReducer) { state.reduce(ChangePinMsg.Entered(1)) }
        assertEquals(ChangePinStore.Message.WrongOld(3), state.message)
        state = with(ChangePinReducer) { state.reduce(ChangePinMsg.NewRejected(ChangePinStore.Message.Weak)) }
        state = with(ChangePinReducer) { state.reduce(ChangePinMsg.Entered(1)) }
        assertNull(state.message)
    }

    @Test
    fun reducerLocksOutAndDisablesInput() {
        val state = with(ChangePinReducer) { ChangePinStore.State().reduce(ChangePinMsg.LockedOut) }
        assertTrue(state.lockedOut)
        assertFalse(state.inputEnabled)
        val busy = with(ChangePinReducer) { ChangePinStore.State().reduce(ChangePinMsg.Busy) }
        assertFalse(busy.inputEnabled)
        val failed = with(ChangePinReducer) { busy.reduce(ChangePinMsg.SaveFailed(error)) }
        assertEquals(error, failed.error)
        assertEquals(ChangePinStore.Step.New, failed.step)
        assertTrue(failed.inputEnabled)
    }

    // ---- flow

    @Test
    fun wrongOldPinShowsAttemptsLeft() =
        runStoreTest { main ->
            val store = store(main)
            store.type("111222")
            advanceUntilIdle()
            assertEquals(ChangePinStore.Step.Old, store.state.step)
            assertEquals(ChangePinStore.Message.WrongOld(PinRules.MAX_ATTEMPTS - 1), store.state.message)
            assertEquals(0, store.state.enteredCount)
            assertFalse(store.state.lockedOut)
            store.dispose()
        }

    @Test
    fun lastWrongOldPinLocksOutAndConfirmLocksTheSession() =
        runStoreTest { main ->
            val store = store(main)
            repeat(PinRules.MAX_ATTEMPTS) {
                store.type("111222")
                advanceUntilIdle()
            }
            assertTrue(store.state.lockedOut)
            assertEquals(SessionState.Active, session.manager.state.value)
            // Input is ignored while locked out.
            store.type("135790")
            advanceUntilIdle()
            assertEquals(ChangePinStore.Step.Old, store.state.step)
            store.accept(ChangePinStore.Intent.ConfirmLockout)
            assertEquals(SessionState.Locked, session.manager.state.value)
            assertEquals("135790", pinStore.pin)
            store.dispose()
        }

    @Test
    fun correctOldPinMovesToTheNewPinStep() =
        runStoreTest { main ->
            val store = store(main)
            store.type("135790")
            advanceUntilIdle()
            assertEquals(ChangePinStore.Step.New, store.state.step)
            assertNull(store.state.message)
            store.dispose()
        }

    @Test
    fun weakNewPinIsRefused() =
        runStoreTest { main ->
            val store = store(main)
            store.type("135790")
            advanceUntilIdle()
            store.type("111111")
            assertEquals(ChangePinStore.Step.New, store.state.step)
            assertEquals(ChangePinStore.Message.Weak, store.state.message)
            store.type("123456")
            assertEquals(ChangePinStore.Message.Weak, store.state.message)
            assertEquals(ChangePinStore.Step.New, store.state.step)
            store.dispose()
        }

    @Test
    fun newPinEqualToTheOldOneIsRefused() =
        runStoreTest { main ->
            val store = store(main)
            store.type("135790")
            advanceUntilIdle()
            store.type("135790")
            assertEquals(ChangePinStore.Step.New, store.state.step)
            assertEquals(ChangePinStore.Message.SameAsOld, store.state.message)
            store.dispose()
        }

    @Test
    fun mismatchedConfirmationRestartsFromTheNewPinStep() =
        runStoreTest { main ->
            val store = store(main)
            store.type("135790")
            advanceUntilIdle()
            store.type("246802")
            assertEquals(ChangePinStore.Step.Confirm, store.state.step)
            store.type("246803")
            assertEquals(ChangePinStore.Step.New, store.state.step)
            assertEquals(ChangePinStore.Message.Mismatch, store.state.message)
            assertEquals("135790", pinStore.pin)
            store.dispose()
        }

    @Test
    fun successSavesTheNewPinExactlyOnceAndPublishesChanged() =
        runStoreTest { main ->
            val counting = CountingPinStore(pinStore)
            val repository =
                SecurityRepositoryImpl(
                    FakeBiometricAuthenticator(),
                    BiometricPreference(FakeSecureStorage()),
                    FakeDeviceSettingsLauncher(),
                    counting,
                )
            val store =
                ChangePinStoreFactory(
                    DefaultStoreFactory(),
                    session.manager,
                    main,
                    VerifyPinUseCase(repository, io),
                    SavePinUseCase(repository, io),
                ).create()
            store.labels.test {
                store.type("135790")
                advanceUntilIdle()
                store.type("246802")
                store.type("246802")
                advanceUntilIdle()
                assertEquals(ChangePinStore.Label.Changed, awaitItem())
            }
            assertEquals(1, counting.saves)
            assertEquals("246802", pinStore.pin)
            assertEquals(0, store.state.enteredCount)
            store.dispose()
        }

    @Test
    fun saveFailureShowsAnErrorAndStartsOverFromTheNewPin() =
        runStoreTest { main ->
            pinStore.saveError = IllegalStateException("disk full")
            val store = store(main)
            store.type("135790")
            advanceUntilIdle()
            store.type("246802")
            store.type("246802")
            advanceUntilIdle()
            assertNotNull(store.state.error)
            assertEquals(ChangePinStore.Step.New, store.state.step)
            assertEquals("135790", pinStore.pin)
            store.dispose()
        }

    @Test
    fun deleteRemovesTheLastDigit() =
        runStoreTest { main ->
            val store = store(main)
            store.type("12")
            store.accept(ChangePinStore.Intent.DeleteDigit)
            assertEquals(1, store.state.enteredCount)
            store.dispose()
        }
}
