package org.tlife.electronicpolicy.feature.settings.presentation.settings.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.settings_biometric_need_body
import org.tlife.electronicpolicy.core.resources.settings_biometric_need_title
import org.tlife.electronicpolicy.core.resources.settings_biometric_open_settings
import org.tlife.electronicpolicy.core.resources.settings_logout
import org.tlife.electronicpolicy.core.resources.settings_logout_body
import org.tlife.electronicpolicy.core.resources.settings_logout_title
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsStore

/** Nothing is enrolled on the device: offers to open its biometric settings. */
@Composable
internal fun BiometricSettingsDialog(onIntent: (SettingsStore.Intent) -> Unit) {
    val colors = TLifeTheme.colors
    CenterModal(onDismiss = { onIntent(SettingsStore.Intent.DismissBiometricDialog) }) {
        ModalTitle(stringResource(Res.string.settings_biometric_need_title))
        Text(
            text = stringResource(Res.string.settings_biometric_need_body),
            style = TLifeTheme.typography.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = TLifeSpacing.lg),
        )
        PrimaryButton(
            text = stringResource(Res.string.settings_biometric_open_settings),
            onClick = { onIntent(SettingsStore.Intent.ConfirmOpenBiometricSettings) },
        )
        Spacer(Modifier.height(TLifeSpacing.sm))
        OutlinedPillButton(
            text = stringResource(Res.string.action_cancel),
            onClick = { onIntent(SettingsStore.Intent.DismissBiometricDialog) },
        )
    }
}

@Composable
internal fun LogoutDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = TLifeTheme.colors
    CenterModal(onDismiss = onDismiss) {
        ModalTitle(stringResource(Res.string.settings_logout_title))
        Text(
            text = stringResource(Res.string.settings_logout_body),
            style = TLifeTheme.typography.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = TLifeSpacing.lg),
        )
        PrimaryButton(text = stringResource(Res.string.settings_logout), onClick = onConfirm)
        Spacer(Modifier.height(TLifeSpacing.sm))
        OutlinedPillButton(text = stringResource(Res.string.action_cancel), onClick = onDismiss)
    }
}
