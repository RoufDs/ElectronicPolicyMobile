package org.tlife.electronicpolicy.feature.change.presentation.address

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentFileUi
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeAttachment
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetAddressCatalogUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetCurrentAddressUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.PickAttachmentUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.RemoveAttachmentUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.SubmitAddressChangeUseCase
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressField
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressValidator
import org.tlife.electronicpolicy.feature.change.domain.validation.MAX_DOCUMENTS
import org.tlife.electronicpolicy.feature.change.presentation.common.formatFileSize
import kotlin.coroutines.CoroutineContext

/** Every use case the form needs, so the factory's constructor stays readable. */
internal class ChangeAddressUseCases(
    val getCurrent: GetCurrentAddressUseCase,
    val getCatalog: GetAddressCatalogUseCase,
    val pickAttachment: PickAttachmentUseCase,
    val removeAttachment: RemoveAttachmentUseCase,
    val submit: SubmitAddressChangeUseCase,
)

internal class ChangeAddressStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val useCases: ChangeAddressUseCases,
) {
    /** [policyId] null = the request covers all policies. */
    fun create(policyId: String?): ChangeAddressStore =
        object :
            ChangeAddressStore,
            Store<ChangeAddressStore.Intent, ChangeAddressStore.State, ChangeAddressStore.Label> by storeFactory.create(
                name = "ChangeAddressStore",
                initialState = ChangeAddressStore.State(form = AddressForm(policyId)),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = { ExecutorImpl(policyId) },
                reducer = ChangeAddressReducer,
            ) {}

    @Suppress("TooManyFunctions") // one function per form action
    private inner class ExecutorImpl(private val policyId: String?) :
        BaseExecutor<
            ChangeAddressStore.Intent,
            Unit,
            ChangeAddressStore.State,
            ChangeAddressMsg,
            ChangeAddressStore.Label,
        >(session, mainContext) {
        // Files picked in this session: dropped on exit unless the request was sent.
        private val picked = mutableSetOf<String>()

        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ChangeAddressStore.Intent) {
            when (intent) {
                ChangeAddressStore.Intent.Retry -> {
                    load()
                }

                ChangeAddressStore.Intent.Back -> {
                    leave()
                }

                is ChangeAddressStore.Intent.Edit -> {
                    commit(
                        state().form.edit(intent.edit, state().catalog),
                        intent.edit.clears(),
                    )
                }

                is ChangeAddressStore.Intent.Pick -> {
                    pick(intent.source)
                }

                is ChangeAddressStore.Intent.RemoveFile -> {
                    removeFile(intent.id)
                }

                ChangeAddressStore.Intent.Submit -> {
                    submit()
                }

                ChangeAddressStore.Intent.DismissNotice -> {
                    dispatch(ChangeAddressMsg.Notice(null))
                }
            }
        }

        private fun load() {
            dispatch(ChangeAddressMsg.Loading)
            scope.launch {
                val (current, catalog) =
                    coroutineScope {
                        val currentJob = async { useCases.getCurrent(policyId) }
                        val catalogJob = async { useCases.getCatalog(Unit) }
                        currentJob.await() to catalogJob.await()
                    }
                when {
                    current is AppResult.Failure -> {
                        fail(current.error)
                    }

                    catalog is AppResult.Failure -> {
                        fail(catalog.error)
                    }

                    current is AppResult.Success && catalog is AppResult.Success -> {
                        // A retry keeps what was typed (and the files picked) before the failure.
                        dispatch(ChangeAddressMsg.Loaded(state().form, current.data, catalog.data))
                    }
                }
            }
        }

        private fun fail(error: AppError) {
            if (!handleUnauthorized(error)) dispatch(ChangeAddressMsg.Failed(error.toErrorUi()))
        }

        private fun leave() {
            val current = state()
            if (current.submitting) return // a request being sent cannot be taken back
            scope.launch {
                picked.forEach { useCases.removeAttachment(it) }
                picked.clear()
                publish(ChangeAddressStore.Label.Leave)
            }
        }

        private fun commit(form: AddressForm, clears: Set<AddressField>) {
            dispatch(ChangeAddressMsg.Form(form, form.documents.map { it.toUi() }, clears))
        }

        private fun pick(source: PickSource) {
            val state = state()
            if (state.picking || state.form.documents.size >= MAX_DOCUMENTS) return
            launchResult(
                onStart = { dispatch(ChangeAddressMsg.Picking(true)) },
                onError = {
                    dispatch(ChangeAddressMsg.Picking(false))
                    dispatch(ChangeAddressMsg.Notice(it.toErrorUi()))
                },
                block = { useCases.pickAttachment(source) },
            ) { file ->
                dispatch(ChangeAddressMsg.Picking(false))
                if (file != null) {
                    picked += file.id
                    val form = state().form
                    commit(
                        form.copy(documents = form.documents + file),
                        setOf(AddressField.Document),
                    )
                }
            }
        }

        private fun removeFile(id: String) {
            val form = state().form
            picked -= id
            scope.launch { useCases.removeAttachment(id) }
            commit(form.copy(documents = form.documents.filterNot { it.id == id }), emptySet())
        }

        private fun submit() {
            val state = state()
            if (state.submitting || state.picking) return
            val errors = AddressValidator.validate(state.form)
            if (errors.isNotEmpty()) return dispatch(ChangeAddressMsg.Errors(errors))
            launchResult(
                onStart = { dispatch(ChangeAddressMsg.Submitting(true)) },
                onError = {
                    dispatch(ChangeAddressMsg.Submitting(false))
                    dispatch(ChangeAddressMsg.Notice(it.toErrorUi()))
                },
                block = { useCases.submit(state.form) },
            ) { request ->
                picked.clear() // the repository deleted the sent files
                dispatch(ChangeAddressMsg.Submitting(false))
                publish(ChangeAddressStore.Label.Submitted(request.refNo))
            }
        }
    }
}

private fun ChangeAttachment.toUi() =
    AttachmentFileUi(id, name, formatFileSize(sizeBytes))
