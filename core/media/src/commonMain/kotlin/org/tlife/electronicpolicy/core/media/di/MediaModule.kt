package org.tlife.electronicpolicy.core.media.di

import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds the platform's `FilePicker` and `AttachmentStore`. */
val mediaModule: Module =
    module {
        includes(mediaPlatformModule())
    }

internal expect fun mediaPlatformModule(): Module
