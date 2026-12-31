package com.mail.my.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.mail.my.data.settings.EffectiveLiquidGlassConfig
import com.kyant.backdrop.backdrops.LayerBackdrop

/**
 * Provides the hardware-resolved effective Liquid Glass configuration across the Compose tree.
 */
val LocalLiquidGlassConfig = staticCompositionLocalOf { EffectiveLiquidGlassConfig.Default }

/**
 * Provides the single shared screen-level [LayerBackdrop] when a screen-level surface
 * already owns backdrop capture so nested destinations do not double-draw offscreen layers.
 */
val LocalScreenBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
