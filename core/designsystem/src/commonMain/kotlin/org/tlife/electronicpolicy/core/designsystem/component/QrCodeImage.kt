package org.tlife.electronicpolicy.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import qrcode.QRCode
import qrcode.raw.ErrorCorrectionLevel

/** Quiet zone around the code, in modules (the QR spec asks for 4). */
private const val QUIET_ZONE_MODULES = 4

/**
 * Draws [payload] as a QR code (error correction M, white quiet zone, black modules: scanners need real black on
 * white, so these two are the only fixed colours in the design system). [description] is read by screen readers.
 */
@Composable
fun QrCodeImage(
    payload: String,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
) {
    val matrix = remember(payload) { QRCode(payload, errorCorrectionLevel = ErrorCorrectionLevel.MEDIUM).rawData }
    Canvas(modifier = modifier.size(size).semantics { contentDescription = description }) {
        drawRect(Color.White)
        val modules = matrix.size + 2 * QUIET_ZONE_MODULES
        val cell = this.size.minDimension / modules
        matrix.forEachIndexed { row, cols ->
            cols.forEachIndexed { col, square ->
                if (square.dark) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((col + QUIET_ZONE_MODULES) * cell, (row + QUIET_ZONE_MODULES) * cell),
                        size = Size(cell + 0.5f, cell + 0.5f),
                    )
                }
            }
        }
    }
}
