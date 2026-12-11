package org.tlife.electronicpolicy.feature.auth.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.component.IndeterminateSlideBar
import org.tlife.electronicpolicy.core.designsystem.component.RingsBackground
import org.tlife.electronicpolicy.core.designsystem.component.StatusBarIcons
import org.tlife.electronicpolicy.core.designsystem.component.splashBrush
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.app_logo_description
import org.tlife.electronicpolicy.core.resources.logo_white
import org.tlife.electronicpolicy.core.resources.splash_checking
import org.tlife.electronicpolicy.core.resources.splash_checking_description

private const val LOGO_START_SCALE = 0.8f
private const val CAPTION_ALPHA = 0.9f

/**
 * V6 splash: hero gradient, breathing rings, the logo fading in, and a sliding bar while the launch state
 * is read from secure storage. Static (no Store): the root decides when to leave it.
 */
@Composable
fun SplashContent(modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val reduced = rememberReducedMotion()
    val enter = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (!reduced) enter.animateTo(1f, tween(TLifeMotion.FADE_MS, easing = TLifeMotion.emphasized))
    }
    StatusBarIcons(light = true)
    Box(modifier = modifier.fillMaxSize().background(splashBrush())) {
        RingsBackground(modifier = Modifier.fillMaxSize()) {
            val description = stringResource(Res.string.app_logo_description)
            Image(
                painter = painterResource(Res.drawable.logo_white),
                contentDescription = description,
                modifier =
                    Modifier
                        .width(240.dp)
                        .alpha(enter.value)
                        .scale(LOGO_START_SCALE + (1f - LOGO_START_SCALE) * enter.value),
            )
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = TLifeSpacing.xl, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TLifeSpacing.md),
        ) {
            IndeterminateSlideBar(description = stringResource(Res.string.splash_checking_description))
            Text(
                text = stringResource(Res.string.splash_checking),
                style = TLifeTheme.typography.label,
                color = colors.onHero.copy(alpha = CAPTION_ALPHA),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview
@Composable
private fun SplashPreview() {
    TLifeTheme { SplashContent() }
}
