package org.tlife.electronicpolicy.feature.auth.presentation.biometric.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.FeatureRow
import org.tlife.electronicpolicy.core.designsystem.component.HeroIconCircle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.StatusBarIcons
import org.tlife.electronicpolicy.core.designsystem.component.SuccessBadge
import org.tlife.electronicpolicy.core.designsystem.component.TLifeTopBar
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.biometric_screen_title
import org.tlife.electronicpolicy.core.resources.biometric_settings_body
import org.tlife.electronicpolicy.core.resources.biometric_settings_confirm
import org.tlife.electronicpolicy.core.resources.biometric_settings_title
import org.tlife.electronicpolicy.core.resources.biometric_setup_benefit_fallback
import org.tlife.electronicpolicy.core.resources.biometric_setup_benefit_fast
import org.tlife.electronicpolicy.core.resources.biometric_setup_benefit_private
import org.tlife.electronicpolicy.core.resources.biometric_setup_enable
import org.tlife.electronicpolicy.core.resources.biometric_setup_footnote
import org.tlife.electronicpolicy.core.resources.biometric_setup_later
import org.tlife.electronicpolicy.core.resources.biometric_setup_pin_done
import org.tlife.electronicpolicy.core.resources.biometric_setup_subtitle
import org.tlife.electronicpolicy.core.resources.biometric_setup_title
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStore

// Artboard "05b ถามเปิดสแกนใบหน้า": 120px hero tile with a 64px glyph, 28px above it, 290px text measure.
private const val HERO_TILE = 120
private const val HERO_ICON = 64

@Composable
fun BiometricSetupContent(component: BiometricSetupComponent, modifier: Modifier = Modifier) {
    val state by component.state.collectAsState()
    BiometricSetupScreen(state = state, onIntent = component::onIntent, modifier = modifier)
}

/**
 * Loading = spinner on "เปิดใช้งาน" while the system prompt is requested; "ไว้ทีหลัง" stays usable as the
 * way out if the system never shows or answers the prompt.
 * Error and empty do not show here: by design a cancelled or failed scan goes on to Main with
 * biometrics off, and the screen only opens on devices that have biometrics enrolled.
 */
@Composable
internal fun BiometricSetupScreen(
    state: BiometricSetupStore.State,
    onIntent: (BiometricSetupStore.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    StatusBarIcons(light = colors.isDark)
    if (state.showSettingsDialog) {
        SettingsDialog(
            onConfirm = { onIntent(BiometricSetupStore.Intent.ConfirmOpenSettings) },
            onDismiss = { onIntent(BiometricSetupStore.Intent.DismissSettingsDialog) },
        )
    }
    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        // The offer comes straight after the mandatory PIN: no back.
        TLifeTopBar(title = stringResource(Res.string.biometric_screen_title), onBack = null)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = TLifeSpacing.xl, end = TLifeSpacing.xl, top = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HeroIconCircle(icon = TLifeIcons.Fingerprint, iconSize = 38)
            Text(
                text = stringResource(Res.string.biometric_setup_title),
                style = typography.headlineLarge.copy(fontSize = 19.sp),
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.biometric_setup_subtitle),
                style = typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
        BottomActionBar {
            PrimaryButton(
                text = stringResource(Res.string.biometric_setup_enable),
                onClick = { onIntent(BiometricSetupStore.Intent.Enable) },
                loading = state.isEnabling,
            )
            OutlinedPillButton(
                text = stringResource(Res.string.biometric_setup_later),
                onClick = { onIntent(BiometricSetupStore.Intent.Later) },
            )
        }
    }
}

/** Nothing is enrolled on the device: offer to open its settings (never opens them without asking). */
@Composable
private fun SettingsDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = TLifeTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(Res.string.biometric_settings_title),
                style = TLifeTheme.typography.title,
                color = colors.text,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.biometric_settings_body),
                style = TLifeTheme.typography.body,
                color = colors.textSecondary,
            )
        },
        confirmButton = {
            TextActionButton(
                text = stringResource(Res.string.biometric_settings_confirm),
                onClick = onConfirm,
                color = colors.primary,
            )
        },
        dismissButton = {
            TextActionButton(text = stringResource(Res.string.action_cancel), onClick = onDismiss)
        },
    )
}

@Preview
@Composable
private fun BiometricSetupScreenPreview() {
    TLifeTheme {
        BiometricSetupScreen(state = BiometricSetupStore.State(), onIntent = {})
    }
}

@Preview
@Composable
private fun BiometricSetupScreenEnablingDarkPreview() {
    TLifeTheme(darkTheme = true) {
        BiometricSetupScreen(state = BiometricSetupStore.State(isEnabling = true), onIntent = {})
    }
}
