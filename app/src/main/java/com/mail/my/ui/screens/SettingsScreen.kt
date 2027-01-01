package com.mail.my.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.DynamicTypeOptions
import com.mail.my.data.model.ThemeMode
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosCardGroupSpacing
import io.github.neoruaa.glasmio.core.IosDynamicTypeSize
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.swipeBackExcluded
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.render.LocalGlassAdaptiveLuminanceRange
import io.github.neoruaa.glasmio.glass.render.isRuntimeShaderSupported
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceEntry
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.GlasmioTitleMode
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioTitleTransitionState
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioGroupedTableFooter
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioPopUpButton
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    dynamicTypeSize: IosDynamicTypeSize,
    onDynamicTypeSizeChange: (IosDynamicTypeSize) -> Unit,
    adaptiveGlass: Boolean,
    onAdaptiveGlassChange: (Boolean) -> Unit,
    glassDiffusion: Float,
    onGlassDiffusionChange: (Float) -> Unit,
    progressiveTopBarBlur: Boolean,
    onProgressiveTopBarBlurChange: (Boolean) -> Unit,
    reduceTransparency: Boolean,
    onReduceTransparencyChange: (Boolean) -> Unit,
    hdrEffects: Boolean,
    onHdrEffectsChange: (Boolean) -> Unit,
    liveUpdatesEnabled: Boolean,
    onLiveUpdatesEnabledChange: (Boolean) -> Unit,
    onTestOtpLiveUpdate: () -> Unit,
    onTestDownloadLiveUpdate: () -> Unit,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onBindPageScroll: (ScrollableState?) -> Unit,
    onCollapseChanged: (Float) -> Unit,
    onOpenAddAccount: () -> Unit,
    onOpenGlassStudio: () -> Unit,
    onReplayWelcome: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()
    val titleMotion = rememberGlasmioTitleTransitionState(listState, mode = GlasmioTitleMode.Large)
    val shaderSupported = remember { isRuntimeShaderSupported() }

    DisposableEffect(listState) {
        onBindPageScroll(listState)
        onDispose { onBindPageScroll(null) }
    }
    SideEffect { onCollapseChanged(titleMotion.title.value) }

    val bodyPadding = PaddingValues(
        start = IosPageHorizontalPadding,
        top = headerPadding.calculateTopPadding(),
        end = IosPageHorizontalPadding,
        bottom = bottomPadding + 28.dp
    )

    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        topBarBlurProgress = titleMotion,
        backgroundColor = colors.groupedBackground
    ) { padding ->
        LazyColumn(
            state = listState,
            flingBehavior = rememberGlasmioFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(IosCardGroupSpacing)
        ) {
            item(key = "settings_large_title") {
                Text(
                    text = "Settings",
                    style = IosTypography.largeTitle,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = (1f - titleMotion.title.value).coerceIn(0f, 1f) }
                        .padding(horizontal = 4.dp)
                )
            }

            item(key = "sec_appearance") {
                Column(Modifier.fillMaxWidth()) {
                    GlasmioPreferenceGroupTitle("Appearance & Liquid Glass")
                    GlasmioGroupedList {
                        GlasmioListRow(
                            title = "Theme",
                            showTopSeparator = false,
                            adjustment = {
                                GlasmioSegmentedControl(
                                    items = ThemeMode.entries.map { it to it.label },
                                    selected = themeMode,
                                    onSelected = onThemeModeChange,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                        val diffPct = (glassDiffusion * 100f).roundToInt()
                        val diffLabel = when {
                            diffPct <= 20 -> "Ultra Clear ($diffPct%)"
                            diffPct >= 80 -> "Tinted ($diffPct%)"
                            else -> "Balanced ($diffPct%)"
                        }
                        GlasmioListRow(
                            title = "Liquid Glass Clarity · $diffLabel",
                            enabled = !reduceTransparency,
                            adjustment = {
                                GlasmioSlider(
                                    value = glassDiffusion,
                                    onValueChange = onGlassDiffusionChange,
                                    enabled = !reduceTransparency,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                        GlasmioListRow(
                            title = "Text Size (Dynamic Type)",
                            trailing = {
                                GlasmioPopUpButton(
                                    selected = dynamicTypeSize,
                                    items = DynamicTypeOptions,
                                    onSelected = onDynamicTypeSizeChange,
                                    label = { it.displayName }
                                )
                            }
                        )
                        GlasmioSwitchPreference(
                            title = { Text("Adaptive Glass") },
                            description = "Automatically adapt glass & foreground to live background brightness",
                            checked = adaptiveGlass && !reduceTransparency,
                            onCheckedChange = onAdaptiveGlassChange,
                            isEnabled = !reduceTransparency
                        )
                        GlasmioSwitchPreference(
                            title = { Text("TopAppBar Progressive Blur") },
                            description = "Switch page headers between UIKit scroll-edge and progressive blur",
                            checked = progressiveTopBarBlur,
                            onCheckedChange = onProgressiveTopBarBlurChange
                        )
                        GlasmioSwitchPreference(
                            title = { Text("Reduce Transparency") },
                            checked = reduceTransparency,
                            onCheckedChange = onReduceTransparencyChange
                        )
                        GlasmioSwitchPreference(
                            title = { Text("HDR Effects") },
                            checked = shaderSupported && hdrEffects && !reduceTransparency,
                            onCheckedChange = onHdrEffectsChange,
                            isEnabled = shaderSupported && !reduceTransparency
                        )
                    }
                }
            }

            item(key = "sec_live_updates") {
                Column(Modifier.fillMaxWidth()) {
                    GlasmioPreferenceGroupTitle("Android 16 Live Updates")
                    GlasmioGroupedList {
                        GlasmioSwitchPreference(
                            title = { Text("Enable Live Updates") },
                            description = "Show status-bar pills for OTP codes (with Copy button), Undo Send timers & downloads",
                            checked = liveUpdatesEnabled,
                            onCheckedChange = onLiveUpdatesEnabledChange,
                            showTopSeparator = false
                        )
                        GlasmioPreferenceEntry(
                            title = { Text("Test OTP Live Update (849206)") },
                            description = "Posts live OTP status-bar pill with one-tap Copy button",
                            icon = { SfIcon("key.fill", null, tint = colors.accent) },
                            onClick = onTestOtpLiveUpdate
                        )
                        GlasmioPreferenceEntry(
                            title = { Text("Test Attachment Download Live Update") },
                            description = "Posts segmented Android 16 ProgressStyle download chip",
                            icon = { SfIcon("arrow.down.circle", null, tint = Color(0xFF5856D6)) },
                            onClick = onTestDownloadLiveUpdate
                        )
                    }
                }
            }

            item(key = "sec_accounts_engine") {
                Column(Modifier.fillMaxWidth()) {
                    GlasmioPreferenceGroupTitle("Accounts & Glasmio 0.1.8")
                    GlasmioGroupedList {
                        GlasmioPreferenceEntry(
                            title = { Text("Add Mail Account") },
                            description = "Google, Outlook, Yahoo, iCloud or IMAP/SMTP",
                            icon = { SfIcon("plus.circle.fill", null, tint = colors.accent) },
                            showTopSeparator = false,
                            onClick = onOpenAddAccount
                        )
                        GlasmioPreferenceEntry(
                            title = { Text("Adaptive & Material Glass Preview") },
                            description = "Drag glass across light/dark surfaces & inspect Small, Medium, Large and Clear recipes",
                            icon = { SfIcon("sparkles", null, tint = colors.accent) },
                            onClick = onOpenGlassStudio
                        )
                        GlasmioPreferenceEntry(
                            title = { Text("Replay Welcome Screen") },
                            icon = { SfIcon("arrow.clockwise", null, tint = colors.accent) },
                            onClick = onReplayWelcome
                        )
                        GlasmioPreferenceEntry(
                            title = { Text("Engine") },
                            trailingContent = {
                                Text("Glasmio 0.1.8 · UI Freeze", style = IosTypography.body, color = colors.secondaryContent)
                            }
                        )
                    }
                    GlasmioGroupedTableFooter("iOS 27 Apple Mail UI Freeze + 3D Native Pickers + Android 16 Live Updates.")
                }
            }
        }
    }
}

@Composable
fun GlassMaterialStudioScreen(
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onCollapseChanged: (Float) -> Unit
) {
    SideEffect { onCollapseChanged(1f) }

    var posX by remember { mutableFloatStateOf(0.5f) }
    var posY by remember { mutableFloatStateOf(0.32f) }

    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF0A0C12)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFF5F7FB)))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF007AFF), Color(0xFF5856D6), Color(0xFFFF2D55), Color(0xFFFF9500))
                            )
                        )
                )
            }
        },
        overlayContent = { hostBackdrop ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = IosPageHorizontalPadding,
                        end = IosPageHorizontalPadding,
                        top = headerPadding.calculateTopPadding() + 12.dp,
                        bottom = bottomPadding + 20.dp
                    )
            ) {
                val density = LocalDensity.current
                val cardW = minOf(200.dp, maxWidth)
                val cardH = 128.dp
                val travelX = with(density) { (maxWidth - cardW).toPx().coerceAtLeast(1f) }
                val travelY = with(density) { (maxHeight - cardH - 180.dp).toPx().coerceAtLeast(1f) }

                CompositionLocalProvider(
                    LocalGlassAppearance provides LocalGlassAppearance.current.copy(adaptiveColorScheme = true),
                    LocalGlassAdaptiveLuminanceRange provides (0.2f..0.5f)
                ) {
                    GlassSurface(
                        backdrop = hostBackdrop,
                        material = NavigationGlassMaterial.RegularMedium,
                        shape = ContinuousRoundedRectangle(28.dp),
                        modifier = Modifier
                            .offset { IntOffset((posX * travelX).roundToInt(), (posY * travelY).roundToInt()) }
                            .size(cardW, cardH)
                            .swipeBackExcluded()
                            .pointerInput(travelX, travelY) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    posX = (posX + drag.x / travelX).coerceIn(0f, 1f)
                                    posY = (posY + drag.y / travelY).coerceIn(0f, 1f)
                                }
                            }
                    ) {
                        // Reads adaptive LocalContentColor.current INSIDE GlassSurface -> instant White on Dark / Black on Light!
                        val adaptiveInk = LocalContentColor.current
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            SfIcon("sparkles", null, size = 22.dp, tint = adaptiveInk)
                            Text("Drag Adaptive Glass", style = IosTypography.headline, fontWeight = FontWeight.SemiBold, color = adaptiveInk)
                            Text("Auto White ↔ Black Text", style = IosTypography.caption1, color = adaptiveInk.copy(alpha = 0.78f))
                        }
                    }

                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MaterialSampleTile("Small", NavigationGlassMaterial.RegularSmall, hostBackdrop, Modifier.weight(1f))
                            MaterialSampleTile("Medium", NavigationGlassMaterial.RegularMedium, hostBackdrop, Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MaterialSampleTile("Large", NavigationGlassMaterial.RegularLarge, hostBackdrop, Modifier.weight(1f))
                            MaterialSampleTile("Clear", NavigationGlassMaterial.Clear, hostBackdrop, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun MaterialSampleTile(
    label: String,
    material: NavigationGlassMaterial,
    backdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        backdrop = backdrop,
        material = material,
        shape = ContinuousRoundedRectangle(22.dp),
        modifier = modifier.height(72.dp)
    ) {
        val tileInk = LocalContentColor.current
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = IosTypography.headline, fontWeight = FontWeight.SemiBold, color = tileInk)
            Text("${material.frostRadius.value}pt frost", style = IosTypography.caption1, color = tileInk.copy(alpha = 0.76f))
        }
    }
}
