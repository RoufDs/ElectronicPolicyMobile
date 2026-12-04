package org.tlife.electronicpolicy.feature.auth.presentation.welcome.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.AppLogo
import org.tlife.electronicpolicy.core.designsystem.component.FeatureRow
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.StatusBarIcons
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.app_logo_description
import org.tlife.electronicpolicy.core.resources.app_logo_mark
import org.tlife.electronicpolicy.core.resources.welcome_contact
import org.tlife.electronicpolicy.core.resources.welcome_feature_claims
import org.tlife.electronicpolicy.core.resources.welcome_feature_notifications
import org.tlife.electronicpolicy.core.resources.welcome_feature_policies
import org.tlife.electronicpolicy.core.resources.welcome_start
import org.tlife.electronicpolicy.core.resources.welcome_subtitle
import org.tlife.electronicpolicy.core.resources.welcome_title
import org.tlife.electronicpolicy.feature.auth.presentation.welcome.WelcomeComponent

@Composable
fun WelcomeContent(component: WelcomeComponent, modifier: Modifier = Modifier) {
    WelcomeScreen(onStart = component::onStart, onContact = component::onContact, modifier = modifier)
}

/** Static screen: no loading / empty / error states apply (nothing asynchronous happens here). */
@Composable
internal fun WelcomeScreen(
    onStart: () -> Unit,
    onContact: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TLifeTheme.colors
    StatusBarIcons(light = colors.isDark)
    val typography = TLifeTheme.typography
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
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            AppLogo(
                mark = stringResource(Res.string.app_logo_mark),
                description = stringResource(Res.string.app_logo_description),
            )
            Text(
                text = stringResource(Res.string.welcome_title),
                style = typography.display,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .padding(top = TLifeSpacing.sm)
                        .semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.welcome_subtitle),
                style = typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp),
            )
            Column(
                modifier =
                    Modifier
                        .padding(top = 28.dp)
                        .widthIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FeatureRow(icon = TLifeIcons.ShieldCheck, text = stringResource(Res.string.welcome_feature_policies))
                FeatureRow(icon = TLifeIcons.Clipboard, text = stringResource(Res.string.welcome_feature_claims))
                FeatureRow(icon = TLifeIcons.Bell, text = stringResource(Res.string.welcome_feature_notifications))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
            PrimaryButton(text = stringResource(Res.string.welcome_start), onClick = onStart)
            TextActionButton(
                text = stringResource(Res.string.welcome_contact),
                onClick = onContact,
                modifier = Modifier.fillMaxWidth(),
                fontWeight = FontWeight.Normal,
            )
        }
    }
}

@Preview
@Composable
private fun WelcomeScreenPreview() {
    TLifeTheme { WelcomeScreen(onStart = {}, onContact = {}) }
}
