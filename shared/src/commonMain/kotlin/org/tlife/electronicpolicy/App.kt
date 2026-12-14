package org.tlife.electronicpolicy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.plus
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.designsystem.component.PushBanner
import org.tlife.electronicpolicy.core.designsystem.component.PushMessage
import org.tlife.electronicpolicy.core.designsystem.component.ToastHost
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.push_time_now
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.ui.BiometricSetupContent
import org.tlife.electronicpolicy.feature.auth.presentation.login.ui.LoginContent
import org.tlife.electronicpolicy.feature.auth.presentation.otp.ui.OtpContent
import org.tlife.electronicpolicy.feature.auth.presentation.pin.ui.PinSetupContent
import org.tlife.electronicpolicy.feature.auth.presentation.register.ui.RegisterContent
import org.tlife.electronicpolicy.feature.auth.presentation.registerdone.ui.RegisterDoneContent
import org.tlife.electronicpolicy.feature.auth.presentation.splash.SplashContent
import org.tlife.electronicpolicy.feature.auth.presentation.welcome.ui.WelcomeContent
import org.tlife.electronicpolicy.feature.change.presentation.address.ui.ChangeAddressContent
import org.tlife.electronicpolicy.feature.change.presentation.done.ui.ChangeDoneContent
import org.tlife.electronicpolicy.feature.change.presentation.history.ui.ChangeHistoryContent
import org.tlife.electronicpolicy.feature.change.presentation.select.ui.ChangeSelectContent
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ui.ClaimDetailContent
import org.tlife.electronicpolicy.feature.claim.presentation.done.ui.ClaimDoneContent
import org.tlife.electronicpolicy.feature.claim.presentation.history.ui.ClaimHistoryContent
import org.tlife.electronicpolicy.feature.claim.presentation.select.ui.ClaimSelectContent
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ui.ClaimWizardContent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ui.ConsentContent
import org.tlife.electronicpolicy.feature.consent.presentation.terms.ui.TermsContent
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ui.ContactContent
import org.tlife.electronicpolicy.feature.home.presentation.hub.ui.HistoryHubContent
import org.tlife.electronicpolicy.feature.payment.presentation.history.ui.PayHistoryContent
import org.tlife.electronicpolicy.feature.payment.presentation.list.ui.PayListContent
import org.tlife.electronicpolicy.feature.payment.presentation.qr.ui.PayQrContent
import org.tlife.electronicpolicy.feature.policy.presentation.card.ui.PolicyCardContent
import org.tlife.electronicpolicy.feature.policy.presentation.info.ui.PolicyInfoContent
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.ui.CancelAccountContent
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ui.ChangePinContent
import org.tlife.electronicpolicy.feature.settings.presentation.settings.ui.SettingsContent
import org.tlife.electronicpolicy.main.ui.MainScreen
import org.tlife.electronicpolicy.root.RootComponent
import org.tlife.electronicpolicy.root.ui.ComingSoonDialog

@Composable
@Suppress("CyclomaticComplexMethod") // one branch per screen of the stack
fun App(root: RootComponent) {
    TLifeTheme {
        Box(Modifier.fillMaxSize()) {
            Children(
                stack = root.stack,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(TLifeTheme.colors.background),
                animation = stackAnimation(fade() + slide()),
            ) { child ->
                when (val instance = child.instance) {
                    RootComponent.Child.Splash -> {
                        SplashContent()
                    }

                    is RootComponent.Child.RegisterDone -> {
                        RegisterDoneContent(instance.component)
                    }

                    is RootComponent.Child.Login -> {
                        LoginContent(instance.component)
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

                    is RootComponent.Child.Main -> {
                        MainScreen(instance.component)
                    }

                    is RootComponent.Child.PolicyCard -> {
                        PolicyCardContent(instance.component)
                    }

                    is RootComponent.Child.PolicyInfo -> {
                        PolicyInfoContent(instance.component)
                    }

                    is RootComponent.Child.Contact -> {
                        ContactContent(instance.component)
                    }

                    is RootComponent.Child.Settings -> {
                        SettingsContent(instance.component)
                    }

                    is RootComponent.Child.ChangePin -> {
                        ChangePinContent(instance.component)
                    }

                    is RootComponent.Child.CancelAccount -> {
                        CancelAccountContent(instance.component)
                    }

                    is RootComponent.Child.Terms -> {
                        TermsContent(instance.component)
                    }

                    is RootComponent.Child.ChangeSelect -> {
                        ChangeSelectContent(instance.component)
                    }

                    is RootComponent.Child.ChangeAddress -> {
                        ChangeAddressContent(instance.component)
                    }

                    is RootComponent.Child.ChangeDone -> {
                        ChangeDoneContent(instance.component)
                    }

                    is RootComponent.Child.ChangeHistory -> {
                        ChangeHistoryContent(instance.component)
                    }

                    is RootComponent.Child.PayList -> {
                        PayListContent(instance.component)
                    }

                    is RootComponent.Child.PayQr -> {
                        PayQrContent(instance.component)
                    }

                    is RootComponent.Child.PayHistory -> {
                        PayHistoryContent(instance.component)
                    }

                    is RootComponent.Child.HistoryHub -> {
                        HistoryHubContent(instance.component)
                    }

                    is RootComponent.Child.ClaimSelect -> {
                        ClaimSelectContent(instance.component)
                    }

                    is RootComponent.Child.ClaimWizard -> {
                        ClaimWizardContent(instance.component)
                    }

                    is RootComponent.Child.ClaimDone -> {
                        ClaimDoneContent(instance.component)
                    }

                    is RootComponent.Child.ClaimHistory -> {
                        ClaimHistoryContent(instance.component)
                    }

                    is RootComponent.Child.ClaimDetail -> {
                        ClaimDetailContent(instance.component)
                    }
                }
            }
            ComingSoonDialog(root)
            MessageOverlays(root.messages)
        }
    }
}

@Composable
private fun MessageOverlays(messages: AppMessages) {
    var toast by remember { mutableStateOf<String?>(null) }
    var push by remember { mutableStateOf<PushMessage?>(null) }
    val now = stringResource(Res.string.push_time_now)
    LaunchedEffect(messages) { messages.toasts.collect { toast = it } }
    LaunchedEffect(messages, now) {
        messages.pushes.collect {
            push =
                PushMessage(title = it.title, body = it.body, timeLabel = now, imageUrl = it.imageUrl)
        }
    }
    ToastHost(message = toast, onDismiss = { toast = null })
    PushBanner(message = push, onDismiss = { push = null })
}
