package org.tlife.electronicpolicy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import org.tlife.electronicpolicy.core.designsystem.component.FullScreenLoading
import org.tlife.electronicpolicy.core.designsystem.component.StatusBarIcons
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.ui.BiometricSetupContent
import org.tlife.electronicpolicy.feature.auth.presentation.otp.ui.OtpContent
import org.tlife.electronicpolicy.feature.auth.presentation.pin.ui.PinSetupContent
import org.tlife.electronicpolicy.feature.auth.presentation.register.ui.RegisterContent
import org.tlife.electronicpolicy.feature.auth.presentation.welcome.ui.WelcomeContent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ui.ConsentContent
import org.tlife.electronicpolicy.root.RootComponent
import org.tlife.electronicpolicy.root.ui.PlaceholderScreen

@Composable
fun App(root: RootComponent) {
    TLifeTheme {
        Children(
            stack = root.stack,
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(TLifeTheme.colors.background),
            animation = stackAnimation(slide()),
        ) { child ->
            when (val instance = child.instance) {
                RootComponent.Child.Splash -> {
                    StatusBarIcons(light = TLifeTheme.colors.isDark)
                    Box(Modifier.fillMaxSize().background(TLifeTheme.colors.background)) {
                        FullScreenLoading()
                    }
                }

                is RootComponent.Child.Welcome -> {
                    WelcomeContent(instance.component)
                }

                is RootComponent.Child.Consent -> {
                    ConsentContent(instance.component)
                }

                is RootComponent.Child.Register -> {
                    RegisterContent(instance.component)
                }

                is RootComponent.Child.Otp -> {
                    OtpContent(instance.component)
                }

                is RootComponent.Child.PinSetup -> {
                    PinSetupContent(instance.component)
                }

                is RootComponent.Child.BiometricSetup -> {
                    BiometricSetupContent(instance.component)
                }

                is RootComponent.Child.Placeholder -> {
                    PlaceholderScreen(instance)
                }
            }
        }
    }
}
