package com.mail.my.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost

/**
 * Unified Glass Backdrop + Glasmio Liquid Glass Copy/Selection Host for EVERY `GlasmioBottomSheet`:
 *  1. Places `.layerBackdrop(sheetBackdrop)` BEFORE `.background(backgroundColor)` so `sheetBackdrop`
 *     records an OPAQUE sheet surface + sheet cards/text — NEVER transparent, NEVER leaking Inbox!
 *  2. Provides `LocalGlassBackdrop` & `LocalBlurBackdrop` as `sheetBackdrop` so every `GlasmioPopUpButton`,
 *     `GlasmioCascadingMenu`, `GlassSurface` pill, and `GlasmioTextSelectionHost` Copy bar refracts THIS sheet!
 *  3. Mounts `GlasmioTextSelectionHost(backdrop = sheetBackdrop)` inside the sheet's Dialog window so
 *     Glasmio's Liquid Glass Copy / Cut / Paste / Select All pill + Magnifier Loupe work EVERYWHERE!
 */
@Composable
fun SheetScopedGlassHost(
    modifier: Modifier = Modifier,
    backgroundColor: Color = GlasmioTheme.colors.groupedBackground,
    overlay: @Composable BoxScope.(sheetBackdrop: LayerBackdrop) -> Unit = {},
    content: @Composable BoxScope.(sheetBackdrop: LayerBackdrop) -> Unit
) {
    val sheetBackdrop = rememberLayerBackdrop()
    CompositionLocalProvider(
        LocalGlassBackdrop provides sheetBackdrop,
        LocalBlurBackdrop provides sheetBackdrop
    ) {
        GlasmioTextSelectionHost(backdrop = sheetBackdrop) {
            Box(modifier = modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .layerBackdrop(sheetBackdrop)
                        .trackBackdropPosition(sheetBackdrop)
                        .background(backgroundColor)
                ) {
                    content(sheetBackdrop)
                }
                overlay(sheetBackdrop)
            }
        }
    }
}
