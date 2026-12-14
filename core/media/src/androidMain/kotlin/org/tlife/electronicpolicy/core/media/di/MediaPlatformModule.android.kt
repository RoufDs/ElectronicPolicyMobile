package org.tlife.electronicpolicy.core.media.di

import android.content.Context
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.media.AndroidFilePicker
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.media.FileAttachmentStore
import org.tlife.electronicpolicy.core.media.FilePicker
import java.io.File

internal actual fun mediaPlatformModule(): Module =
    module {
        single {
            FileAttachmentStore(
                directory = File(get<Context>().filesDir, "attachments"),
                io = get<DispatcherProvider>().io,
            )
        } bind AttachmentStore::class
        single {
            AndroidFilePicker(context = get(), files = get(), io = get<DispatcherProvider>().io)
        } bind FilePicker::class
    }
