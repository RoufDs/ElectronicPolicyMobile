package org.tlife.electronicpolicy.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Radii from the V6 design: card 16 · policy card 20 · input 14 · header 26 · sheet 28 · modal 24 · pill buttons. */
@Immutable
data class TLifeShapes(
    val card: RoundedCornerShape = RoundedCornerShape(16.dp),
    val policyCard: RoundedCornerShape = RoundedCornerShape(20.dp),
    val input: RoundedCornerShape = RoundedCornerShape(14.dp),
    val iconTile: RoundedCornerShape = RoundedCornerShape(12.dp),
    val logo: RoundedCornerShape = RoundedCornerShape(28.dp),
    /** Large illustration tile (05b face / fingerprint offer). */
    val heroTile: RoundedCornerShape = RoundedCornerShape(36.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50),
    /** V6 white bottom sheet over a hero (top corners 28). */
    val sheet: RoundedCornerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    /** V6 header slab (bottom corners 26). */
    val hero: RoundedCornerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
    /** V6 white foot that holds the primary button (top corners 24). */
    val foot: RoundedCornerShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    /** V6 pill button (28) and alert / segmented control (14). */
    val button: RoundedCornerShape = RoundedCornerShape(28.dp),
    val alert: RoundedCornerShape = RoundedCornerShape(14.dp),
    /** V6 centre modal card. */
    val modal: RoundedCornerShape = RoundedCornerShape(24.dp),
)

object TLifeSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp

    /** Minimum touch target (CLAUDE.md: at least 44dp). */
    val touchTarget: Dp = 44.dp
}

private val LocalTLifeColors = staticCompositionLocalOf { LightTLifeColors }
private val LocalTLifeTypography =
    staticCompositionLocalOf<TLifeTypography> {
        error("TLifeTheme is not applied")
    }
private val LocalTLifeShapes = staticCompositionLocalOf { TLifeShapes() }

/** The only source of colors, typography and shapes for app UI. */
@Composable
fun TLifeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkTLifeColors else LightTLifeColors
    val typography = tlifeTypography()
    val materialColors =
        if (darkTheme) {
            darkColorScheme(
                primary = colors.primary,
                onPrimary = colors.onPrimary,
                background = colors.background,
                onBackground = colors.text,
                surface = colors.surface,
                onSurface = colors.text,
                onSurfaceVariant = colors.textSecondary,
                outline = colors.line,
                error = colors.bad,
            )
        } else {
            lightColorScheme(
                primary = colors.primary,
                onPrimary = colors.onPrimary,
                background = colors.background,
                onBackground = colors.text,
                surface = colors.surface,
                onSurface = colors.text,
                onSurfaceVariant = colors.textSecondary,
                outline = colors.line,
                error = colors.bad,
            )
        }
    CompositionLocalProvider(
        LocalTLifeColors provides colors,
        LocalTLifeTypography provides typography,
        LocalTLifeShapes provides TLifeShapes(),
    ) {
        MaterialTheme(colorScheme = materialColors, content = content)
    }
}

object TLifeTheme {
    val colors: TLifeColors
        @Composable @ReadOnlyComposable
        get() = LocalTLifeColors.current

    val typography: TLifeTypography
        @Composable @ReadOnlyComposable
        get() = LocalTLifeTypography.current

    val shapes: TLifeShapes
        @Composable @ReadOnlyComposable
        get() = LocalTLifeShapes.current
}
