package org.tlife.electronicpolicy.core.media.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.media.FilePicker
import org.tlife.electronicpolicy.core.media.IosAttachmentStore
import org.tlife.electronicpolicy.core.media.IosFilePicker

internal actual fun mediaPlatformModule(): Module =
    module {
        single { IosAttachmentStore(io = get<DispatcherProvider>().io) } bind AttachmentStore::class
        single { IosFilePicker(store = get(), io = get<DispatcherProvider>().io) } bind FilePicker::class
    }
