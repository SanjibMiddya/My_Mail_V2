package com.mail.my.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mail.my.data.model.ThemeMode
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceEntry
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlin.math.roundToInt

@Composable
fun SettingsSheet(
    visible: Boolean,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    glassDiffusion: Float,
    onGlassDiffusionChange: (Float) -> Unit,
    progressiveTopBarBlur: Boolean,
    onProgressiveTopBarBlurChange: (Boolean) -> Unit,
    reduceTransparency: Boolean,
    onReduceTransparencyChange: (Boolean) -> Unit,
    hdrEffects: Boolean,
    onHdrEffectsChange: (Boolean) -> Unit,
    onReplayWelcome: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = GlasmioTheme.colors
    val listState = rememberLazyListState()

    GlasmioBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Settings",
        topBarBlurProgress = rememberGlasmioHeaderScrollEdge(listState, distance = 8.dp),
        topBar = {
            GlasmioSheetTopToolbar(
                title = "Settings",
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon("xmark", "Close")
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        Box(Modifier.fillMaxWidth().weight(1f)) {
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = sheetPadding.calculateTopPadding() + 8.dp,
                    bottom = sheetPadding.calculateBottomPadding() + 28.dp
                )
            ) {
                item(key = "sec_appearance") {
                    GlasmioPreferenceGroupTitle("Appearance")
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
                    }
                }

                item(key = "sec_liquid_glass") {
                    GlasmioPreferenceGroupTitle("Liquid Glass · Glasmio 0.1.8")
                    GlasmioGroupedList {
                        val diffPct = (glassDiffusion * 100f).roundToInt()
                        val diffLabel = when {
                            diffPct <= 20 -> "Clear ($diffPct%)"
                            diffPct >= 80 -> "Tinted ($diffPct%)"
                            else -> "Balanced ($diffPct%)"
                        }
                        GlasmioListRow(
                            title = "Glass Clarity · $diffLabel",
                            showTopSeparator = false,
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
                        GlasmioSwitchPreference(
                            title = { Text("TopAppBar Progressive Blur") },
                            description = "Switch page headers between UIKit scroll-edge and progressive blur",
                            checked = progressiveTopBarBlur,
                            onCheckedChange = onProgressiveTopBarBlurChange
                        )
                        GlasmioSwitchPreference(
                            title = { Text("Reduce Transparency") },
                            description = "Use opaque accessible surfaces across bars and controls",
                            checked = reduceTransparency,
                            onCheckedChange = onReduceTransparencyChange
                        )
                        GlasmioSwitchPreference(
                            title = { Text("HDR Glass Highlights") },
                            description = "Enable extended dynamic range rim highlights where supported",
                            checked = hdrEffects && !reduceTransparency,
                            onCheckedChange = onHdrEffectsChange,
                            isEnabled = !reduceTransparency
                        )
                    }
                }

                item(key = "sec_experience") {
                    GlasmioPreferenceGroupTitle("Experience")
                    GlasmioGroupedList {
                        GlasmioPreferenceEntry(
                            title = { Text("Replay Welcome Screen") },
                            description = "Preview the Liquid Glass slider and wave reveal",
                            icon = { SfIcon("sparkles", null, tint = colors.accent) },
                            showTopSeparator = false,
                            onClick = {
                                onDismiss()
                                onReplayWelcome()
                            }
                        )
                        GlasmioPreferenceEntry(
                            title = { Text("Engine") },
                            trailingContent = {
                                Text(
                                    text = "Glasmio 0.1.8",
                                    style = IosTypography.body,
                                    color = colors.secondaryContent
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
