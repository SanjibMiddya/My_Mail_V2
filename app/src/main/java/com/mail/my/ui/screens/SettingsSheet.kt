package com.mail.my.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.mail.my.data.settings.AuroraPalette
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.data.settings.ThemeMode
import com.mail.my.ui.components.IosLiquidGlassCircleButton
import com.mail.my.ui.components.IosLiquidGlassSegmentedControl
import com.mail.my.ui.components.IosLiquidGlassSlider
import com.mail.my.ui.components.IosLiquidGlassSwitch
import com.mail.my.ui.shaders.DistortionWaveType
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig

@Composable
fun SettingsSheet(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    glassStyle: GlassSurfaceStyle,
    onGlassStyleChange: (GlassSurfaceStyle) -> Unit,
    interactiveDrag: Boolean,
    onInteractiveDragChange: (Boolean) -> Unit,
    liveBlurDp: Float,
    onLiveBlurChange: (Float) -> Unit,
    liveRefractionDp: Float,
    onLiveRefractionChange: (Float) -> Unit,
    liveTintAlpha: Float,
    onLiveTintChange: (Float) -> Unit,
    auroraEnabled: Boolean,
    onAuroraEnabledChange: (Boolean) -> Unit,
    auroraPalette: AuroraPalette,
    onAuroraPaletteChange: (AuroraPalette) -> Unit,
    onTriggerWave: (DistortionWaveType) -> Unit,
    onReplayWelcome: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val sheetBackdrop = rememberLayerBackdrop()
    val sheetBg = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val cardBg = if (colors.isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 18.dp)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(sheetBg)
            .border(
                0.75.dp,
                if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            )
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassConfig.needsButtonsLiveBackdrop) Modifier.layerBackdrop(sheetBackdrop) else Modifier)
                .background(sheetBg)
                .verticalScroll(rememberScrollState())
                .padding(top = 66.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsSectionLabel("APPEARANCE")
            IosLiquidGlassSegmentedControl(
                items = ThemeMode.entries.map { it.displayName },
                selectedIndex = themeMode.ordinal,
                onSelectIndex = { onThemeModeChange(ThemeMode.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
                height = 42.dp
            )

            SettingsSectionLabel("LIQUID GLASS ENGINE")
            IosLiquidGlassSegmentedControl(
                items = GlassSurfaceStyle.entries.map { it.displayName },
                selectedIndex = glassStyle.ordinal,
                onSelectIndex = { onGlassStyleChange(GlassSurfaceStyle.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
                height = 42.dp
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsSwitchRow(
                    label = "Interactive Droplet Pull",
                    subtitle = "Water-drop jelly drag on glass pills & buttons",
                    checked = interactiveDrag,
                    onCheckedChange = onInteractiveDragChange
                )
                HorizontalDivider(thickness = 0.5.dp, color = colors.separator)

                SettingsSliderRow("Glass Blur", String.format("%.1f dp", liveBlurDp), liveBlurDp, 0f..18f, onLiveBlurChange)
                SettingsSliderRow("Lens Refraction", "${liveRefractionDp.toInt()} dp", liveRefractionDp, 8f..44f, onLiveRefractionChange)
                SettingsSliderRow("Surface Tint", "${(liveTintAlpha * 100).toInt()}%", liveTintAlpha, 0.04f..0.55f, onLiveTintChange)
            }

            SettingsSectionLabel("OKLAB AURORA & DISTORTION WAVES")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsSwitchRow(
                    label = "Saturated Aurora Rim",
                    subtitle = "7-lump 120Hz OKLab breathing border across the app",
                    checked = auroraEnabled,
                    onCheckedChange = onAuroraEnabledChange
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuroraPalette.entries.forEach { pal ->
                        val active = pal == auroraPalette
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(if (active) Color(pal.accentHex) else colors.fill)
                                .clickable { onAuroraPaletteChange(pal) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pal.displayName,
                                fontFamily = IosFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = if (active) Color.White else colors.label,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DistortionWaveType.entries.forEach { wt ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.blue)
                                .clickable { onTriggerWave(wt) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = wt.displayName,
                                fontFamily = IosFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.fill)
                        .clickable {
                            onDismiss()
                            onReplayWelcome()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Replay Welcome",
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = colors.blue
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Settings",
                fontFamily = IosFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = colors.label
            )
            IosLiquidGlassCircleButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close Settings",
                onClick = onDismiss,
                backdrop = sheetBackdrop,
                size = 38.dp,
                iconSize = 19.dp,
                iconTint = colors.label
            )
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        fontFamily = IosFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.7.sp,
        color = colors.secondaryLabel,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, fontFamily = IosFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = colors.label)
            Text(subtitle, fontFamily = IosFontFamily, fontSize = 12.5.sp, color = colors.secondaryLabel)
        }
        IosLiquidGlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val colors = LocalAppColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontFamily = IosFontFamily, fontSize = 14.5.sp, color = colors.label)
            Text(valueText, fontFamily = IosFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = colors.blue)
        }
        Spacer(Modifier.height(6.dp))
        IosLiquidGlassSlider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
