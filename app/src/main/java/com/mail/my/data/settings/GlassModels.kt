package com.mail.my.data.settings

import androidx.compose.runtime.Immutable
import dev.chrisbanes.haze.HazePerformanceMode

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AuroraPalette(val displayName: String, val accentHex: Long) {
    COLORFUL("Colorful", 0xFFB428E6),
    OCEAN("Ocean", 0xFF0A84FF),
    SUNSET("Sunset", 0xFFFF5A78),
    GREEN("Green", 0xFF30D158),
    MONO("Mono", 0xFF94A3B8)
}

enum class NavBarGlassStyle(val displayName: String) {
    LIQUID("Liquid"),
    FROSTED("Frosted"),
    SOLID("Solid")
}

enum class NavBarPosition { AUTO, BOTTOM, SIDE }
enum class NavBarDisplayMode { AUTO, COMPACT, EXPANDED }
enum class PerformanceMode { QUALITY, BALANCED, PERFORMANCE }

enum class GlassSurfaceStyle(val displayName: String, val description: String) {
    LIQUID_GLASS("Liquid Glass", "Live refractive lens blur, specular rim & chromatic dispersion"),
    FROSTED("Frosted", "Lightweight translucent blur without edge refraction"),
    SOLID("Solid", "Opaque surface with zero GPU backdrop blur")
}

enum class GlassSurfaceSection { BUTTONS, POPUPS, CONTROLS, CARDS }

@Immutable
data class LiquidGlassNavBarConfig(
    val styleMode: NavBarGlassStyle = NavBarGlassStyle.LIQUID,
    val blurRadiusDp: Float = 5f,
    val refractionHeightDp: Float = 14f,
    val refractionAmountDp: Float = 26f,
    val tintOpacity: Float = 0.24f,
    val glassGlow: Boolean = true,
    val edgeHighlight: Boolean = true,
    val chromaticAberration: Boolean = true,
    val depthEffect: Boolean = true,
    val vibrancy: Boolean = true,
    val shadowEnabled: Boolean = true,
    val liquidSelection: Boolean = true,
    val defaultIconColor: Boolean = false,
    val barPosition: NavBarPosition = NavBarPosition.AUTO,
    val displayMode: NavBarDisplayMode = NavBarDisplayMode.AUTO,
    val barWidthLevel: Int = 4
) {
    val clampedBarWidthLevel: Int get() = barWidthLevel.coerceIn(1, 7)
    val barWidthScale: Float get() = 1f + (clampedBarWidthLevel - 4) * 0.06f

    companion object {
        val Default = LiquidGlassNavBarConfig()
    }
}

@Immutable
data class GlassSurfaceOpticalTuning(
    val blurRadiusDp: Float = 5f,
    val refractionHeightDp: Float = 14f,
    val refractionAmountDp: Float = 26f,
    val tintOpacity: Float = 0.24f,
    val glassGlow: Boolean = true,
    val edgeHighlight: Boolean = true,
    val chromaticAberration: Boolean = true,
    val depthEffect: Boolean = true,
    val vibrancy: Boolean = true,
    val shadowEnabled: Boolean = true
) {
    companion object {
        val Default = GlassSurfaceOpticalTuning()
        fun fromNavBar(bar: LiquidGlassNavBarConfig) = GlassSurfaceOpticalTuning(
            blurRadiusDp = bar.blurRadiusDp,
            refractionHeightDp = bar.refractionHeightDp,
            refractionAmountDp = bar.refractionAmountDp,
            tintOpacity = bar.tintOpacity,
            glassGlow = bar.glassGlow,
            edgeHighlight = bar.edgeHighlight,
            chromaticAberration = bar.chromaticAberration,
            depthEffect = bar.depthEffect,
            vibrancy = bar.vibrancy,
            shadowEnabled = bar.shadowEnabled
        )
    }
}

@Immutable
data class LiquidGlassConfig(
    val buttonsAndPillsStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val popupsAndMenusStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val controlsStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val cardsAndToolbarsStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val interactiveDragEnabled: Boolean = true,
    val metaballContactEnabled: Boolean = true,
    val autoPerformanceFallback: Boolean = false,
    val advancedCustomizationEnabled: Boolean = false,
    val applyBarTuningToAll: Boolean = false,
    val syncedBarTuning: LiquidGlassNavBarConfig? = null,
    val customButtonsTuning: GlassSurfaceOpticalTuning? = null,
    val customPopupsTuning: GlassSurfaceOpticalTuning? = null,
    val customControlsTuning: GlassSurfaceOpticalTuning? = null,
    val customCardsTuning: GlassSurfaceOpticalTuning? = null
) {
    val effectiveSyncedBarTuning: LiquidGlassNavBarConfig?
        get() = if (advancedCustomizationEnabled && applyBarTuningToAll) syncedBarTuning else null

    fun customTuningFor(section: GlassSurfaceSection): GlassSurfaceOpticalTuning? = when (section) {
        GlassSurfaceSection.BUTTONS -> customButtonsTuning
        GlassSurfaceSection.POPUPS -> customPopupsTuning
        GlassSurfaceSection.CONTROLS -> customControlsTuning
        GlassSurfaceSection.CARDS -> customCardsTuning
    }

    fun effectiveOpticalTuningFor(section: GlassSurfaceSection): GlassSurfaceOpticalTuning? {
        if (!advancedCustomizationEnabled) return null
        customTuningFor(section)?.let { return it }
        val bar = effectiveSyncedBarTuning ?: return null
        return GlassSurfaceOpticalTuning.fromNavBar(bar)
    }

    companion object {
        val Default = LiquidGlassConfig()
    }
}

@Immutable
data class EffectiveLiquidGlassConfig(
    val storedConfig: LiquidGlassConfig = LiquidGlassConfig.Default,
    val navBarConfig: LiquidGlassNavBarConfig = LiquidGlassNavBarConfig.Default,
    val buttonsAndPillsStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val popupsAndMenusStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val controlsStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val cardsAndToolbarsStyle: GlassSurfaceStyle = GlassSurfaceStyle.LIQUID_GLASS,
    val interactiveDragEnabled: Boolean = true,
    val metaballContactEnabled: Boolean = true,
    val isFallbackActive: Boolean = false,
    val fallbackReason: String? = null,
    val isBatterySaverOverrideActive: Boolean = false,
    val performanceMode: PerformanceMode = PerformanceMode.QUALITY,
    val advancedCustomizationEnabled: Boolean = false,
    val applyBarTuningToAll: Boolean = false,
    val syncedBarTuning: LiquidGlassNavBarConfig? = null,
    val customButtonsTuning: GlassSurfaceOpticalTuning? = null,
    val customPopupsTuning: GlassSurfaceOpticalTuning? = null,
    val customControlsTuning: GlassSurfaceOpticalTuning? = null,
    val customCardsTuning: GlassSurfaceOpticalTuning? = null
) {
    val effectiveSyncedBarTuning: LiquidGlassNavBarConfig?
        get() = if (advancedCustomizationEnabled && applyBarTuningToAll) syncedBarTuning else null

    fun customTuningFor(section: GlassSurfaceSection): GlassSurfaceOpticalTuning? = when (section) {
        GlassSurfaceSection.BUTTONS -> customButtonsTuning
        GlassSurfaceSection.POPUPS -> customPopupsTuning
        GlassSurfaceSection.CONTROLS -> customControlsTuning
        GlassSurfaceSection.CARDS -> customCardsTuning
    }

    fun effectiveOpticalTuningFor(section: GlassSurfaceSection): GlassSurfaceOpticalTuning? {
        if (!advancedCustomizationEnabled) return null
        customTuningFor(section)?.let { return it }
        val bar = effectiveSyncedBarTuning ?: return null
        return GlassSurfaceOpticalTuning.fromNavBar(bar)
    }

    val effectiveHazePerformanceMode: HazePerformanceMode
        get() = when (performanceMode) {
            PerformanceMode.QUALITY -> HazePerformanceMode.Quality
            PerformanceMode.BALANCED -> HazePerformanceMode.Balanced
            PerformanceMode.PERFORMANCE -> HazePerformanceMode.Performance
        }

    val needsButtonsLiveBackdrop: Boolean get() = buttonsAndPillsStyle != GlassSurfaceStyle.SOLID
    val needsPopupsLiveBackdrop: Boolean get() = popupsAndMenusStyle != GlassSurfaceStyle.SOLID
    val cardsAndToolbarsBlurEnabled: Boolean get() = cardsAndToolbarsStyle != GlassSurfaceStyle.SOLID
    val needsScreenHazeSource: Boolean
        get() = cardsAndToolbarsBlurEnabled ||
            buttonsAndPillsStyle == GlassSurfaceStyle.FROSTED ||
            popupsAndMenusStyle == GlassSurfaceStyle.FROSTED ||
            buttonsAndPillsStyle == GlassSurfaceStyle.LIQUID_GLASS

    companion object {
        val Default = EffectiveLiquidGlassConfig()
    }
}
