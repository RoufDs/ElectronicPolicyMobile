package org.tlife.electronicpolicy.core.designsystem

import androidx.compose.ui.graphics.Color
import org.tlife.electronicpolicy.core.designsystem.theme.DarkTLifeColors
import org.tlife.electronicpolicy.core.designsystem.theme.LightTLifeColors
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

class ContrastTest {
    private fun channel(v: Float): Double {
        val c = v.toDouble()
        return if (c <= LINEAR_CUTOFF) c / LINEAR_DIVISOR else ((c + OFFSET) / GAMMA_DIVISOR).pow(GAMMA)
    }

    private fun luminance(c: Color): Double =
        RED * channel(c.red) + GREEN * channel(c.green) + BLUE * channel(c.blue)

    private fun ratio(
        a: Color,
        b: Color,
    ): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    @Test
    fun bodyTextTokensPassAa() {
        listOf(LightTLifeColors, DarkTLifeColors).forEach { c ->
            val pairs =
                listOf(
                    "text/background" to ratio(c.text, c.background),
                    "text/surface" to ratio(c.text, c.surface),
                    "textSecondary/background" to ratio(c.textSecondary, c.background),
                    "textSecondary/surface" to ratio(c.textSecondary, c.surface),
                    "textMuted/surface" to ratio(c.textMuted, c.surface),
                    "bad/surface" to ratio(c.bad, c.surface),
                    "bad/errBackground" to ratio(c.bad, c.errBackground),
                    "warn/warnBackground" to ratio(c.warn, c.warnBackground),
                    "success/successBackground" to ratio(c.success, c.successBackground),
                    "info/infoBackground" to ratio(c.info, c.infoBackground),
                )
            pairs.forEach { (name, value) -> assertTrue(value >= AA, "dark=${c.isDark} $name = $value") }
        }
    }

    /**
     * Accepted exception (product owner, 2026-12-11): V6 puts white text on the brand orange. This test does not
     * enforce AA there; it only guards against the orange drifting lighter than the demo's
     * (about 2.5:1 at the top stop).
     */
    @Test
    fun v6OrangeStaysNoLighterThanTheDemo() {
        val c = LightTLifeColors
        listOf(c.heroStart, c.heroMid, c.heroEnd, c.buttonStart, c.buttonMid, c.buttonEnd).forEach {
            assertTrue(ratio(it, c.onHero) >= V6_ORANGE_FLOOR, "orange $it")
        }
    }

    private companion object {
        const val AA = 4.5
        const val V6_ORANGE_FLOOR = 2.4
        const val LINEAR_CUTOFF = 0.03928
        const val LINEAR_DIVISOR = 12.92
        const val OFFSET = 0.055
        const val GAMMA_DIVISOR = 1.055
        const val GAMMA = 2.4
        const val RED = 0.2126
        const val GREEN = 0.7152
        const val BLUE = 0.0722
    }
}
