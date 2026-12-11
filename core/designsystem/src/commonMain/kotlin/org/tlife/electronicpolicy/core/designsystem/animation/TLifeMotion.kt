package org.tlife.electronicpolicy.core.designsystem.animation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable

/** Motion tokens from the V6 demo (`cubic-bezier(.2,.8,.2,1)`, 550ms pager slide, 300ms dot growth). */
object TLifeMotion {
    val emphasized: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    const val PAGER_SLIDE_MS = 550
    const val DOT_MS = 300
    const val FADE_MS = 400
    const val SHAKE_MS = 360
    const val POP_MS = 160
    const val FIELD_FOCUS_MS = 200
    const val MODAL_RISE_MS = 250
    const val PUSH_DROP_MS = 300

    fun <T> slide(reduced: Boolean): FiniteAnimationSpec<T> =
        tween(
            if (reduced) 0 else PAGER_SLIDE_MS,
            easing = emphasized,
        )

    fun <T> dot(reduced: Boolean): FiniteAnimationSpec<T> = tween(if (reduced) 0 else DOT_MS)

    fun <T> fade(reduced: Boolean): FiniteAnimationSpec<T> = tween(if (reduced) 0 else FADE_MS)

    fun <T> pop(reduced: Boolean): FiniteAnimationSpec<T> = tween(if (reduced) 0 else POP_MS, easing = emphasized)
}

/** True when the user asked the OS to reduce motion (Android animator scale 0 / iOS Reduce Motion). */
@Composable
expect fun rememberReducedMotion(): Boolean
