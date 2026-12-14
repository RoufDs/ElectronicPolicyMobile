package org.tlife.electronicpolicy.feature.claim.di

import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.claim.data.local.ClaimDraftLocalDataSource
import org.tlife.electronicpolicy.feature.claim.data.local.SqlClaimDraftLocalDataSource
import org.tlife.electronicpolicy.feature.claim.data.remote.ClaimApi
import org.tlife.electronicpolicy.feature.claim.data.remote.mock.ClaimMockRoutes
import org.tlife.electronicpolicy.feature.claim.data.repository.ClaimRepositoryImpl
import org.tlife.electronicpolicy.feature.claim.domain.repository.ClaimRepository
import org.tlife.electronicpolicy.feature.claim.domain.usecase.DeleteClaimDraftUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimCatalogUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimDetailUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimDraftUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimHistoryPageUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimablePoliciesUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.PickAttachmentUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.RemoveAttachmentUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.RequestClaimOtpUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SaveClaimDraftUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SendMoreDocumentsUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SubmitClaimUseCase
import org.tlife.electronicpolicy.feature.claim.presentation.ClaimComponentFactory
import org.tlife.electronicpolicy.feature.claim.presentation.DefaultClaimComponentFactory
import org.tlife.electronicpolicy.feature.claim.presentation.common.ClaimReceiptHolder
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ClaimDetailStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.done.ClaimDoneStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.history.ClaimHistoryStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.select.ClaimSelectStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardUseCases
import kotlin.time.Clock

val claimModule: Module =
    module {
        single { ClaimApi(client = get()) }
        single<ClaimDraftLocalDataSource> {
            SqlClaimDraftLocalDataSource(
                db = get(),
                io = get<DispatcherProvider>().io,
            )
        }
        single<ClaimRepository> {
            ClaimRepositoryImpl(
                api = get(),
                uploader = get(),
                drafts = get(),
                attachments = get(),
                unitOfWork = get(),
                session = get(),
                clock = Clock.System,
            )
        }
        // Only used when AppConfig.useMockBackend.
        single { ClaimMockRoutes(messages = get()) } bind MockRoute::class

        // Attachments are the customer's private documents: they go with the rest of the user data on logout.
        single<UserDataCleaner>(named("claim-attachments")) {
            val store = get<AttachmentStore>()
            UserDataCleaner { store.clearAll() }
        }
        single { ClaimReceiptHolder() }

        factory { GetClaimablePoliciesUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetClaimCatalogUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetClaimDraftUseCase(get(), get<DispatcherProvider>().io) }
        factory { SaveClaimDraftUseCase(get(), get<DispatcherProvider>().io) }
        factory { DeleteClaimDraftUseCase(get(), get<DispatcherProvider>().io) }
        factory { PickAttachmentUseCase(get(), get<DispatcherProvider>().main) }
        factory { RemoveAttachmentUseCase(get(), get<DispatcherProvider>().io) }
        factory { RequestClaimOtpUseCase(get(), get<DispatcherProvider>().io) }
        factory { SubmitClaimUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetClaimHistoryPageUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetClaimDetailUseCase(get(), get<DispatcherProvider>().io) }
        factory { SendMoreDocumentsUseCase(get(), get<DispatcherProvider>().io) }

        factory<ClaimComponentFactory> {
            val main = get<DispatcherProvider>().main
            DefaultClaimComponentFactory(
                select = ClaimSelectStoreFactory(get(), get(), main, get(), get()),
                wizard =
                    ClaimWizardStoreFactory(
                        storeFactory = get(),
                        session = get(),
                        mainContext = main,
                        clock = Clock.System,
                        useCases =
                            ClaimWizardUseCases(
                                getCatalog = get(),
                                getPolicies = get(),
                                getDraft = get(),
                                saveDraft = get(),
                                deleteDraft = get(),
                                pickAttachment = get(),
                                removeAttachment = get(),
                                requestOtp = get(),
                                submitClaim = get(),
                            ),
                        receipts = get(),
                    ),
                done = ClaimDoneStoreFactory(get(), get(), main, get(), get()),
                history = ClaimHistoryStoreFactory(get(), get(), main, get()),
                detail = ClaimDetailStoreFactory(get(), get(), main, get(), get(), get(), get()),
            )
        }
    }
