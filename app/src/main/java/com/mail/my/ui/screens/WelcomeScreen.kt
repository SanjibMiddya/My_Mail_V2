package com.mail.my.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.mail.my.ui.components.IosLiquidGlassCircleButton
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun WelcomeScreen(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onTriggerWave: () -> Unit,
    onEnterInbox: () -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val welcomeBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val trackH = 78.dp
    val thumbSize = 66.dp
    val thumbPad = 6.dp
    val thumbSizePx = with(density) { thumbSize.toPx() }
    val thumbPadPx = with(density) { thumbPad.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val dragX = remember { Animatable(0f) }
    var opening by remember { mutableStateOf(false) }

    val maxDragPx = (trackWidthPx - thumbSizePx - thumbPadPx * 2f).coerceAtLeast(1f)
    val bg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val railColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Sibling 1: Captured background + architectural rails + hero + slide track (NEVER contains drawBackdrop)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (glassConfig.needsButtonsLiveBackdrop) Modifier.layerBackdrop(welcomeBackdrop)
                    else Modifier
                )
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(Modifier.align(Alignment.CenterStart).padding(start = 16.dp).width(0.75.dp).fillMaxSize().background(railColor))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).width(0.75.dp).fillMaxSize().background(railColor))

            // Brand header (left)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 26.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mail,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "My Mail",
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = colors.label
                    )
                    Text(
                        text = "v2.0 Native Compose",
                        fontFamily = IosFontFamily,
                        fontSize = 11.5.sp,
                        color = colors.secondaryLabel
                    )
                }
            }

            // Center hero + Slide to Explore
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Mail that\nbends the glass.",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    lineHeight = 45.sp,
                    letterSpacing = (-1.1).sp,
                    textAlign = TextAlign.Center,
                    color = colors.label
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "100% Native Kotlin & Jetpack Compose.\nTrue 120Hz Liquid Glass refraction.",
                    fontFamily = IosFontFamily,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    color = colors.secondaryLabel
                )
                Spacer(Modifier.height(44.dp))

                val trackBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
                val trackBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackH)
                        .clip(CircleShape)
                        .background(trackBg)
                        .border(0.75.dp, trackBorder, CircleShape)
                        .onSizeChanged { trackWidthPx = it.width.toFloat() },
                    contentAlignment = Alignment.CenterStart
                ) {
                    val progress = (dragX.value / maxDragPx).coerceIn(0f, 1f)
                    Text(
                        text = if (opening) "Opening…" else "Slide to explore",
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 17.sp,
                        letterSpacing = (-0.2).sp,
                        color = colors.label.copy(alpha = if (opening) 0.9f else (0.55f * (1f - progress)).coerceIn(0f, 1f)),
                        modifier = Modifier.align(Alignment.Center)
                    )

                    Box(
                        modifier = Modifier
                            .padding(start = thumbPad)
                            .offset { IntOffset(dragX.value.roundToInt(), 0) }
                            .size(thumbSize)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    if (isDark) {
                                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f))
                                    } else {
                                        listOf(Color.White, Color(0xFFE9EDF5))
                                    }
                                )
                            )
                            .border(
                                1.dp,
                                if (isDark) Color.White.copy(alpha = 0.45f) else Color.White,
                                CircleShape
                            )
                            .pointerInput(maxDragPx, opening) {
                                if (opening) return@pointerInput
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { _, delta ->
                                        val next = (dragX.value + delta).coerceIn(0f, maxDragPx)
                                        scope.launch { dragX.snapTo(next) }
                                    },
                                    onDragEnd = {
                                        if (dragX.value >= maxDragPx * 0.72f) {
                                            opening = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            scope.launch {
                                                dragX.animateTo(maxDragPx, spring(dampingRatio = 0.85f, stiffness = 420f))
                                                onTriggerWave()
                                                delay(360)
                                                onEnterInbox()
                                            }
                                        } else {
                                            scope.launch {
                                                dragX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 360f))
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 360f))
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Slide",
                            tint = colors.label,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            // Bottom footer caption
            Text(
                text = "My Mail · Native Engine",
                fontFamily = IosFontFamily,
                fontSize = 12.5.sp,
                color = colors.secondaryLabel,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 26.dp, vertical = 22.dp)
            )
        }

        // Sibling 2: Floating Liquid Glass Controls (OUTSIDE layerBackdrop — zero RenderNode cycle!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp, vertical = 14.dp)
        ) {
            IosLiquidGlassCircleButton(
                icon = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = "Toggle theme",
                onClick = onToggleTheme,
                backdrop = welcomeBackdrop,
                size = 40.dp,
                iconSize = 19.dp,
                iconTint = colors.label,
                modifier = Modifier.align(Alignment.TopEnd)
            )

            IosLiquidGlassCircleButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Skip",
                onClick = {
                    onTriggerWave()
                    onEnterInbox()
                },
                backdrop = welcomeBackdrop,
                size = 38.dp,
                iconSize = 20.dp,
                iconTint = colors.blue,
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp)
            )
        }
    }
}
