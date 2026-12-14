package org.tlife.electronicpolicy.feature.auth.presentation.welcome.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.component.BottomSheetSurface
import org.tlife.electronicpolicy.core.designsystem.component.CenterModal
import org.tlife.electronicpolicy.core.designsystem.component.HeroHeader
import org.tlife.electronicpolicy.core.designsystem.component.ModalTitle
import org.tlife.electronicpolicy.core.designsystem.component.OutlinedPillButton
import org.tlife.electronicpolicy.core.designsystem.component.PagerDots
import org.tlife.electronicpolicy.core.designsystem.component.PrimaryButton
import org.tlife.electronicpolicy.core.designsystem.component.SegmentedControl
import org.tlife.electronicpolicy.core.designsystem.component.TextActionButton
import org.tlife.electronicpolicy.core.designsystem.illustration.ClaimArt
import org.tlife.electronicpolicy.core.designsystem.illustration.PolicyPhoneArt
import org.tlife.electronicpolicy.core.designsystem.illustration.QrPayArt
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.action_cancel
import org.tlife.electronicpolicy.core.resources.app_logo_description
import org.tlife.electronicpolicy.core.resources.logo_white
import org.tlife.electronicpolicy.core.resources.welcome_contact
import org.tlife.electronicpolicy.core.resources.welcome_footer
import org.tlife.electronicpolicy.core.resources.welcome_login
import org.tlife.electronicpolicy.core.resources.welcome_login_first
import org.tlife.electronicpolicy.core.resources.welcome_pager_description
import org.tlife.electronicpolicy.core.resources.welcome_register
import org.tlife.electronicpolicy.core.resources.welcome_register_again
import org.tlife.electronicpolicy.core.resources.welcome_register_again_body
import org.tlife.electronicpolicy.core.resources.welcome_register_again_title
import org.tlife.electronicpolicy.core.resources.welcome_slide1_subtitle
import org.tlife.electronicpolicy.core.resources.welcome_slide1_title
import org.tlife.electronicpolicy.core.resources.welcome_slide2_subtitle
import org.tlife.electronicpolicy.core.resources.welcome_slide2_title
import org.tlife.electronicpolicy.core.resources.welcome_slide3_subtitle
import org.tlife.electronicpolicy.core.resources.welcome_slide3_title
import org.tlife.electronicpolicy.core.resources.welcome_version
import org.tlife.electronicpolicy.feature.auth.presentation.welcome.WelcomeComponent

private const val AUTO_ADVANCE_MS = 4500L

/** Room under the pager dots, so the banner ends clear of the sheet instead of being covered by it. */
private const val BANNER_BOTTOM_PADDING_DP = 36

// Virtual pager so autoplay keeps sliding forward (slide 3 -> slide 1) instead of rewinding.
private const val VIRTUAL_PAGE_COUNT = Int.MAX_VALUE

private class Slide(
    val art: @Composable (Modifier) -> Unit,
    val title: StringResource,
    val subtitle: StringResource,
)

private val slides =
    listOf(
        Slide({ PolicyPhoneArt(it) }, Res.string.welcome_slide1_title, Res.string.welcome_slide1_subtitle),
        Slide({ ClaimArt(it) }, Res.string.welcome_slide2_title, Res.string.welcome_slide2_subtitle),
        Slide({ QrPayArt(it) }, Res.string.welcome_slide3_title, Res.string.welcome_slide3_subtitle),
    )

/** Middle of the virtual range, aligned so it maps to slide 0. */
private val START_PAGE = (VIRTUAL_PAGE_COUNT / 2).let { it - it % slides.size }

@Composable
fun WelcomeContent(component: WelcomeComponent, modifier: Modifier = Modifier) {
    val notRegistered = stringResource(Res.string.welcome_login_first)
    val registered by component.registered.collectAsState()
    val language by component.language.collectAsState()
    WelcomeScreen(
        onStart = component::onStart,
        onContact = component::onContact,
        onLogin = { component.onLogin(notRegistered) },
        modifier = modifier,
        registered = registered,
        onRegisterAgain = component::onRegisterAgain,
        versionName = component.versionName,
        language = language,
        onLanguage = component::onLanguage,
    )
}

/**
 * V6 welcome: logo on the orange hero, a three-slide illustrated carousel (auto-advances forward in a loop
 * every 4.5 s until the user swipes or taps a dot, then stays put; no motion when the OS asks to reduce it)
 * and a white sheet below the hero with the entry actions. Static: no loading / empty / error.
 */
@Composable
internal fun WelcomeScreen(
    onStart: () -> Unit,
    onContact: () -> Unit,
    modifier: Modifier = Modifier,
    onLogin: () -> Unit = {},
    registered: Boolean = false,
    onRegisterAgain: () -> Unit = {},
    versionName: String = "",
    language: AppLanguage = AppLanguage.Thai,
    onLanguage: (AppLanguage) -> Unit = {},
) {
    var confirmRegisterAgain by remember { mutableStateOf(false) }
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = START_PAGE, pageCount = { VIRTUAL_PAGE_COUNT })
    val currentSlide = pagerState.currentPage % slides.size
    val dragged by pagerState.interactionSource.collectIsDraggedAsState()
    // As in the demo: once the user takes over (swipe or dot tap) autoplay never resumes.
    var userControlled by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) { if (dragged) userControlled = true }
    // Keyed only on the control flags: keying on currentPage would cancel the running scroll mid-slide.
    LaunchedEffect(userControlled, reduced) {
        if (userControlled || reduced) return@LaunchedEffect
        while (true) {
            delay(AUTO_ADVANCE_MS)
            pagerState.animateScrollToPage(
                page = pagerState.settledPage + 1,
                animationSpec = TLifeMotion.slide(reduced = false),
            )
        }
    }
    val pageDescription =
        stringResource(Res.string.welcome_pager_description, currentSlide + 1, slides.size)
    if (confirmRegisterAgain) {
        RegisterAgainDialog(
            onConfirm = {
                confirmRegisterAgain = false
                onRegisterAgain()
            },
            onDismiss = { confirmRegisterAgain = false },
        )
    }
    Column(modifier = modifier.fillMaxSize().background(colors.surface)) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HeroHeader(modifier = Modifier.heightIn(min = 440.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(Res.drawable.logo_white),
                        contentDescription = stringResource(Res.string.app_logo_description),
                        modifier = Modifier.height(46.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    SegmentedControl(
                        labels = AppLanguage.entries.map { it.code.uppercase() },
                        selectedIndex = AppLanguage.entries.indexOf(language),
                        onSelect = { onLanguage(AppLanguage.entries[it]) },
                        onGlass = true,
                        modifier = Modifier.width(104.dp),
                    )
                }
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                    val slide = slides[page % slides.size]
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        slide.art(Modifier.fillMaxWidth().heightIn(max = 224.dp))
                        // Every page reserves the tallest slide's text so the pager (and the sheet below it)
                        // keeps one height while sliding, whatever the language, width or font scale.
                        Box {
                            slides.forEach { s ->
                                val hidden = Modifier.alpha(0f).clearAndSetSemantics { }
                                SlideText(slide = s, modifier = if (s === slide) Modifier else hidden)
                            }
                        }
                    }
                }
                PagerDots(
                    count = slides.size,
                    selected = currentSlide,
                    description = pageDescription,
                    onSelect = { index ->
                        userControlled = true
                        scope.launch {
                            pagerState.animateScrollToPage(
                                pagerState.currentPage - currentSlide + index,
                                animationSpec = TLifeMotion.slide(reduced),
                            )
                        }
                    },
                    modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = BANNER_BOTTOM_PADDING_DP.dp),
                )
            }
            BottomSheetSurface {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = TLifeSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (registered) {
                        PrimaryButton(text = stringResource(Res.string.welcome_login), onClick = onLogin)
                        OutlinedPillButton(
                            text = stringResource(Res.string.welcome_register_again),
                            onClick = { confirmRegisterAgain = true },
                        )
                    } else {
                        PrimaryButton(text = stringResource(Res.string.welcome_register), onClick = onStart)
                        OutlinedPillButton(text = stringResource(Res.string.welcome_login), onClick = onLogin)
                    }
                    TextActionButton(
                        text = stringResource(Res.string.welcome_contact),
                        onClick = onContact,
                        modifier = Modifier.fillMaxWidth(),
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = footerText(versionName),
                        style = typography.caption,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    )
                }
            }
        }
    }
}

private const val SUBTITLE_ALPHA = 0.95f

@Composable
private fun SlideText(slide: Slide, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val typography = TLifeTheme.typography
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(slide.title),
            style = typography.display.copy(fontSize = 29.sp, lineHeight = 36.sp),
            color = colors.onHero,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(slide.subtitle),
            style = typography.bodyLarge.copy(fontSize = 14.5.sp),
            color = colors.onHero.copy(alpha = SUBTITLE_ALPHA),
            modifier = Modifier.widthIn(max = 300.dp),
        )
    }
}

@Composable
private fun footerText(versionName: String): String {
    val company = stringResource(Res.string.welcome_footer)
    return if (versionName.isBlank()) {
        company
    } else {
        "$company • ${stringResource(
            Res.string.welcome_version,
            versionName,
        )}"
    }
}

@Composable
private fun RegisterAgainDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    CenterModal(onDismiss = onDismiss) {
        ModalTitle(stringResource(Res.string.welcome_register_again_title))
        Text(
            text = stringResource(Res.string.welcome_register_again_body),
            style = TLifeTheme.typography.body,
            color = TLifeTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = TLifeSpacing.lg),
        )
        PrimaryButton(text = stringResource(Res.string.welcome_register_again), onClick = onConfirm)
        Spacer(Modifier.height(TLifeSpacing.sm))
        OutlinedPillButton(text = stringResource(Res.string.action_cancel), onClick = onDismiss)
    }
}

@Preview
@Composable
private fun WelcomeScreenPreview() {
    TLifeTheme { WelcomeScreen(onStart = {}, onContact = {}) }
}
