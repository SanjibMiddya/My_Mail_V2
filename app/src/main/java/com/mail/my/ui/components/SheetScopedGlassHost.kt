package com.mail.my.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost

/**
 * 100% Acyclic Sheet Glass Host + Glasmio Liquid Glass Copy/Selection Host:
 *  - Inside `.layerBackdrop(sheetBackdrop)` (`content`): provides `emptyBackdrop()` for BOTH
 *    `LocalGlassBackdrop` and `LocalBlurBackdrop` so NO child (`GlasmioButton`, `GlasmioSwitchPreference`,
 *    `GlasmioSegmentedControl`, `GlasmioPopUpButton`) can EVER draw `sheetBackdrop` into itself
 *    (eliminates the cyclic `GraphicsLayer` / `RenderNode` crash on Add Account Step 2!) AND never leaks Inbox!
 *  - Outside `.layerBackdrop(sheetBackdrop)`:
 *    * `GlasmioTextSelectionHost(backdrop = sheetBackdrop)` renders Liquid Glass Copy/Cut/Paste/Loupe acyclically.
 *    * `overlay(sheetBackdrop)` is a sibling with `LocalGlassBackdrop/LocalBlurBackdrop = sheetBackdrop`
 *      so floating pills, AI/Format bars, and Paperclip menus refract THIS sheet cleanly with ZERO cycle!
 */
@Composable
fun SheetScopedGlassHost(
    modifier: Modifier = Modifier,
    backgroundColor: Color = GlasmioTheme.colors.groupedBackground,
    overlay: @Composable BoxScope.(sheetBackdrop: LayerBackdrop) -> Unit = {},
    content: @Composable BoxScope.(sheetBackdrop: LayerBackdrop) -> Unit
) {
    val sheetBackdrop = rememberLayerBackdrop()
    val contentSafeBackdrop = remember { emptyBackdrop() }

    GlasmioTextSelectionHost(backdrop = sheetBackdrop) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layerBackdrop(sheetBackdrop)
                    .trackBackdropPosition(sheetBackdrop)
                    .background(backgroundColor)
            ) {
                CompositionLocalProvider(
                    LocalGlassBackdrop provides contentSafeBackdrop,
                    LocalBlurBackdrop provides contentSafeBackdrop
                ) {
                    content(sheetBackdrop)
                }
            }
            CompositionLocalProvider(
                LocalGlassBackdrop provides sheetBackdrop,
                LocalBlurBackdrop provides sheetBackdrop
            ) {
                overlay(sheetBackdrop)
            }
        }
    }
}
