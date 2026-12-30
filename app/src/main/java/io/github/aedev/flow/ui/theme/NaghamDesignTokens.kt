package io.github.aedev.flow.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Nagham Music (نغم ميوزك) Design Tokens.
 * Single source of truth for spacing, surface elevation, corner radii, and semantic audio accents.
 * Informed by interface-design (strict 4dp grid), ui-moments (tactile spring pacing), and astryx.
 */
object NaghamDesignTokens {
    // ── Brand & Semantic Audio Accents ─────────────────────────────────────────
    val EmeraldPrimary = Color(0xFF1DB984)
    val EmeraldPrimaryDeep = Color(0xFF0F7E59)
    val EmeraldGlow = Color(0xFF2BD49A)
    val AmberHighlight = Color(0xFFF5B041)
    val AmberHighlightDeep = Color(0xFFD48B1C)
    val LiveCoral = Color(0xFFFF6B6B)

    // ── Obsidian Studio Dark Elevation Ladder ──────────────────────────────────
    val CanvasOled = Color(0xFF05060A)
    val CanvasDark = Color(0xFF090B10)
    val SurfaceDark = Color(0xFF121620)
    val SurfaceElevatedDark = Color(0xFF1A202E)
    val SurfaceHighestDark = Color(0xFF242C3D)
    val HairlineDark = Color(0xFF2A3244)

    // ── Warm Studio Light Elevation Ladder ─────────────────────────────────────
    val CanvasLight = Color(0xFFF8F9FB)
    val SurfaceLight = Color(0xFFEEF1F6)
    val SurfaceElevatedLight = Color(0xFFFFFFFF)
    val HairlineLight = Color(0xFFD6DCE8)

    // ── Spacing Scale (4dp Grid) ───────────────────────────────────────────────
    val Space2xs: Dp = 4.dp
    val SpaceXs: Dp = 8.dp
    val SpaceSm: Dp = 12.dp
    val SpaceMd: Dp = 16.dp
    val SpaceLg: Dp = 24.dp
    val SpaceXl: Dp = 32.dp

    // ── Corner Radii ───────────────────────────────────────────────────────────
    val RadiusChip: Dp = 999.dp
    val RadiusArtworkSm: Dp = 10.dp
    val RadiusArtworkMd: Dp = 12.dp
    val RadiusCard: Dp = 16.dp
    val RadiusMiniPlayer: Dp = 20.dp
    val RadiusSheet: Dp = 28.dp
}
