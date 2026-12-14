package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.tlife.electronicpolicy.core.designsystem.animation.TLifeMotion
import org.tlife.electronicpolicy.core.designsystem.animation.rememberReducedMotion
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.logo_color

private const val SCRIM_ALPHA = 0.45f
private const val TOAST_VISIBLE_MS = 2600L
private const val PUSH_VISIBLE_MS = 4500L
private const val RISE_OFFSET_DP = 12
private const val PUSH_OFFSET_DP = 30
private const val PUSH_ALPHA = 0.97f

/**
 * V6 centre modal: 45% black scrim, white card (radius 24, padding 26x18) rising 12dp while it fades in over 250ms.
 * Tapping the scrim calls [onDismiss]; pass null for a modal that must be answered (e.g. the PIN lockout).
 */
@Composable
fun CenterModal(
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TLifeTheme.colors
    val reduced = rememberReducedMotion()
    var shown by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { shown = true }
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties =
            DialogProperties(
                dismissOnBackPress = onDismiss != null,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
            ),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = SCRIM_ALPHA))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = onDismiss != null,
                    ) { onDismiss?.invoke() }
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = shown,
                enter =
                    fadeIn(tween(if (reduced) 0 else TLifeMotion.MODAL_RISE_MS)) +
                        slideInVertically(tween(if (reduced) 0 else TLifeMotion.MODAL_RISE_MS)) { RISE_OFFSET_DP },
            ) {
                Column(
                    modifier =
                        modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            // Swallow taps on the card so they do not reach the scrim.
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .background(colors.surface, TLifeTheme.shapes.modal)
                            .padding(horizontal = 18.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
            }
        }
    }
}

/** Title (17sp) for a [CenterModal]. */
@Composable
fun ModalTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = TLifeTheme.typography.title.copy(fontSize = 17.sp),
        color = TLifeTheme.colors.text,
        modifier = modifier.padding(bottom = 8.dp),
    )
}

/**
 * V6 toast: dark pill near the bottom (96dp up), rises 12dp over 250ms, dismisses itself after 2.6s.
 * Place it in the root so it sits above every screen.
 */
@Composable
fun ToastHost(message: String?, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val currentDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(message) {
        if (message != null) {
            delay(TOAST_VISIBLE_MS)
            currentDismiss()
        }
    }
    Box(
        modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter =
                fadeIn(tween(if (reduced) 0 else TLifeMotion.MODAL_RISE_MS)) +
                    slideInVertically(tween(if (reduced) 0 else TLifeMotion.MODAL_RISE_MS)) { RISE_OFFSET_DP },
            exit = fadeOut(tween(if (reduced) 0 else TLifeMotion.MODAL_RISE_MS)),
        ) {
            Text(
                text = message.orEmpty(),
                style = TLifeTheme.typography.label.copy(fontSize = 13.5.sp),
                color = Color.White,
                modifier =
                    Modifier
                        .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(16.dp))
                        .background(Color(0xFF1E1E1E), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** Content of a simulated SMS push shown by [PushBanner]. */
data class PushMessage(val title: String, val body: String, val timeLabel: String, val imageUrl: String? = null)

/**
 * V6 simulated SMS push: white card at the top (10dp margins, radius 18) with the colour logo in a 36dp tile,
 * drops 30dp over 300ms, dismisses after 4.5s or on tap. Demo and mock-backend builds only.
 */
@Composable
fun PushBanner(message: PushMessage?, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TLifeTheme.colors
    val reduced = rememberReducedMotion()
    val currentDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(message) {
        if (message != null) {
            delay(PUSH_VISIBLE_MS)
            currentDismiss()
        }
    }
    Box(
        modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter =
                fadeIn(tween(if (reduced) 0 else TLifeMotion.PUSH_DROP_MS)) +
                    slideInVertically(tween(if (reduced) 0 else TLifeMotion.PUSH_DROP_MS)) { -PUSH_OFFSET_DP },
            exit = fadeOut(tween(if (reduced) 0 else TLifeMotion.PUSH_DROP_MS)),
        ) {
            val shape = RoundedCornerShape(18.dp)
            Row(
                modifier =
                    Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .shadow(8.dp, shape)
                        .background(Color.White.copy(alpha = PUSH_ALPHA), shape)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.White)
                            .border(1.dp, colors.line, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(Res.drawable.logo_color),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message?.title.orEmpty(),
                        style = TLifeTheme.typography.label.copy(fontSize = 13.sp),
                        color = Color(0xFF1E1E1E),
                    )
                    Text(
                        text = message?.body.orEmpty(),
                        style = TLifeTheme.typography.caption.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                        color = Color(0xFF1E1E1E),
                    )
                }
                message?.imageUrl?.let { url ->
                    NetworkImage(
                        url = url,
                        contentDescription = null,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(width = 58.dp, height = 36.dp),
                        iconSize = 18.dp,
                    )
                }
                Text(
                    text = message?.timeLabel.orEmpty(),
                    style = TLifeTheme.typography.caption.copy(fontSize = 11.sp),
                    color = Color(0xFF8A8A8A),
                )
            }
        }
    }
}
