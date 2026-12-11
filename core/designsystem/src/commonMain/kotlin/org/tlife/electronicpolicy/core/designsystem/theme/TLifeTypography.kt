package org.tlife.electronicpolicy.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.kanit_light
import org.tlife.electronicpolicy.core.resources.kanit_medium
import org.tlife.electronicpolicy.core.resources.kanit_regular
import org.tlife.electronicpolicy.core.resources.kanit_semibold

/** V6 uses Kanit only: Light (300) for body text, Medium (500) for labels and buttons, SemiBold (600) for titles. */
@Immutable
data class TLifeTypography(
    val logo: TextStyle,
    /** Big header title (no back button) and the Welcome slide title. */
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
        Font(Res.font.kanit_light, FontWeight.Light),
        Font(Res.font.kanit_regular, FontWeight.Normal),
        Font(Res.font.kanit_medium, FontWeight.Medium),
        Font(Res.font.kanit_semibold, FontWeight.SemiBold),
    )

@Composable
internal fun tlifeTypography(): TLifeTypography {
    val kanit = kanitFamily()
    return TLifeTypography(
        logo = style(kanit, FontWeight.SemiBold, size = 44, lineHeight = 52),
        display = style(kanit, FontWeight.SemiBold, size = 26, lineHeight = 32),
        headlineLarge = style(kanit, FontWeight.Medium, size = 24, lineHeight = 32),
        headline = style(kanit, FontWeight.Medium, size = 19, lineHeight = 28),
        title = style(kanit, FontWeight.SemiBold, size = 18, lineHeight = 26),
        titleSmall = style(kanit, FontWeight.Medium, size = 16, lineHeight = 24),
        button = style(kanit, FontWeight.Medium, size = 16, lineHeight = 22),
        bodyLarge = style(kanit, FontWeight.Light, size = 15, lineHeight = 23),
        body = style(kanit, FontWeight.Light, size = 14, lineHeight = 21),
        label = style(kanit, FontWeight.Medium, size = 13, lineHeight = 20),
        caption = style(kanit, FontWeight.Light, size = 12, lineHeight = 18),
        input = style(kanit, FontWeight.Light, size = 15, lineHeight = 22),
        code = style(kanit, FontWeight.Medium, size = 22, lineHeight = 28),
        keypad = style(kanit, FontWeight.Medium, size = 25, lineHeight = 30),
    )
}

private fun style(family: FontFamily, weight: FontWeight, size: Int, lineHeight: Int): TextStyle =
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)
