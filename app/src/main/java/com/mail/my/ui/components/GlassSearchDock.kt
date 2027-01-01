package com.mail.my.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SearchField
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun searchFieldIcon(field: SearchField): ImageVector = when (field) {
    SearchField.TO -> Icons.AutoMirrored.Rounded.Send
    SearchField.FROM -> Icons.Rounded.Person
    SearchField.SUBJECT -> Icons.Rounded.Subject
    SearchField.BODY -> Icons.Rounded.Description
}

/**
 * Authentic `liquid-glass-main` `GlassSearch` (`glass-search.tsx` + `engine.ts` `BUD`):
 * - Focused & empty: after `450ms`, the 4 layer droplets (`To`, `From`, `Subject`, `Body`) physically
 *   bud OUT of the right edge of the Search bar one by one (`stagger = 48ms`, `seed = 0.35 -> 1.0`,
 *   translucent liquid neck bridge connecting bar -> droplet while budding, icons sharpening in at `0.55..1.0`)!
 * - Typing or tapping a droplet: droplets melt rapidly BACK INTO the search bar (`budIn` critically damped),
 *   and the Search bar itself grows upward as ONE SINGLE UNIFIED LIQUID GLASS BODY (`24.dp` corners)
 *   containing the layer filter chips, live matching messages (or `"No results"`), and the search input bar!
 */
@Composable
fun GlassMailSearchDock(
    searchOpen: Boolean,
    searchQuery: String,
    activeSearchField: SearchField?,
    results: List<MailItem>,
    unreadFilterOn: Boolean,
    backdrop: Backdrop?,
    hazeState: HazeState?,
    onToggleUnreadFilter: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectField: (SearchField?) -> Unit,
    onOpenMessage: (MailItem) -> Unit,
    onCompose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isDark = colors.isDark

    val fields = remember { SearchField.entries }
    // Individual staggered budding progress per droplet (0f = melted inside Search bar, 1f = fully budded out!)
    val budProgs = remember { List(fields.size) { Animatable(0f) } }
    var shouldBud by remember { mutableStateOf(false) }

    LaunchedEffect(searchOpen, searchQuery, activeSearchField) {
        if (searchOpen && searchQuery.isEmpty() && activeSearchField == null) {
            delay(450L)
            shouldBud = true
        } else {
            shouldBud = false
        }
    }

    LaunchedEffect(shouldBud) {
        if (shouldBud) {
            // Exact `BUD` staggered emergence out of the right end of the Search bar!
            budProgs.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 52L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 240f)
                    )
                }
            }
        } else {
            // Exact `SPRINGS.budIn` crisp melt back INTO the Search bar!
            budProgs.forEachIndexed { idx, anim ->
                launch {
                    delay((budProgs.lastIndex - idx) * 18L)
                    anim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f)
                    )
                }
            }
        }
    }

    val maxBud = budProgs.maxOf { it.value }.coerceIn(0f, 1.15f)
    val dropletsVisible = maxBud > 0.015f
    val showResultsCard = searchOpen && (searchQuery.isNotEmpty() || activeSearchField != null)

    // Smoothly reserve horizontal width on the right as the droplets bud out of the bar!
    val dropletSlotDp = 42.dp
    val dropletGapDp = 6.dp
    val fullDropletsClusterWidth = (dropletSlotDp * fields.size) + (dropletGapDp * fields.size)
    val activeClusterWidth by animateDpAsState(
        targetValue = if (shouldBud) fullDropletsClusterWidth else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "bud_cluster_w"
    )

    val bestMatchHint = remember(searchQuery, results, activeSearchField) {
        val q = searchQuery.trim()
        if (q.isEmpty() || results.isEmpty()) null
        else {
            val top = results.first()
            val candidate = when (activeSearchField) {
                SearchField.FROM -> top.senderName
                SearchField.TO -> top.toEmails
                else -> top.subject
            }
            if (candidate.startsWith(q, ignoreCase = true) && candidate.length > q.length) {
                candidate.substring(q.length)
            } else {
                null
            }
        }
    }

    val useGlass = backdrop != null && glassConfig.buttonsAndPillsStyle != GlassSurfaceStyle.SOLID
    val unifiedShape = RoundedCornerShape(24.dp)
    val unifiedSurfaceFill = if (isDark) Color(0xFF1A1C23).copy(alpha = 0.76f) else Color(0xFFFAFBFD).copy(alpha = 0.84f)
    val unifiedFallbackFill = if (isDark) Color(0xFF1C1E24).copy(alpha = 0.94f) else Color(0xFFFAFBFD).copy(alpha = 0.96f)
    val neckColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.78f)
    val topSheen = remember(isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (isDark) 0.13f else 0.36f), Color.Transparent)
        )
    }

    // Outer container: ONE unified body for Search + Results, with budding droplets emerging from its right edge!
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!searchOpen) {
            IosLiquidGlassCircleButton(
                icon = Icons.Rounded.FilterList,
                contentDescription = "Filter unread",
                onClick = onToggleUnreadFilter,
                backdrop = backdrop,
                hazeState = hazeState,
                size = 46.dp,
                iconSize = 21.dp,
                iconTint = if (unreadFilterOn) Color.White else colors.label,
                surfaceColor = if (unreadFilterOn) Color(0xFF0A84FF).copy(alpha = 0.88f) else null
            )
        }

        // Unified Liquid Glass Search Field + Results Body + Budding Layer Droplets overlay
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.BottomStart
        ) {
            // 1. Liquid Neck Bridge connecting the Search bar's right edge to the budding droplets while `0.05 < p < 0.75`!
            if (dropletsVisible) {
                val p0 = budProgs[0].value.coerceIn(0f, 1f)
                val neckAlpha = ((p0 / 0.20f).coerceIn(0f, 1f) * (1f - ((p0 - 0.55f) / 0.32f).coerceIn(0f, 1f))).coerceIn(0f, 1f)
                if (neckAlpha > 0.02f) {
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .width(activeClusterWidth + 18.dp)
                            .height(46.dp)
                    ) {
                        val neckH = size.height * (0.48f - p0 * 0.30f).coerceIn(0.14f, 0.48f)
                        val neckW = 24.dp.toPx() * (0.5f + p0 * 0.6f)
                        val cy = size.height * 0.5f
                        drawRoundRect(
                            color = neckColor.copy(alpha = neckAlpha * 0.85f),
                            topLeft = Offset(0f, cy - neckH * 0.5f),
                            size = Size(neckW, neckH),
                            cornerRadius = CornerRadius(neckH * 0.5f, neckH * 0.5f)
                        )
                    }
                }
            }

            // 2. ONE SINGLE UNIFIED LIQUID GLASS BODY (`GlassSearch` field + expanding results list!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = activeClusterWidth)
            ) {
                val bodyBgMod = if (useGlass) {
                    Modifier
                        .matchParentSize()
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { unifiedShape },
                            effects = {
                                vibrancy()
                                blur(14.dp.toPx())
                                if (glassConfig.buttonsAndPillsStyle == GlassSurfaceStyle.LIQUID_GLASS) {
                                    lens(
                                        refractionHeight = 13.dp.toPx(),
                                        refractionAmount = 22.dp.toPx(),
                                        depthEffect = true,
                                        chromaticAberration = true
                                    )
                                }
                            },
                            highlight = {
                                Highlight(
                                    width = 0.9.dp,
                                    alpha = if (isDark) 0.78f else 0.95f,
                                    style = HighlightStyle.Default
                                )
                            },
                            shadow = {
                                Shadow(
                                    radius = if (showResultsCard) 18.dp else 10.dp,
                                    offset = DpOffset(0.dp, if (showResultsCard) 8.dp else 4.dp),
                                    color = Color.Black.copy(alpha = if (isDark) 0.42f else 0.14f)
                                )
                            },
                            onDrawSurface = {
                                drawRect(unifiedSurfaceFill)
                                drawRect(topSheen)
                            }
                        )
                } else {
                    Modifier
                        .matchParentSize()
                        .shadow(if (showResultsCard) 14.dp else 8.dp, unifiedShape, clip = false)
                        .clip(unifiedShape)
                        .background(unifiedFallbackFill)
                        .border(0.75.dp, colors.separator, unifiedShape)
                }

                Box(modifier = bodyBgMod)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(unifiedShape)
                ) {
                    // Expanding Results + Layer Chips INSIDE the exact same unified glass body!
                    AnimatedVisibility(
                        visible = showResultsCard,
                        enter = expandVertically(
                            expandFrom = Alignment.Bottom,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                        ) + fadeIn(),
                        exit = shrinkVertically(
                            shrinkTowards = Alignment.Bottom,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
                        ) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp)
                        ) {
                            if (activeSearchField == null && searchQuery.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    fields.forEach { field ->
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f))
                                                .border(0.5.dp, colors.separator, CircleShape)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectField(field)
                                                }
                                                .padding(horizontal = 11.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = searchFieldIcon(field),
                                                contentDescription = null,
                                                tint = colors.secondaryLabel,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = field.label,
                                                fontFamily = IosFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = colors.label
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 12.dp, end = 12.dp),
                                    thickness = 0.5.dp,
                                    color = colors.separator
                                )
                            }

                            if (results.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No results",
                                        fontFamily = IosFontFamily,
                                        fontSize = 14.5.sp,
                                        color = colors.secondaryLabel
                                    )
                                }
                            } else {
                                val shown = results.take(4)
                                shown.forEachIndexed { idx, msg ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenMessage(msg)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(msg.avatarColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = msg.initials,
                                                fontFamily = IosFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp,
                                                color = Color.White
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = msg.subject,
                                                fontFamily = IosFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.5.sp,
                                                color = colors.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = msg.senderName,
                                                fontFamily = IosFontFamily,
                                                fontSize = 12.5.sp,
                                                color = colors.secondaryLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = activeSearchField?.label ?: msg.category.label,
                                            fontFamily = IosFontFamily,
                                            fontSize = 11.5.sp,
                                            color = colors.tertiaryLabel
                                        )
                                    }
                                    if (idx < shown.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 55.dp, end = 14.dp),
                                            thickness = 0.5.dp,
                                            color = colors.separator
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(top = 6.dp, start = 12.dp, end = 12.dp),
                                thickness = 0.5.dp,
                                color = colors.separator
                            )
                        }
                    }

                    // Search Input Row at the bottom of the unified Liquid Glass body
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .then(if (!searchOpen) Modifier.clickable(onClick = onOpenSearch) else Modifier)
                            .padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.secondaryLabel,
                            modifier = Modifier.size(18.dp)
                        )

                        if (searchOpen && activeSearchField != null) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectField(null)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = searchFieldIcon(activeSearchField),
                                    contentDescription = null,
                                    tint = colors.label,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = activeSearchField.label,
                                    fontFamily = IosFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = colors.label
                                )
                            }
                        }

                        if (searchOpen) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search",
                                        fontFamily = IosFontFamily,
                                        fontSize = 16.sp,
                                        color = colors.secondaryLabel,
                                        maxLines = 1
                                    )
                                } else if (bestMatchHint != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = searchQuery,
                                            fontFamily = IosFontFamily,
                                            fontSize = 16.sp,
                                            color = Color.Transparent,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = bestMatchHint,
                                            fontFamily = IosFontFamily,
                                            fontSize = 16.sp,
                                            color = colors.tertiaryLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = IosFontFamily,
                                        fontSize = 16.sp,
                                        color = colors.label
                                    ),
                                    cursorBrush = SolidColor(colors.blue),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (activeSearchField != null) {
                                Icon(
                                    imageVector = searchFieldIcon(activeSearchField),
                                    contentDescription = activeSearchField.label,
                                    tint = colors.secondaryLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = colors.secondaryLabel,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onQueryChange("") }
                                )
                            }
                        } else {
                            Text(
                                text = "Search",
                                fontFamily = IosFontFamily,
                                fontSize = 16.sp,
                                color = colors.secondaryLabel
                            )
                        }
                    }
                }
            }

            // 3. Staggered Liquid Droplets physically budding OUT OF the right end of the Search bar!
            if (dropletsVisible) {
                val slotStepPx = with(density) { (dropletSlotDp + dropletGapDp).toPx() }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .height(46.dp),
                    horizontalArrangement = Arrangement.spacedBy(dropletGapDp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    fields.forEachIndexed { idx, field ->
                        val p = budProgs[idx].value.coerceIn(0f, 1.12f)
                        val pClamped = p.coerceIn(0f, 1f)
                        // Start tucked inside the Search bar's right end and glide outward to slot `idx`!
                        val originShiftPx = -(idx + 0.85f) * slotStepPx
                        val tx = originShiftPx * (1f - p)
                        val dropScale = (0.35f + 0.65f * (p / 0.62f).coerceIn(0f, 1.08f)).coerceAtLeast(0.05f)
                        // Exact `SEARCH.iconFrom = 0.55` icon emergence!
                        val iconAlpha = ((pClamped - 0.52f) / 0.42f).coerceIn(0f, 1f)
                        val iconScale = 0.45f + 0.55f * iconAlpha

                        Box(
                            modifier = Modifier
                                .size(dropletSlotDp)
                                .graphicsLayer {
                                    translationX = tx
                                    scaleX = dropScale
                                    scaleY = dropScale
                                    alpha = (pClamped / 0.18f).coerceIn(0f, 1f)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            IosLiquidGlassCircleButton(
                                icon = searchFieldIcon(field),
                                contentDescription = "Search ${field.label}",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectField(field)
                                },
                                backdrop = backdrop,
                                hazeState = hazeState,
                                size = dropletSlotDp,
                                iconSize = (18f * iconScale).dp,
                                iconTint = colors.label.copy(alpha = iconAlpha)
                            )
                        }
                    }
                }
            }
        }

        // Right-end Compose (idle) or Close Search (when open and droplets are not taking the right space)
        if (!searchOpen || !shouldBud) {
            IosLiquidGlassCircleButton(
                icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Edit,
                contentDescription = if (searchOpen) "Close search" else "Compose",
                onClick = {
                    if (searchOpen) onCloseSearch() else onCompose()
                },
                backdrop = backdrop,
                hazeState = hazeState,
                size = 46.dp,
                iconSize = 20.dp,
                iconTint = colors.label
            )
        }
    }
}
