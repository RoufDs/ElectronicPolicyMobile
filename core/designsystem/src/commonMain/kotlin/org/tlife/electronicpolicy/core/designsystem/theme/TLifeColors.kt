package org.tlife.electronicpolicy.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Design tokens from "T Life Demo Rev.2". Brand #FF6600 is for icons / progress / accents only;
 * buttons and the top bar use [primary] #C24A00 (white on it is 4.9:1, WCAG AA; white on #FF6600 is 2.9:1).
 */
@Immutable
data class TLifeColors(
    val background: Color,
    val surface: Color,
    val soft: Color,
    val line: Color,
    val text: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val brand: Color,
    val brandText: Color,
    val hero: Color,
    val onHero: Color,
    val skeleton: Color,
    val field: Color,
    val fieldLine: Color,
    val bad: Color,
    val infoBackground: Color,
    val info: Color,
    /** Positive confirmation (e.g. "ตั้งรหัส PIN เรียบร้อย"): text/icon on [successBackground]. */
    val success: Color,
    val successBackground: Color,
    val isDark: Boolean,
)

val LightTLifeColors =
    TLifeColors(
        background = Color(0xFFF4F5F7),
        surface = Color(0xFFFFFFFF),
        soft = Color(0xFFFFF1E6),
        line = Color(0xFFE3E6EA),
        text = Color(0xFF24272C),
        textSecondary = Color(0xFF5D636D),
        primary = Color(0xFFC24A00),
        onPrimary = Color(0xFFFFFFFF),
        brand = Color(0xFFFF6600),
        brandText = Color(0xFFB84500),
        hero = Color(0xFFC24A00),
        onHero = Color(0xFFFFFFFF),
        skeleton = Color(0xFFE6E8EC),
        field = Color(0xFFFFFFFF),
        fieldLine = Color(0xFFCFD4DA),
        bad = Color(0xFFB42318),
        infoBackground = Color(0xFFE8F0FA),
        info = Color(0xFF1F5FA8),
        success = Color(0xFF12663F),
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
        primary = Color(0xFFFF8A3D),
        onPrimary = Color(0xFF15181C),
        brand = Color(0xFFFF7A1F),
        brandText = Color(0xFFFF9A55),
        hero = Color(0xFF2B1D12),
        onHero = Color(0xFFFFFFFF),
        skeleton = Color(0xFF2A2F36),
        field = Color(0xFF1E2227),
        fieldLine = Color(0xFF3A414A),
        bad = Color(0xFFFF8A8A),
        infoBackground = Color(0xFF1A2A40),
        info = Color(0xFF8AB8FF),
        success = Color(0xFF6EE7A8),
        successBackground = Color(0xFF16352A),
        isDark = true,
    )
