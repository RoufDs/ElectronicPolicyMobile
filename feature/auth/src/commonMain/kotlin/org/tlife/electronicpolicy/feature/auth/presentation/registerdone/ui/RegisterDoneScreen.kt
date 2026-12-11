package org.tlife.electronicpolicy.feature.auth.presentation.registerdone.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.component.BottomActionBar
import org.tlife.electronicpolicy.core.designsystem.component.HeroIconCircle
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.StatusBarIcons
import org.tlife.electronicpolicy.core.designsystem.icon.TLifeIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.regdone_body
import org.tlife.electronicpolicy.core.resources.regdone_continue
import org.tlife.electronicpolicy.core.resources.regdone_title
import org.tlife.electronicpolicy.feature.auth.presentation.registerdone.RegisterDoneComponent

private const val BADGE_START_SCALE = 0.6f

@Composable
fun RegisterDoneContent(component: RegisterDoneComponent, modifier: Modifier = Modifier) {
    RegisterDoneScreen(onContinue = component::onContinue, modifier = modifier)
}

/** Static screen: nothing asynchronous happens here, so loading / empty / error do not apply. */
@Composable
internal fun RegisterDoneScreen(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val reduced = rememberReducedMotion()
    val pop = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (!reduced) pop.animateTo(1f, tween(TLifeMotion.PAGER_SLIDE_MS, easing = TLifeMotion.emphasized))
    }
    StatusBarIcons(light = colors.isDark)
    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = TLifeSpacing.xl, end = TLifeSpacing.xl, top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HeroIconCircle(
                icon = TLifeIcons.Check,
                iconSize = 36,
                modifier = Modifier.scale(BADGE_START_SCALE + (1f - BADGE_START_SCALE) * pop.value),
            )
            Text(
                text = stringResource(Res.string.regdone_title),
                style = typography.headlineLarge,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.regdone_body),
                style = typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
        BottomActionBar {
            PrimaryButton(text = stringResource(Res.string.regdone_continue), onClick = onContinue)
        }
    }
}

@Preview
@Composable
private fun RegisterDonePreview() {
    TLifeTheme { RegisterDoneScreen(onContinue = {}) }
}
