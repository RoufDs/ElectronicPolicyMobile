package org.tlife.electronicpolicy.feature.auth.presentation.biometric

import org.jetbrains.compose.resources.getString
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.biometric_prompt_subtitle
import org.tlife.electronicpolicy.core.resources.biometric_prompt_title
import org.tlife.electronicpolicy.feature.auth.domain.model.BiometricPromptContent

/** Localized texts for the system biometric prompt (resources in production, fixed texts in tests). */
internal fun interface BiometricPromptProvider {
    suspend fun prompt(): BiometricPromptContent
}

internal object ResourceBiometricPromptProvider : BiometricPromptProvider {
    override suspend fun prompt(): BiometricPromptContent =
        BiometricPromptContent(
            title = getString(Res.string.biometric_prompt_title),
            subtitle = getString(Res.string.biometric_prompt_subtitle),
            cancel = getString(Res.string.action_cancel),
        )
}
