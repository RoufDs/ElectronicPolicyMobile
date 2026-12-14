package org.tlife.electronicpolicy.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Design tokens from the "T Life Mobile App – Demo" V6.0 (first-use flow) and the canvas.
 *
 * **Accepted accessibility exception:** the V6 hero and buttons put white text on the brand orange
 * (#F38A3F to #E2671B, about 2.5 to 3.4:1), below the 4.5:1 WCAG AA that CLAUDE.md asks for. The product owner chose
 * the exact V6 colors on 2026-12-11; ContrastTest documents the ratios and still enforces AA for every other token
 * (body text, secondary text, error and success text). Small text on the orange (labels, captions) should be
 * avoided; use it for titles, buttons and icons only.
 */
@Immutable
data class TLifeColors(
    val background: Color,
    val surface: Color,
    val soft: Color,
    val line: Color,
    val text: Color,
    val textSecondary: Color,
    /** Hint and helper text (V6 "mute"). */
    val textMuted: Color,
    /** Links, ghost-button text and the filled progress accents (V6 dark orange). */
    val primary: Color,
    val onPrimary: Color,
    val brand: Color,
    val brandText: Color,
    val hero: Color,
    val onHero: Color,
    /** V6 vertical gradient used by headers, hero areas and buttons: top, middle (55%), bottom. */
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    /** Pill-button gradient (same vertical family as the hero). */
    val buttonStart: Color,
    val buttonMid: Color,
    val buttonEnd: Color,
    /** V6 diagonal gradient (135 degrees) for icon circles and stepper bars. */
    val gradStart: Color,
    val gradMid: Color,
    val gradEnd: Color,
    /** Light orange tint for icon tiles and chips (V6 "peach"). */
    val peach: Color,
    val skeleton: Color,
    /** Policy card that is no longer in force (V6 `.pcard.ended`): surface, left rail and corner decoration. */
    val cardEnded: Color,
    val cardEndedRail: Color,
    val cardEndedDecor: Color,
    val field: Color,
    val fieldLine: Color,
    /** Border of the scrollable legal-text box (V6 `.tc`). */
    val boxLine: Color,
    /** Segmented-control track, keypad key fill and disabled button (V6 warm greys). */
    val segTrack: Color,
    val keyFill: Color,
    val disabledFill: Color,
    val disabledText: Color,
    val bad: Color,
    val errBackground: Color,
    val warn: Color,
    val warnBackground: Color,
    val infoBackground: Color,
    val info: Color,
    /** Positive confirmation (e.g. "ตั้งรหัส PIN เรียบร้อย"): text/icon on [successBackground]. */
    val success: Color,
    val successBackground: Color,
    val isDark: Boolean,
)

val LightTLifeColors =
    TLifeColors(
        background = Color(0xFFF6F4F2),
        surface = Color(0xFFFFFFFF),
        soft = Color(0xFFFFF4EC),
        line = Color(0xFFECECEC),
        text = Color(0xFF1E1E1E),
        textSecondary = Color(0xFF555555),
        textMuted = Color(0xFF6B6B6B),
        primary = Color(0xFFD85E14),
        onPrimary = Color(0xFFFFFFFF),
        brand = Color(0xFFEE7125),
        brandText = Color(0xFFD85E14),
        hero = Color(0xFFEE7125),
        onHero = Color(0xFFFFFFFF),
        heroStart = Color(0xFFF38A3F),
        heroMid = Color(0xFFEE7125),
        heroEnd = Color(0xFFE2671B),
        buttonStart = Color(0xFFF38A3F),
        buttonMid = Color(0xFFEE7125),
        buttonEnd = Color(0xFFE2671B),
        gradStart = Color(0xFFEE7125),
        gradMid = Color(0xFFF38A3F),
        gradEnd = Color(0xFFF7AE6A),
        peach = Color(0xFFFDE8D8),
        skeleton = Color(0xFFE6E6E6),
        cardEnded = Color(0xFFFAFAFA),
        cardEndedRail = Color(0xFFC4C4C4),
        cardEndedDecor = Color(0xFFF0F0F0),
        field = Color(0xFFFFFFFF),
        fieldLine = Color(0xFFECE7E2),
        boxLine = Color(0xFFE2E2E2),
        segTrack = Color(0xFFEFEAE5),
        keyFill = Color(0xFFF6F3F0),
        disabledFill = Color(0xFFE7E3DF),
        disabledText = Color(0xFFA09A94),
        bad = Color(0xFFC62828),
        errBackground = Color(0xFFFDECEC),
        warn = Color(0xFF8A4B00),
        warnBackground = Color(0xFFFFF3E0),
        infoBackground = Color(0xFFFFF4EC),
        info = Color(0xFF1E1E1E),
        success = Color(0xFF2E7D32),
        successBackground = Color(0xFFE5F4EC),
        isDark = false,
    )

val DarkTLifeColors =
    TLifeColors(
        background = Color(0xFF15181C),
        surface = Color(0xFF1E2227),
        soft = Color(0xFF2B2119),
        line = Color(0xFF323840),
        text = Color(0xFFE7E9EC),
        textSecondary = Color(0xFFA2A9B3),
        textMuted = Color(0xFF8D949E),
        primary = Color(0xFFFF8A3D),
        onPrimary = Color(0xFF15181C),
        brand = Color(0xFFFF7A1F),
        brandText = Color(0xFFFF9A55),
        hero = Color(0xFF2B1D12),
        onHero = Color(0xFFFFFFFF),
        heroStart = Color(0xFF3A2414),
        heroMid = Color(0xFF33200F),
        heroEnd = Color(0xFF2B1D12),
        buttonStart = Color(0xFFFF9A55),
        buttonMid = Color(0xFFFF9249),
        buttonEnd = Color(0xFFFF8A3D),
        gradStart = Color(0xFFFF7A1F),
        gradMid = Color(0xFFFF9A55),
        gradEnd = Color(0xFFFFB27A),
        peach = Color(0xFF3A2A1E),
        skeleton = Color(0xFF2A2F36),
        cardEnded = Color(0xFF1A1D21),
        cardEndedRail = Color(0xFF4A515A),
        cardEndedDecor = Color(0xFF22262B),
        field = Color(0xFF1E2227),
        fieldLine = Color(0xFF3A414A),
        boxLine = Color(0xFF454D57),
        segTrack = Color(0xFF2A2F36),
        keyFill = Color(0xFF2A2F36),
        disabledFill = Color(0xFF2A2F36),
        disabledText = Color(0xFF6B727C),
        bad = Color(0xFFFF8A8A),
        errBackground = Color(0xFF3A1F1F),
        warn = Color(0xFFFFC27A),
        warnBackground = Color(0xFF3A2A14),
        infoBackground = Color(0xFF1A2A40),
        info = Color(0xFF8AB8FF),
        success = Color(0xFF6EE7A8),
        successBackground = Color(0xFF16352A),
        isDark = true,
    )
