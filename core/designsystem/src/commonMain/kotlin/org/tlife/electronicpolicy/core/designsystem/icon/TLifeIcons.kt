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
    val ArrowBack: ImageVector by lazy { strokeIcon("ArrowBack", "M15 6l-6 6l6 6") }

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

    val Check: ImageVector by lazy { strokeIcon("Check", "m5 12 5 5 9-10", strokeWidth = 2.4f) }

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
