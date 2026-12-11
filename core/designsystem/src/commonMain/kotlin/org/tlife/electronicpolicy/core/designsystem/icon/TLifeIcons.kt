package org.tlife.electronicpolicy.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Stroke icons copied from the design's inline SVGs (24x24, stroke 2, round caps). Tint with Icon(). */
object TLifeIcons {
    val ArrowBack: ImageVector by lazy { strokeIcon("ArrowBack", "M15.5 4.5 8 12l7.5 7.5", strokeWidth = 2.6f) }

    val ShieldCheck: ImageVector by lazy {
        strokeIcon("ShieldCheck", "M12 3 4 6v6c0 4.5 3.4 8.3 8 9 4.6-.7 8-4.5 8-9V6zM9 12l2 2 4-4")
    }

    val Clipboard: ImageVector by lazy {
        strokeIcon(
            "Clipboard",
            "M8 4H7a1 1 0 0 0-1 1v15a1 1 0 0 0 1 1h10a1 1 0 0 0 1-1V5a1 1 0 0 0-1-1h-1M9 3h6v3H9zM9 12h6M9 16h4",
        )
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell", "M6 9a6 6 0 0 1 12 0c0 6 2 7 2 7H4s2-1 2-7M10 20a2 2 0 0 0 4 0")
    }

    val Info: ImageVector by lazy {
        strokeIcon("Info", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M12 11v5M12 8h.01")
    }

    val Phone: ImageVector by lazy {
        strokeIcon(
            "Phone",
            "M8 2h8a2 2 0 0 1 2 2v16a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-16a2 2 0 0 1 2 -2z",
            "M11 18h2",
        )
    }

    val FaceScan: ImageVector by lazy { strokeIcon("FaceScan", FACE_SCAN_PATH) }

    /** Same glyph with the design's thinner stroke, for the large 64dp illustration. */
    val FaceScanThin: ImageVector by lazy { strokeIcon("FaceScanThin", FACE_SCAN_PATH, strokeWidth = 1.6f) }

    val Bolt: ImageVector by lazy { strokeIcon("Bolt", "M13 2 4 14h7l-1 8 9-12h-7z") }

    val Shield: ImageVector by lazy { strokeIcon("Shield", "M12 3 4 6v6c0 4.5 3.4 8.3 8 9 4.6-.7 8-4.5 8-9V6z") }

    val Check: ImageVector by lazy { strokeIcon("Check", "M4.5 12.5 9.5 17.5 19.5 6.5", strokeWidth = 3f) }

    val Backspace: ImageVector by lazy {
        strokeIcon("Backspace", "M9 5h11a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H9l-6-7zM12 10l4 4M16 10l-4 4")
    }

    val Lock: ImageVector by lazy {
        strokeIcon(
            "Lock",
            "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z",
            "M8 11V8a4 4 0 0 1 8 0v3",
        )
    }

    val Fingerprint: ImageVector by lazy {
        strokeIcon(
            "Fingerprint",
            "M5.2 8.5a8 8 0 0 1 13.6 0",
            "M6.5 13a5.5 5.5 0 0 1 11 0c0 2.6-.6 5-1.7 7",
            "M9.2 20c.9-1.8 1.3-4 1.3-7a1.5 1.5 0 0 1 3 0c0 2.8-.4 5.4-1.4 7.8",
            "M4 15.5c.4-.9.5-1.6.5-2.5M19.6 15.6c.2-.9.4-1.7.4-2.6",
        )
    }

    val Globe: ImageVector by lazy {
        strokeIcon(
            "Globe",
            "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0",
            "M3.5 12h17M12 3c2.5 2.5 3.8 5.5 3.8 9s-1.3 6.5-3.8 9c-2.5-2.5-3.8-5.5-3.8-9S9.5 5.5 12 3z",
        )
    }

    val Hospital: ImageVector by lazy {
        strokeIcon("Hospital", "M5 3h14a1 1 0 0 1 1 1v17h-5.5v-4h-5v4H4V4a1 1 0 0 1 1-1z", "M12 7v5M9.5 9.5h5")
    }

    val Cart: ImageVector by lazy {
        strokeIcon("Cart", "M3 4h2.5l1 3.5L8 15h9.5l2-8H6.5", "M9 19.5h.01M17 19.5h.01")
    }

    private const val FACE_SCAN_PATH =
        "M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3" +
            "M9 10v1M15 10v1M12 10v3h-1M9.5 15.5a3.5 3.5 0 0 0 5 0"

    private fun strokeIcon(name: String, vararg paths: String, strokeWidth: Float = 2f): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                paths.forEach { data ->
                    addPath(
                        pathData = addPathNodes(data),
                        fill = null,
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = strokeWidth,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }.build()
}
