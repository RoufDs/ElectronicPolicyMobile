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
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.FeatureRow
import org.tlife.electronicpolicy.core.designsystem.component.IconTile
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.StatusBarIcons
import org.tlife.electronicpolicy.core.designsystem.component.SuccessBadge
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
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
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = TLifeSpacing.xl, end = TLifeSpacing.xl, top = 40.dp, bottom = TLifeSpacing.xxl),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SuccessBadge(text = stringResource(Res.string.biometric_setup_pin_done))
            IconTile(
                icon = TLifeIcons.FaceScanThin,
                size = HERO_TILE,
                shape = TLifeTheme.shapes.heroTile,
                iconSize = HERO_ICON,
                modifier = Modifier.padding(top = 28.dp),
            )
            Text(
                text = stringResource(Res.string.biometric_setup_title),
                style = typography.headlineLarge,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .padding(top = TLifeSpacing.lg)
                        .semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.biometric_setup_subtitle),
                style = typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 290.dp),
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FeatureRow(icon = TLifeIcons.Bolt, text = stringResource(Res.string.biometric_setup_benefit_fast))
                FeatureRow(icon = TLifeIcons.Shield, text = stringResource(Res.string.biometric_setup_benefit_private))
                FeatureRow(icon = TLifeIcons.Lock, text = stringResource(Res.string.biometric_setup_benefit_fallback))
            }
        }
        Column(
            modifier = Modifier.padding(top = TLifeSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm),
        ) {
            PrimaryButton(
                text = stringResource(Res.string.biometric_setup_enable),
                onClick = { onIntent(BiometricSetupStore.Intent.Enable) },
                loading = state.isEnabling,
            )
            TextActionButton(
                text = stringResource(Res.string.biometric_setup_later),
                onClick = { onIntent(BiometricSetupStore.Intent.Later) },
                modifier = Modifier.fillMaxWidth(),
                fontWeight = FontWeight.Normal,
            )
            Text(
                text = stringResource(Res.string.biometric_setup_footnote),
                style = typography.label,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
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
