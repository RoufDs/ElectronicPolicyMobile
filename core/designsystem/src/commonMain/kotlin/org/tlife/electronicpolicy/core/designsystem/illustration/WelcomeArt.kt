@file:Suppress("MagicNumber", "LongMethod", "TooManyFunctions", "MaxLineLength")

package org.tlife.electronicpolicy.core.designsystem.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme

// Generated from the V6.0 demo's inline welcome SVGs (viewBox 300x224). Do not hand-edit coordinates: re-run the
// generator against the demo instead.

private const val VIEW_W = 300f
private const val VIEW_H = 224f
private const val SHADOW_DY = 6f
private const val SHADOW_ALPHA = 0.14f
private val SHADOW_COLOR = Color(0xFF7A2E00)

/** The decorative bubbles and sparkles behind every illustration. */
@Composable
fun PolicyPhoneArt(modifier: Modifier = Modifier) =
    WelcomeArt(modifier) {
        background()
        policyPhone()
    }

/** Document + shield + "5 steps" claim illustration. */
@Composable
fun ClaimArt(modifier: Modifier = Modifier) =
    WelcomeArt(modifier) {
        background()
        claim()
    }

/** QR code phone with a coin stack and a lock: "pay by QR". */
@Composable
fun QrPayArt(modifier: Modifier = Modifier) =
    WelcomeArt(modifier) {
        background()
        qrPay()
    }

@Composable
private fun WelcomeArt(modifier: Modifier, draw: ArtPainter.() -> Unit) {
    val measurer = rememberTextMeasurer()
    val style = TLifeTheme.typography.label
    Canvas(modifier = modifier.fillMaxWidth().aspectRatio(VIEW_W / VIEW_H)) {
        val k = size.width / VIEW_W
        ArtPainter(this, measurer, style, k).draw()
    }
}

private class ArtPainter(
    val scope: DrawScope,
    val measurer: TextMeasurer,
    val style: TextStyle,
    val k: Float,
) : Density by scope {
    var shadow = false

    /** Draws [block] twice: a soft offset shadow (the demo's feDropShadow, without blur) then the real shapes. */
    fun lifted(rotate: Triple<Float, Float, Float>? = null, block: () -> Unit) {
        scope.withTransform({
            if (rotate != null) rotate(rotate.first, Offset(rotate.second * k, rotate.third * k))
        }) {
            shadow = true
            block()
            shadow = false
            block()
        }
    }

    private fun tint(c: Long, a: Float): Color =
        if (shadow) SHADOW_COLOR.copy(alpha = SHADOW_ALPHA) else Color(c).copy(alpha = a)

    private fun dy() = if (shadow) SHADOW_DY * k else 0f

    fun rect(x: Float, y: Float, w: Float, h: Float, rx: Float, c: Long, a: Float) =
        scope.drawRoundRect(tint(c, a), Offset(x * k, y * k + dy()), Size(w * k, h * k), CornerRadius(rx * k))

    fun circle(cx: Float, cy: Float, r: Float, c: Long, a: Float) =
        scope.drawCircle(tint(c, a), r * k, Offset(cx * k, cy * k + dy()))

    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Long, a: Float) =
        scope.drawOval(tint(c, a), Offset((cx - rx) * k, (cy - ry) * k + dy()), Size(rx * 2 * k, ry * 2 * k))

    fun path(d: String, fill: Long?, stroke: Long?, sw: Float, a: Float) {
        val p = PathParser().parsePathString(d).toPath()
        scope.withTransform({
            translate(0f, dy())
            scale(k, k, Offset.Zero)
        }) {
            if (fill != null) drawPath(p, tint(fill, a))
            if (stroke != null && !shadow) {
                drawPath(p, tint(stroke, a), style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }

    fun label(text: String, x: Float, y: Float, size: Float, c: Long, centered: Boolean, bold: Boolean) {
        if (shadow) return
        val result =
            measurer.measure(
                text,
                style.copy(
                    fontSize = (size * k).toSp(),
                    color = Color(c),
                    fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Medium,
                ),
            )
        val left = x * k - if (centered) result.size.width / 2f else 0f
        scope.drawText(result, topLeft = Offset(left, y * k - result.firstBaseline))
    }

    fun background() {
        circle(150f, 112f, 100f, 0xFFFFFFFF, 0.10f)
        circle(150f, 112f, 70f, 0xFFFFFFFF, 0.08f)
        path("M40 40l2.5 7 7 2.5-7 2.5-2.5 7-2.5-7-7-2.5 7-2.5z", 0xFFFFFFFF, null, 0f, 0.8f)
        path("M262 168l2 5 5 2-5 2-2 5-2-5-5-2 5-2z", 0xFFFFFFFF, null, 0f, 0.7f)
    }

    fun policyPhone() {
        lifted {
            rect(102.0f, 14.0f, 96.0f, 196.0f, 20.0f, 0xFF1E1E1E, 1f)
            rect(108.0f, 22.0f, 84.0f, 180.0f, 15.0f, 0xFFFFF4EC, 1f)
            rect(134.0f, 26.0f, 32.0f, 7.0f, 3.5f, 0xFF1E1E1E, 1f)
            rect(115.0f, 44.0f, 70.0f, 48.0f, 9.0f, 0xFFFFFFFF, 1f)
            rect(115.0f, 44.0f, 5.0f, 48.0f, 2.5f, 0xFFEE7125, 1f)
            rect(126.0f, 52.0f, 26.0f, 5.0f, 2.5f, 0xFFEE7125, 1f)
            rect(126.0f, 62.0f, 50.0f, 6.0f, 3.0f, 0xFF2B2B2B, 1f)
            rect(126.0f, 73.0f, 36.0f, 4.0f, 2.0f, 0xFFC8C8C8, 1f)
            rect(126.0f, 81.0f, 44.0f, 4.0f, 2.0f, 0xFFC8C8C8, 1f)
            rect(115.0f, 100.0f, 20.0f, 20.0f, 6.0f, 0xFFFDE1CC, 1f)
            rect(140.0f, 100.0f, 20.0f, 20.0f, 6.0f, 0xFFFDE1CC, 1f)
            rect(165.0f, 100.0f, 20.0f, 20.0f, 6.0f, 0xFFFDE1CC, 1f)
            circle(125.0f, 110.0f, 4.0f, 0xFFEE7125, 1f)
            circle(150.0f, 110.0f, 4.0f, 0xFFEE7125, 1f)
            circle(175.0f, 110.0f, 4.0f, 0xFFEE7125, 1f)
            rect(115.0f, 128.0f, 70.0f, 40.0f, 9.0f, 0xFFFFFFFF, 1f)
            rect(115.0f, 128.0f, 5.0f, 40.0f, 2.5f, 0xFFF59A57, 1f)
            rect(126.0f, 137.0f, 44.0f, 5.0f, 2.5f, 0xFF2B2B2B, 1f)
            rect(126.0f, 148.0f, 30.0f, 4.0f, 2.0f, 0xFFC8C8C8, 1f)
        }
        lifted {
            rect(30.0f, 66.0f, 86.0f, 42.0f, 13.0f, 0xFFFFFFFF, 1f)
            circle(50.0f, 87.0f, 10.0f, 0xFFEE7125, 1f)
            path("M45.5 87l3.2 3.2 6-6.4", null, 0xFFFFFFFF, 2.6f, 1f)
            rect(66.0f, 80.0f, 40.0f, 5.0f, 2.5f, 0xFF2B2B2B, 1f)
            rect(66.0f, 90.0f, 28.0f, 4.0f, 2.0f, 0xFFC8C8C8, 1f)
        }
        lifted {
            rect(186.0f, 132.0f, 88.0f, 42.0f, 13.0f, 0xFFFFFFFF, 1f)
            circle(206.0f, 153.0f, 10.0f, 0xFF1E1E1E, 1f)
            path(
                "M206 146.5a4.5 4.5 0 0 0-4.5 4.5v3.2l-1.6 1.8h12.2l-1.6-1.8V151a4.5 4.5 0 0 0-4.5-4.5zm-1.6 11.2a1.6 1.6 0 0 0 3.2 0z",
                0xFFEE7125,
                null,
                0.0f,
                1f,
            )
            rect(222.0f, 146.0f, 42.0f, 5.0f, 2.5f, 0xFF2B2B2B, 1f)
            rect(222.0f, 156.0f, 30.0f, 4.0f, 2.0f, 0xFFC8C8C8, 1f)
        }
    }

    fun claim() {
        lifted(rotate = Triple(-9.0f, 104.0f, 116.0f)) {
            rect(58.0f, 44.0f, 92.0f, 120.0f, 12.0f, 0xFFFFF4EC, 1f)
            rect(72.0f, 62.0f, 44.0f, 6.0f, 3.0f, 0xFFEE7125, 1f)
            rect(72.0f, 78.0f, 62.0f, 5.0f, 2.5f, 0xFFC8C8C8, 1f)
            rect(72.0f, 90.0f, 54.0f, 5.0f, 2.5f, 0xFFC8C8C8, 1f)
            rect(72.0f, 102.0f, 60.0f, 5.0f, 2.5f, 0xFFC8C8C8, 1f)
            rect(72.0f, 114.0f, 40.0f, 5.0f, 2.5f, 0xFFC8C8C8, 1f)
            rect(72.0f, 134.0f, 36.0f, 14.0f, 7.0f, 0xFF1E1E1E, 1f)
        }
        lifted {
            path("M180 30l56 20v42c0 37-24 65-56 76-32-11-56-39-56-76V50z", 0xFFFFFFFF, null, 0.0f, 1f)
            path("M180 46l42 15v32c0 28-18 49-42 58-24-9-42-30-42-58V61z", 0xFFFFF0E5, null, 0.0f, 1f)
            rect(173.0f, 70.0f, 14.0f, 46.0f, 4.0f, 0xFFEE7125, 1f)
            rect(157.0f, 86.0f, 46.0f, 14.0f, 4.0f, 0xFFEE7125, 1f)
        }
        lifted {
            rect(196.0f, 160.0f, 84.0f, 32.0f, 16.0f, 0xFF1E1E1E, 1f)
            circle(213.0f, 176.0f, 8.0f, 0xFFEE7125, 1f)
            path("M209.5 176l2.5 2.5 4.6-4.8", null, 0xFFFFFFFF, 2.2f, 1f)
            label("5 ขั้นตอน", 226.0f, 181.0f, 13.0f, 0xFFFFFFFF, false, false)
        }
        lifted {
            circle(62.0f, 182.0f, 20.0f, 0xFFFFFFFF, 1f)
            path("M53 177h4l2-3h6l2 3h4v12H53z", 0xFFEE7125, null, 0.0f, 1f)
            circle(62.0f, 183.0f, 3.6f, 0xFFFFFFFF, 1f)
        }
    }

    fun qrPay() {
        lifted {
            rect(96.0f, 22.0f, 108.0f, 168.0f, 18.0f, 0xFFFFFFFF, 1f)
            rect(96.0f, 22.0f, 108.0f, 22.0f, 11.0f, 0xFFEE7125, 1f)
            rect(96.0f, 33.0f, 108.0f, 11.0f, 0.0f, 0xFFEE7125, 1f)
            rect(128.0f, 29.0f, 44.0f, 7.0f, 3.5f, 0xFFFFFFFF, 0.9f)
            rect(133.0f, 52.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(140.0f, 52.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(154.0f, 59.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(133.0f, 66.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(154.0f, 66.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(119.0f, 73.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(126.0f, 73.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(133.0f, 73.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(161.0f, 73.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(182.0f, 73.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(112.0f, 80.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(119.0f, 80.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(140.0f, 80.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(154.0f, 80.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(161.0f, 80.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(112.0f, 87.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(126.0f, 87.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(161.0f, 87.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(175.0f, 87.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(126.0f, 94.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(154.0f, 94.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(175.0f, 94.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(119.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(126.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(133.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(147.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(154.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(161.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(175.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(182.0f, 101.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(133.0f, 108.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(147.0f, 108.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(168.0f, 108.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(182.0f, 108.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(133.0f, 115.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(140.0f, 115.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(175.0f, 115.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(182.0f, 115.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(147.0f, 122.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(154.0f, 122.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(161.0f, 122.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(175.0f, 122.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(182.0f, 122.0f, 6.0f, 6.0f, 1.2f, 0xFF1E1E1E, 1f)
            rect(112.0f, 52.0f, 19.0f, 19.0f, 4.0f, 0xFF1E1E1E, 1f)
            rect(116.0f, 56.0f, 11.0f, 11.0f, 2.5f, 0xFFFFFFFF, 1f)
            rect(118.5f, 58.5f, 6.0f, 6.0f, 1.5f, 0xFFEE7125, 1f)
            rect(168.0f, 52.0f, 19.0f, 19.0f, 4.0f, 0xFF1E1E1E, 1f)
            rect(172.0f, 56.0f, 11.0f, 11.0f, 2.5f, 0xFFFFFFFF, 1f)
            rect(174.5f, 58.5f, 6.0f, 6.0f, 1.5f, 0xFFEE7125, 1f)
            rect(112.0f, 108.0f, 19.0f, 19.0f, 4.0f, 0xFF1E1E1E, 1f)
            rect(116.0f, 112.0f, 11.0f, 11.0f, 2.5f, 0xFFFFFFFF, 1f)
            rect(118.5f, 114.5f, 6.0f, 6.0f, 1.5f, 0xFFEE7125, 1f)
            rect(142.0f, 82.0f, 16.0f, 16.0f, 4.0f, 0xFFEE7125, 1f)
            rect(112.0f, 140.0f, 76.0f, 6.0f, 3.0f, 0xFF2B2B2B, 1f)
            rect(124.0f, 152.0f, 52.0f, 5.0f, 2.5f, 0xFFC8C8C8, 1f)
            rect(116.0f, 166.0f, 68.0f, 16.0f, 8.0f, 0xFFEE7125, 1f)
        }
        lifted {
            ellipse(58.0f, 176.0f, 26.0f, 8.0f, 0xFFC9561A, 1f)
            rect(32.0f, 160.0f, 52.0f, 16.0f, 0.0f, 0xFFF59A57, 1f)
            ellipse(58.0f, 160.0f, 26.0f, 8.0f, 0xFFFBC08F, 1f)
            ellipse(58.0f, 152.0f, 26.0f, 8.0f, 0xFFC9561A, 1f)
            rect(32.0f, 136.0f, 52.0f, 16.0f, 0.0f, 0xFFF59A57, 1f)
            ellipse(58.0f, 136.0f, 26.0f, 8.0f, 0xFFFFD2AE, 1f)
            label("฿", 58.0f, 141.0f, 13.0f, 0xFFC9561A, true, true)
        }
        lifted {
            circle(240.0f, 70.0f, 24.0f, 0xFF1E1E1E, 1f)
            path(
                "M233 68v-4a7 7 0 1 1 14 0v4h1.5a1.5 1.5 0 0 1 1.5 1.5v10a1.5 1.5 0 0 1-1.5 1.5h-17a1.5 1.5 0 0 1-1.5-1.5v-10a1.5 1.5 0 0 1 1.5-1.5zm3 0h8v-4a4 4 0 1 0-8 0z",
                0xFFEE7125,
                null,
                0.0f,
                1f,
            )
        }
    }
}
