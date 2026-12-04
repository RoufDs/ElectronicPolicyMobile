package org.tlife.electronicpolicy.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.kanit_medium
import org.tlife.electronicpolicy.core.resources.kanit_regular
import org.tlife.electronicpolicy.core.resources.kanit_semibold
import org.tlife.electronicpolicy.core.resources.sarabun_medium
import org.tlife.electronicpolicy.core.resources.sarabun_regular
import org.tlife.electronicpolicy.core.resources.sarabun_semibold

/** Kanit for headings, buttons and digits; Sarabun for body text. */
@Immutable
data class TLifeTypography(
    val logo: TextStyle,
    val display: TextStyle,
    val headlineLarge: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val titleSmall: TextStyle,
    val button: TextStyle,
    val bodyLarge: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val input: TextStyle,
    val code: TextStyle,
    val keypad: TextStyle,
)

@Composable
internal fun kanitFamily(): FontFamily =
    FontFamily(
        Font(Res.font.kanit_regular, FontWeight.Normal),
        Font(Res.font.kanit_medium, FontWeight.Medium),
        Font(Res.font.kanit_semibold, FontWeight.SemiBold),
    )

@Composable
internal fun sarabunFamily(): FontFamily =
    FontFamily(
        Font(Res.font.sarabun_regular, FontWeight.Normal),
        Font(Res.font.sarabun_medium, FontWeight.Medium),
        Font(Res.font.sarabun_semibold, FontWeight.SemiBold),
    )

@Composable
internal fun tlifeTypography(): TLifeTypography {
    val kanit = kanitFamily()
    val sarabun = sarabunFamily()
    return TLifeTypography(
        logo = style(kanit, FontWeight.SemiBold, size = 44, lineHeight = 52),
        display = style(kanit, FontWeight.SemiBold, size = 26, lineHeight = 35),
        headlineLarge = style(kanit, FontWeight.Medium, size = 24, lineHeight = 32),
        headline = style(kanit, FontWeight.Medium, size = 21, lineHeight = 30),
        title = style(kanit, FontWeight.Medium, size = 18, lineHeight = 26),
        titleSmall = style(kanit, FontWeight.Medium, size = 16, lineHeight = 24),
        button = style(kanit, FontWeight.Medium, size = 16, lineHeight = 22),
        bodyLarge = style(sarabun, FontWeight.Normal, size = 15, lineHeight = 24),
        body = style(sarabun, FontWeight.Normal, size = 14, lineHeight = 22),
        label = style(sarabun, FontWeight.Normal, size = 13, lineHeight = 20),
        caption = style(sarabun, FontWeight.Normal, size = 12, lineHeight = 18),
        input = style(sarabun, FontWeight.Normal, size = 16, lineHeight = 24),
        code = style(kanit, FontWeight.SemiBold, size = 24, lineHeight = 30),
        keypad = style(kanit, FontWeight.Medium, size = 26, lineHeight = 32),
    )
}

private fun style(family: FontFamily, weight: FontWeight, size: Int, lineHeight: Int): TextStyle =
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)
