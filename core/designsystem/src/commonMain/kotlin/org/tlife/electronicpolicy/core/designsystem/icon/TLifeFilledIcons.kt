@file:Suppress("MaxLineLength") // SVG path data

package org.tlife.electronicpolicy.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/**
 * Solid icons of the V6.0 demo (home menu, tab bar, card menu). The demo draws the white "cut" details
 * (the plus on the shield, the clock hands...) as a second white shape; here they are holes in the same
 * path (even-odd fill), so the icon tints correctly on any background. Tint with Icon().
 */
object TLifeFilledIcons {
    val Home: ImageVector by lazy {
        fillIcon("Home", "M12 3 2.5 11.2h2.9V20a1 1 0 0 0 1 1h4.1v-5.5h3V21h4.1a1 1 0 0 0 1-1v-8.8h2.9z")
    }

    val Policy: ImageVector by lazy {
        fillIcon(
            "Policy",
            "M6.5 2h7.7L20 7.8V21a1 1 0 0 1-1 1H6.5a1.5 1.5 0 0 1-1.5-1.5v-17A1.5 1.5 0 0 1 6.5 2z" +
                "M8 11h8v1.8H8zM8 14.8h8v1.8H8zM13.5 3.5V8.5h5z",
        )
    }

    val Claim: ImageVector by lazy {
        fillIcon(
            "Claim",
            "M12 2 4 5v6.2c0 5 3.4 9.4 8 10.8 4.6-1.4 8-5.8 8-10.8V5z" +
                "M10.9 7.5h2.2v3.4h3.4v2.2h-3.4v3.4h-2.2v-3.4H7.5v-2.2h3.4z",
        )
    }

    val Pay: ImageVector by lazy {
        fillIcon(
            "Pay",
            "M4.5 5h13a1 1 0 0 1 1 1v1.5H5.5A1.5 1.5 0 0 0 4 9v.1A2 2 0 0 1 3 7.4V6.5A1.5 1.5 0 0 1 4.5 5z",
            "M4 9h15.5A1.5 1.5 0 0 1 21 10.5v8a1.5 1.5 0 0 1-1.5 1.5h-14A2 2 0 0 1 3.5 18V9.5z" +
                circle(16.5, 14.5, 1.6),
        )
    }

    val Edit: ImageVector by lazy {
        fillIcon(
            "Edit",
            circle(9.5, 7.5, 4),
            "M2 20c0-3.9 3.2-6.5 7.5-6.5 1.5 0 2.9.3 4 .9L11 20z",
            "M18.2 9.8 21.2 12.8 15 19H12v-3z",
        )
    }

    val History: ImageVector by lazy {
        fillIcon("History", circle(12, 12, 10) + "M11 6h2v5.4l3.8 2.2-1 1.7L11 12.6z")
    }

    val Hospital: ImageVector by lazy {
        fillIcon(
            "HospitalFilled",
            "M5 3h14a1 1 0 0 1 1 1v17h-5.5v-4h-5v4H4V4a1 1 0 0 1 1-1z" + "M11 6h2v2.5h2.5v2H13V13h-2v-2.5H8.5v-2H11z",
        )
    }

    val Cart: ImageVector by lazy {
        fillIcon(
            "CartFilled",
            "M2 3.5h3.2l.7 2.5H21l-2.4 8.2a1.5 1.5 0 0 1-1.4 1H8.6a1.5 1.5 0 0 1-1.4-1.1L4.6 5.5H2z",
            circle(9, 19.5, 1.8),
            circle(17, 19.5, 1.8),
        )
    }

    val Phone: ImageVector by lazy {
        fillIcon(
            "PhoneHandset",
            "M6.6 10.8a15.1 15.1 0 0 0 6.6 6.6l2.2-2.2a1 1 0 0 1 1-.25c1.1.37 2.3.57 3.6.57a1 1 0 0 1 1 1V20" +
                "a1 1 0 0 1-1 1A17 17 0 0 1 3 4a1 1 0 0 1 1-1h3.5a1 1 0 0 1 1 1" +
                "c0 1.25.2 2.45.57 3.57a1 1 0 0 1-.25 1z",
        )
    }

    val Gear: ImageVector by lazy {
        fillIcon(
            "Gear",
            "M10.3 2h3.4l.5 2.6c.6.2 1.2.5 1.7.9l2.5-.9 1.7 2.9-2 1.8c.1.6.1 1.3 0 1.9l2 1.8-1.7 2.9-2.5-.9" +
                "c-.5.4-1.1.7-1.7.9l-.5 2.6h-3.4l-.5-2.6c-.6-.2-1.2-.5-1.7-.9l-2.5.9-1.7-2.9 2-1.8a6 6 0 0 1 0-1.9" +
                "l-2-1.8 1.7-2.9 2.5.9c.5-.4 1.1-.7 1.7-.9z" + circle(12, 11, 3),
        )
    }

    val Bell: ImageVector by lazy {
        fillIcon(
            "BellFilled",
            "M12 22a2.5 2.5 0 0 0 2.5-2.5h-5A2.5 2.5 0 0 0 12 22zm7-6v-5a7 7 0 0 0-5.5-6.8V3.5a1.5 1.5 0 0 0-3 0" +
                "v.7A7 7 0 0 0 5 11v5l-2 2v1h18v-1z",
        )
    }

    val Certificate: ImageVector by lazy {
        fillIcon(
            "Certificate",
            "M5.5 2h13A1.5 1.5 0 0 1 20 3.5v13a1.5 1.5 0 0 1-1.5 1.5H16v-2.3a4.5 4.5 0 1 0-8 0V18H5.5" +
                "A1.5 1.5 0 0 1 4 16.5v-13A1.5 1.5 0 0 1 5.5 2zM7.5 5.5h9v1.6h-9z",
            circle(12, 13, 3),
            "M9.5 16.5V22l2.5-1.5 2.5 1.5v-5.5a4 4 0 0 1-5 0z",
        )
    }

    val Download: ImageVector by lazy {
        fillIcon(
            "Download",
            "M10 3h4v7h3.5L12 15.5 6.5 10H10z",
            "M4 17h16v3.5a.5.5 0 0 1-.5.5h-15a.5.5 0 0 1-.5-.5z",
        )
    }

    val Expand: ImageVector by lazy {
        fillIcon(
            "Expand",
            "M4 4h6v2.2H7.8L11 9.4 9.4 11 6.2 7.8V10H4zm16 16h-6v-2.2h2.2L13 14.6l1.6-1.6 3.2 3.2V14H20z",
            "M6.2 13h4.6a1.2 1.2 0 0 1 1.2 1.2v4.6a1.2 1.2 0 0 1-1.2 1.2H6.2" +
                "A1.2 1.2 0 0 1 5 18.8v-4.6A1.2 1.2 0 0 1 6.2 13z",
            "M13.2 4h4.6A1.2 1.2 0 0 1 19 5.2v4.6a1.2 1.2 0 0 1-1.2 1.2h-4.6" +
                "A1.2 1.2 0 0 1 12 9.8V5.2A1.2 1.2 0 0 1 13.2 4z",
        )
    }

    val User: ImageVector by lazy {
        fillIcon("User", circle(12, 7.5, 4.5), "M3.5 21c0-4.4 3.8-7.5 8.5-7.5s8.5 3.1 8.5 7.5z")
    }

    val People: ImageVector by lazy {
        fillIcon(
            "People",
            circle(9, 7.5, 3.8),
            "M2 19.5c0-3.8 3.1-6.3 7-6.3s7 2.5 7 6.3z",
            circle(17, 8.5, 3),
            "M15.6 13.4c.5-.1 1-.2 1.5-.2 3 0 4.9 2 4.9 5.2v1.1h-4.4c0-2.5-.7-4.6-2-6.1z",
        )
    }

    val Document: ImageVector by lazy {
        fillIcon(
            "Document",
            "M6.5 2h7.7L20 7.8V21a1 1 0 0 1-1 1H6.5a1.5 1.5 0 0 1-1.5-1.5v-17A1.5 1.5 0 0 1 6.5 2zM13.5 3.5V8.5h5z",
        )
    }

    val Money: ImageVector by lazy {
        fillIcon(
            "Money",
            "M4 5.5h16a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-9a2 2 0 0 1 2-2z" + circle(12, 12, 3.2),
        )
    }

    val ChevronRight: ImageVector by lazy { strokeLine("ChevronRight", "M9 5l7 7-7 7", 2.4f) }

    val Close: ImageVector by lazy { strokeLine("Close", "M6 6l12 12M18 6 6 18", 2.6f) }

    val Camera: ImageVector by lazy {
        fillIcon(
            "Camera",
            "M9 2L7.17 4H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-3.17L15 2H9" +
                "zm3 15c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5z" +
                circle(12, 12, 3.2),
        )
    }

    val Image: ImageVector by lazy {
        fillIcon(
            "Image",
            "M21 19V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z",
        )
    }

    val Calendar: ImageVector by lazy {
        fillIcon(
            "Calendar",
            "M19 4h-1V2h-2v2H8V2H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 16H5V10h14v10zM7 12h2v2H7zm4 0h2v2h-2zm4 0h2v2h-2zM7 16h2v2H7zm4 0h2v2h-2zm4 0h2v2h-2z",
        )
    }

    val ChevronDown: ImageVector by lazy { strokeLine("ChevronDown", "M5 9l7 7 7-7", 2.4f) }

    val Plus: ImageVector by lazy { strokeLine("Plus", "M12 5v14M5 12h14", 2.6f) }

    private fun circle(cx: Number, cy: Number, r: Number): String {
        val x = cx.toDouble()
        val y = cy.toDouble()
        val d = r.toDouble()
        val diameter = d + d
        return "M${x - d},${y}a$d,$d 0 1,0 $diameter,0a$d,$d 0 1,0 ${-diameter},0z"
    }

    /** Each argument is one filled shape group; holes inside a group use the even-odd rule. */
    private fun fillIcon(name: String, vararg groups: String): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                val shift = if (name == "Gear") GEAR_SHIFT_Y else 0f
                group(translationY = shift) {
                    groups.forEach { data ->
                        addPath(
                            pathData = addPathNodes(data),
                            pathFillType = PathFillType.EvenOdd,
                            fill = SolidColor(Color.Black),
                            fillAlpha =
                                if (name == "Expand" &&
                                    (data.startsWith("M6.2") || data.startsWith("M13.2"))
                                ) {
                                    SOFT_ALPHA
                                } else {
                                    1f
                                },
                        )
                    }
                }
            }.build()

    private fun strokeLine(name: String, path: String, width: Float): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                addPath(
                    pathData = addPathNodes(path),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }.build()

    private const val GEAR_SHIFT_Y = 1.2f
    private const val SOFT_ALPHA = 0.45f
}
