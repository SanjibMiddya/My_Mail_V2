package com.mail.my.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SearchField
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.ui.shaders.SearchMetaballState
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
 * Foreground interactive layer for `GlassSearch` (`8716.mp4`), driven by the live GPU AGSL `smin`
 * Metaball RenderEffect (`LIQUID_METABALL_SEARCH_AGSL`) on Android 13+:
 * - Reports exact window-space bounds of the unified Search+Results body and the 4 animated budding
 *   droplets to [metaballState] every frame so the GPU renders ONE continuous refractive liquid glass
 *   shape whose droplets physically stretch, form a real light-bending glass neck, and snap off!
 * - Renders only razor-sharp icons, text, cursor, chips, results, and clickable hit-targets on top.
 */
@Composable
fun GlassMailSearchDock(
    searchOpen: Boolean,
    searchQuery: String,
    activeSearchField: SearchField?,
    results: List<MailItem>,
    unreadFilterOn: Boolean,
    metaballState: SearchMetaballState,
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

    val useGpuMetaball = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        glassConfig.buttonsAndPillsStyle != GlassSurfaceStyle.SOLID

    DisposableEffect(useGpuMetaball) {
        metaballState.active = useGpuMetaball
        onDispose { metaballState.active = false }
    }

    val fields = remember { SearchField.entries }
    // Exact `engine.ts` `BUD` staggered droplet springs (`0f = fused inside bar`, `1f = budded droplet`)
    val budProgs = remember { List(fields.size) { Animatable(0f) } }
    var shouldBud by remember { mutableStateOf(false) }

    LaunchedEffect(searchOpen, searchQuery, activeSearchField) {
        if (searchOpen && searchQuery.isEmpty() && activeSearchField == null) {
            delay(420L)
            shouldBud = true
        } else {
            shouldBud = false
        }
    }

    LaunchedEffect(shouldBud) {
        if (shouldBud) {
            // `BUD.wait` + `BUD.lead` + `BUD.stagger`: droplet 0 pulls out first, droplets 1..3 stream behind it!
            budProgs.forEachIndexed { idx, anim ->
                launch {
                    delay(if (idx == 0) 0L else 60L + (idx - 1) * 44L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.66f, stiffness = 210f)
                    )
                }
            }
        } else {
            // `SPRINGS.budIn`: fast crisp melt back INTO the Search bar!
            budProgs.forEachIndexed { idx, anim ->
                launch {
                    delay((budProgs.lastIndex - idx) * 16L)
                    anim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 580f)
                    )
                }
            }
        }
    }

    val p0 = budProgs[0].value
    val p1 = budProgs[1].value
    val p2 = budProgs[2].value
    val p3 = budProgs[3].value
    val maxBud = maxOf(p0, p1, p2, p3).coerceIn(0f, 1.2f)
    val dropletsVisible = maxBud > 0.01f
    val showResultsCard = searchOpen && (searchQuery.isNotEmpty() || activeSearchField != null)

    val dropletSizeDp = 44.dp
    val dropletGapDp = 7.dp
    val dropletSizePx = with(density) { dropletSizeDp.toPx() }
    val dropletGapPx = with(density) { dropletGapDp.toPx() }
    val fullClusterDp = (dropletSizeDp * fields.size) + (dropletGapDp * fields.size)

    val activeClusterDp by animateDpAsState(
        targetValue = if (shouldBud) fullClusterDp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "metaball_cluster_w"
    )

    var barBoundsWin by remember { mutableStateOf(Rect.Zero) }
    var outerBoundsWin by remember { mutableStateOf(Rect.Zero) }

    // Push exact live window-space metaball coordinates to GPU AGSL shader every frame!
    SideEffect {
        metaballState.active = useGpuMetaball
        metaballState.barRectInWindow = barBoundsWin
        metaballState.barCornerRadiusPx = with(density) { 23.dp.toPx() }
        metaballState.fusionKdp = 17.5f

        val barRight = barBoundsWin.right
        val barCy = barBoundsWin.bottom - with(density) { 23.dp.toPx() }
        val rFull = dropletSizePx * 0.5f

        fun updateDrop(idx: Int, pRaw: Float): FloatArray {
            if (!dropletsVisible || barBoundsWin.width < 10f || pRaw <= 0.01f) {
                return floatArrayOf(-9999f, -9999f, 0f)
            }
            val p = pRaw.coerceIn(0f, 1.12f)
            // Start center INSIDE the right end of the Search bar (`barRight - rFull * 0.85`)
            // and glide out to slot `idx` -> smin AUTOMATICALLY forms the stretching & snapping glass neck!
            val startCx = barRight - rFull * 0.85f
            val targetCx = outerBoundsWin.right - (fields.size - 1 - idx) * (dropletSizePx + dropletGapPx) - rFull
            val cx = startCx + (targetCx - startCx) * p
            val radius = rFull * (0.38f + 0.62f * (p / 0.58f).coerceIn(0f, 1.04f))
            return floatArrayOf(cx, barCy, radius)
        }

        metaballState.drop0 = updateDrop(0, p0)
        metaballState.drop1 = updateDrop(1, p1)
        metaballState.drop2 = updateDrop(2, p2)
        metaballState.drop3 = updateDrop(3, p3)
        metaballState.frameTick = p0 + p1 * 2f + p2 * 3f + p3 * 4f + barBoundsWin.top * 0.001f + barBoundsWin.height * 0.001f
    }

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

    val unifiedShape = RoundedCornerShape(23.dp)
    val fallbackBg = if (isDark) Color(0xFF1C1E24).copy(alpha = 0.94f) else Color(0xFFFAFBFD).copy(alpha = 0.96f)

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

        // Unified Search Body + Metaball Droplet Icon/Hit Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .onGloballyPositioned { coords -> outerBoundsWin = coords.boundsInWindow() },
            contentAlignment = Alignment.BottomStart
        ) {
            // 1. Unified Search + Results Foreground Content (glass surface drawn by live GPU AGSL metaball!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = activeClusterDp)
                    .onGloballyPositioned { coords -> barBoundsWin = coords.boundsInWindow() }
                    .then(
                        if (!useGpuMetaball) {
                            Modifier
                                .shadow(if (showResultsCard) 14.dp else 8.dp, unifiedShape, clip = false)
                                .clip(unifiedShape)
                                .background(fallbackBg)
                                .border(0.75.dp, colors.separator, unifiedShape)
                        } else {
                            Modifier.clip(unifiedShape)
                        }
                    )
            ) {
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

                // Bottom Search Input Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .then(
                            if (!searchOpen) Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onOpenSearch
                            ) else Modifier
                        )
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

            // 2. Crisp Transparent Icon + Tap Targets riding EXACTLY on top of the 4 GPU Metaball Droplets!
            if (dropletsVisible) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .height(46.dp),
                    horizontalArrangement = Arrangement.spacedBy(dropletGapDp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    fields.forEachIndexed { idx, field ->
                        val p = budProgs[idx].value.coerceIn(0f, 1f)
                        // Exact `SEARCH.iconFrom = 0.62 -> 0.98`: icon sharpens in ONLY as the droplet separates!
                        val iconAlpha = ((p - 0.58f) / 0.38f).coerceIn(0f, 1f)
                        val iconScale = 0.45f + 0.55f * iconAlpha

                        Box(
                            modifier = Modifier
                                .size(dropletSizeDp)
                                .then(
                                    if (!useGpuMetaball) {
                                        Modifier
                                            .graphicsLayer {
                                                val s = 0.35f + 0.65f * p
                                                scaleX = s; scaleY = s; alpha = p
                                            }
                                            .clip(CircleShape)
                                            .background(fallbackBg)
                                            .border(0.75.dp, colors.separator, CircleShape)
                                    } else {
                                        Modifier.clip(CircleShape)
                                    }
                                )
                                .clickable(
                                    enabled = p > 0.55f,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectField(field)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconAlpha > 0.02f) {
                                Icon(
                                    imageVector = searchFieldIcon(field),
                                    contentDescription = "Search ${field.label}",
                                    tint = colors.label.copy(alpha = iconAlpha),
                                    modifier = Modifier
                                        .size(19.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right-end Compose (idle) or Close Search (when open & droplets not budded)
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
