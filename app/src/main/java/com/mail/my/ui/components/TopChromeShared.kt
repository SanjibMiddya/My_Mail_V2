package com.mail.my.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

internal val IosBlue = Color(0xFF007AFF)
val LocalTabActive = compositionLocalOf { true }

data class SideRailBorderCutout(
    val localCenterX: Float,
    val localCenterY: Float,
    val radiusPx: Float
)

@Composable
fun IosProgressiveStatusBarBlur(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    extraHeightBelowStatusBar: Dp = 66.dp,
    blurRadius: Dp = 24.dp,
    canvasColor: Color? = null
) {
    val blurEnabled = LocalLiquidGlassConfig.current.cardsAndToolbarsBlurEnabled
    val colors = LocalAppColors.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bandHeight = statusTop + extraHeightBelowStatusBar
    val baseBg = canvasColor ?: if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)

    val fadeScrim = remember(baseBg, colors.isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to baseBg.copy(alpha = if (colors.isDark) 0.94f else 0.96f),
                0.56f to baseBg.copy(alpha = if (colors.isDark) 0.66f else 0.72f),
                0.84f to baseBg.copy(alpha = if (colors.isDark) 0.24f else 0.28f),
                1.00f to Color.Transparent
            )
        )
    }

    if (!blurEnabled) {
        Box(modifier = modifier.fillMaxWidth().height(bandHeight).background(fadeScrim))
        return
    }
    val subtleTint = baseBg.copy(alpha = if (colors.isDark) 0.34f else 0.42f)
    val style = remember(subtleTint, blurRadius) {
        HazeBlurStyle {
            blurRadius(blurRadius)
            noiseFactor(0f)
            colorEffects(listOf(HazeColorEffect.tint(subtleTint)))
            progressive(
                HazeProgressive.verticalGradient(
                    easing = LinearEasing,
                    startY = 0f,
                    startIntensity = 1f,
                    endY = Float.POSITIVE_INFINITY,
                    endIntensity = 0f
                )
            )
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bandHeight)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = style,
                performanceMode = LocalLiquidGlassConfig.current.effectiveHazePerformanceMode
            )
            .background(fadeScrim)
    )
}

@Composable
fun IosProgressiveBottomBlur(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    extraHeightAboveNavBar: Dp = 84.dp,
    blurRadius: Dp = 24.dp,
    canvasColor: Color? = null
) {
    val blurEnabled = LocalLiquidGlassConfig.current.cardsAndToolbarsBlurEnabled
    val colors = LocalAppColors.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bandHeight = navBottom + extraHeightAboveNavBar
    val baseBg = canvasColor ?: if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)

    val fadeScrim = remember(baseBg, colors.isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.22f to baseBg.copy(alpha = if (colors.isDark) 0.24f else 0.28f),
                0.58f to baseBg.copy(alpha = if (colors.isDark) 0.66f else 0.72f),
                1.00f to baseBg.copy(alpha = if (colors.isDark) 0.94f else 0.96f)
            )
        )
    }

    if (!blurEnabled) {
        Box(modifier = modifier.fillMaxWidth().height(bandHeight).background(fadeScrim))
        return
    }
    val subtleTint = baseBg.copy(alpha = if (colors.isDark) 0.30f else 0.38f)
    val style = remember(subtleTint, blurRadius) {
        HazeBlurStyle {
            blurRadius(blurRadius)
            noiseFactor(0f)
            colorEffects(listOf(HazeColorEffect.tint(subtleTint)))
            progressive(
                HazeProgressive.verticalGradient(
                    easing = LinearEasing,
                    startY = 0f,
                    startIntensity = 0f,
                    endY = Float.POSITIVE_INFINITY,
                    endIntensity = 1f
                )
            )
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bandHeight)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = style,
                performanceMode = LocalLiquidGlassConfig.current.effectiveHazePerformanceMode
            )
            .background(fadeScrim)
    )
}
