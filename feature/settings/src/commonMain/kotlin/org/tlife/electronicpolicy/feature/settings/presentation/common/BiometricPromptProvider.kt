package org.tlife.electronicpolicy.feature.settings.presentation.common

import org.jetbrains.compose.resources.getString
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.biometric_prompt_subtitle
import org.tlife.electronicpolicy.core.resources.biometric_prompt_title
import org.tlife.electronicpolicy.core.security.biometric.BiometricPromptText

/** Localized texts for the system biometric prompt (resources in production, fixed texts in tests). */
internal fun interface BiometricPromptProvider {
    suspend fun prompt(): BiometricPromptText
}

internal object ResourceBiometricPromptProvider : BiometricPromptProvider {
    override suspend fun prompt(): BiometricPromptText =
        BiometricPromptText(
            title = getString(Res.string.biometric_prompt_title),
            subtitle = getString(Res.string.biometric_prompt_subtitle),
            cancel = getString(Res.string.action_cancel),
        )
}
