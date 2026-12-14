package org.tlife.electronicpolicy.feature.contact.presentation.contact.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Solid 24dp icons local to this screen (the design system has Phone only). Tint with Icon(). */
internal object ContactIcons {
    val Mail: ImageVector by lazy {
        fill(
            "ContactMail",
            "M20 4H4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 4-8 5-8-5V6l8 5 8-5z",
        )
    }

    val Chat: ImageVector by lazy {
        fill(
            "ContactChat",
            "M20 2H4a2 2 0 0 0-2 2v18l4-4h14a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2zM7 9h10v2H7zm0-3h10v2H7zm0 6h7v2H7z",
        )
    }

    val Shield: ImageVector by lazy {
        fill("ContactShield", "M12 1 3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5zm1 15h-2v-2h2zm0-4h-2V7h2z")
    }

    private fun fill(name: String, path: String): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).addPath(
                pathData = addPathNodes(path),
                pathFillType = PathFillType.EvenOdd,
                fill = SolidColor(Color.Black),
            ).build()
}
