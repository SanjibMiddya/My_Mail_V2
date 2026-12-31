package com.mail.my.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SearchField
import com.mail.my.ui.components.IosLiquidGlassCircleButton
import com.mail.my.ui.components.IosLiquidGlassMorphMenu
import com.mail.my.ui.components.IosLiquidGlassPill
import com.mail.my.ui.components.IosLiquidGlassSegmentedControl
import com.mail.my.ui.components.LiquidMenuColumn
import com.mail.my.ui.components.LiquidMenuItemSpec
import com.mail.my.ui.components.IosProgressiveBottomBlur
import com.mail.my.ui.components.IosProgressiveStatusBarBlur
import com.mail.my.ui.components.IosPullToRefreshBox
import com.mail.my.ui.components.MorphMenuAlignment
import com.mail.my.ui.components.morphMenuAnchor
import com.mail.my.ui.components.rememberIosMorphMenuAnchor
import com.mail.my.ui.theme.IosFontFamily
import com.mail.my.ui.theme.LocalAppColors
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    title: String,
    messages: List<MailItem>,
    onBackToMailboxes: () -> Unit,
    onOpenMessage: (MailItem) -> Unit,
    onToggleRead: (String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onTrash: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onCompose: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val colors = LocalAppColors.current
    val glassConfig = LocalLiquidGlassConfig.current
    val listBackdrop = rememberLayerBackdrop()
    val screenHaze = rememberHazeState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var activeCategory by remember { mutableStateOf(MailCategory.ALL) }
    var unreadFilterOn by remember { mutableStateOf(false) }
    var priorityExpanded by remember { mutableStateOf(true) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var menuOpen by remember { mutableStateOf(false) }
    val menuAnchor = rememberIosMorphMenuAnchor()

    var isRefreshing by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeSearchField by remember { mutableStateOf<SearchField?>(null) }

    val showInlineTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 72 }
    }

    val displayed = remember(messages, activeCategory, unreadFilterOn, searchOpen, searchQuery, activeSearchField) {
        if (searchOpen) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) {
                messages
            } else {
                messages.filter { m ->
                    when (activeSearchField) {
                        SearchField.TO -> m.toEmails.lowercase().contains(q)
                        SearchField.FROM -> m.senderName.lowercase().contains(q) || m.senderEmail.lowercase().contains(q)
                        SearchField.SUBJECT -> m.subject.lowercase().contains(q)
                        SearchField.BODY -> m.body.lowercase().contains(q) || m.snippet.lowercase().contains(q)
                        null -> m.senderName.lowercase().contains(q) ||
                            m.senderEmail.lowercase().contains(q) ||
                            m.toEmails.lowercase().contains(q) ||
                            m.subject.lowercase().contains(q) ||
                            m.body.lowercase().contains(q)
                    }
                }
            }
        } else {
            messages.filter { m ->
                val catOk = activeCategory == MailCategory.ALL || m.category == activeCategory
                val unreadOk = !unreadFilterOn || m.isUnread
                catOk && unreadOk
            }
        }
    }

    val priorityItems = remember(messages) { messages.filter { it.isPriority && !it.prioritySummary.isNullOrBlank() } }
    val bg = if (colors.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        // Sibling 1: Scrollable Inbox list captured into listBackdrop & screenHaze
        IosPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    delay(900)
                    isRefreshing = false
                }
            },
            isFullBleedUnderStatusBar = true,
            modifier = Modifier
                .fillMaxSize()
                .then(if (glassConfig.needsScreenHazeSource) Modifier.hazeSource(screenHaze) else Modifier)
                .then(if (glassConfig.needsButtonsLiveBackdrop) Modifier.layerBackdrop(listBackdrop) else Modifier)
                .background(bg)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 104.dp,
                    bottom = if (searchOpen) 168.dp else 118.dp
                )
            ) {
                if (!searchOpen) {
                    item(key = "large_header") {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text(
                                text = title,
                                fontFamily = IosFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp,
                                lineHeight = 41.sp,
                                letterSpacing = (-0.4).sp,
                                color = colors.label
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = when {
                                    selectMode && selectedIds.isNotEmpty() -> "${selectedIds.size} Selected"
                                    isRefreshing -> "Updating…"
                                    unreadFilterOn -> "Filtered by Unread"
                                    else -> "Updated Just Now"
                                },
                                fontFamily = IosFontFamily,
                                fontSize = 13.5.sp,
                                color = colors.secondaryLabel
                            )

                            Spacer(Modifier.height(12.dp))

                            CategoryPillStrip(
                                selected = activeCategory,
                                onSelect = { activeCategory = it }
                            )

                            if (priorityItems.isNotEmpty() && !unreadFilterOn && (activeCategory == MailCategory.ALL || activeCategory == MailCategory.PRIMARY)) {
                                Spacer(Modifier.height(14.dp))
                                PriorityCard(
                                    items = priorityItems,
                                    expanded = priorityExpanded,
                                    onToggleExpand = { priorityExpanded = !priorityExpanded },
                                    onOpen = onOpenMessage
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                } else {
                    item(key = "search_header") {
                        Text(
                            text = "${displayed.size} ${if (displayed.size == 1) "Result" else "Results"}",
                            fontFamily = IosFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.4.sp,
                            color = colors.secondaryLabel,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                items(displayed, key = { it.id }) { item ->
                    AppleMailRow(
                        item = item,
                        selectMode = selectMode && !searchOpen,
                        selected = item.id in selectedIds,
                        onClick = {
                            if (selectMode && !searchOpen) {
                                selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                            } else {
                                onOpenMessage(item)
                            }
                        },
                        onToggleRead = { onToggleRead(item.id) },
                        onTrash = { onTrash(item.id) }
                    )
                }
            }
        }

        // Sibling 2: Progressive Edge Blurs + Floating Liquid Glass Chrome (OUTSIDE layerBackdrop!)
        if (glassConfig.needsScreenHazeSource) {
            IosProgressiveStatusBarBlur(hazeState = screenHaze, modifier = Modifier.align(Alignment.TopCenter))
            IosProgressiveBottomBlur(hazeState = screenHaze, modifier = Modifier.align(Alignment.BottomCenter))
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IosLiquidGlassCircleButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Mailboxes",
                onClick = {
                    if (searchOpen) {
                        searchOpen = false
                        searchQuery = ""
                        activeSearchField = null
                    } else {
                        onBackToMailboxes()
                    }
                },
                backdrop = listBackdrop,
                hazeState = screenHaze,
                size = 40.dp,
                iconSize = 24.dp,
                iconTint = colors.label
            )

            if (showInlineTitle || searchOpen) {
                Text(
                    text = if (searchOpen) "Search" else title,
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    letterSpacing = (-0.41).sp,
                    color = colors.label
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IosLiquidGlassPill(
                    backdrop = listBackdrop,
                    hazeState = screenHaze,
                    height = 40.dp,
                    cornerRadius = 20.dp,
                    onClick = {
                        if (searchOpen) {
                            searchOpen = false
                            searchQuery = ""
                            activeSearchField = null
                        } else {
                            selectMode = !selectMode
                            selectedIds = emptySet()
                        }
                    }
                ) {
                    Text(
                        text = if (searchOpen || selectMode) "Done" else "Select",
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = colors.label
                    )
                }

                if (!searchOpen) {
                    Box {
                        IosLiquidGlassCircleButton(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            onClick = { menuOpen = true },
                            modifier = Modifier.morphMenuAnchor(menuAnchor),
                            backdrop = listBackdrop,
                            hazeState = screenHaze,
                            size = 40.dp,
                            iconSize = 21.dp,
                            iconTint = colors.label
                        )

                        IosLiquidGlassMorphMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            anchor = menuAnchor,
                            anchorCornerRadiusDp = 20.dp,
                            targetCornerRadiusDp = 22.dp,
                            horizontalAlignment = MorphMenuAlignment.End
                        ) { _ ->
                            LiquidMenuColumn(
                                items = listOf(
                                    LiquidMenuItemSpec(Icons.Rounded.Refresh, "Sync Mail Now") {
                                        menuOpen = false
                                        scope.launch {
                                            isRefreshing = true
                                            delay(800)
                                            isRefreshing = false
                                        }
                                    },
                                    LiquidMenuItemSpec(Icons.Rounded.MarkEmailRead, "Mark All as Read") {
                                        menuOpen = false
                                        onMarkAllRead()
                                    },
                                    LiquidMenuItemSpec(Icons.Rounded.AutoAwesome, "Switch Theme") {
                                        menuOpen = false
                                        onToggleTheme()
                                    },
                                    LiquidMenuItemSpec(Icons.Rounded.Settings, "Settings", dividerBefore = true) {
                                        menuOpen = false
                                        onOpenSettings()
                                    }
                                )
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = searchOpen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val fieldItems = remember { SearchField.entries.map { it.label } }
                val selIdx = activeSearchField?.ordinal ?: -1
                IosLiquidGlassSegmentedControl(
                    items = fieldItems,
                    selectedIndex = selIdx,
                    onSelectIndex = { idx ->
                        val picked = SearchField.entries.getOrNull(idx)
                        activeSearchField = if (activeSearchField == picked) null else picked
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 40.dp,
                    fontSize = 13.sp
                )
            }

            if (selectMode && !searchOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IosLiquidGlassPill(
                        modifier = Modifier.weight(1f),
                        backdrop = listBackdrop,
                        hazeState = screenHaze,
                        height = 44.dp,
                        onClick = {
                            selectedIds.forEach { onToggleRead(it) }
                            selectMode = false
                            selectedIds = emptySet()
                        }
                    ) {
                        Text("Mark Read", fontFamily = IosFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = colors.blue)
                    }
                    IosLiquidGlassPill(
                        modifier = Modifier.weight(1f),
                        backdrop = listBackdrop,
                        hazeState = screenHaze,
                        height = 44.dp,
                        onClick = {
                            selectedIds.forEach { onToggleFlag(it) }
                            selectMode = false
                            selectedIds = emptySet()
                        }
                    ) {
                        Text("Flag", fontFamily = IosFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = colors.orange)
                    }
                    IosLiquidGlassPill(
                        modifier = Modifier.weight(1f),
                        backdrop = listBackdrop,
                        hazeState = screenHaze,
                        height = 44.dp,
                        surfaceColor = Color(0xFFFF3B30).copy(alpha = 0.85f),
                        onClick = {
                            selectedIds.forEach { onTrash(it) }
                            selectMode = false
                            selectedIds = emptySet()
                        }
                    ) {
                        Text("Trash", fontFamily = IosFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = Color.White)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!searchOpen) {
                        IosLiquidGlassCircleButton(
                            icon = Icons.Rounded.FilterList,
                            contentDescription = "Filter unread",
                            onClick = { unreadFilterOn = !unreadFilterOn },
                            backdrop = listBackdrop,
                            hazeState = screenHaze,
                            size = 46.dp,
                            iconSize = 21.dp,
                            iconTint = if (unreadFilterOn) Color.White else colors.label,
                            surfaceColor = if (unreadFilterOn) Color(0xFF0A84FF).copy(alpha = 0.88f) else null
                        )
                    }

                    IosLiquidGlassPill(
                        modifier = Modifier.weight(1f),
                        backdrop = listBackdrop,
                        hazeState = screenHaze,
                        height = 46.dp,
                        cornerRadius = 23.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        onClick = if (!searchOpen) { { searchOpen = true } } else null,
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.secondaryLabel,
                                modifier = Modifier.size(19.dp)
                            )
                            if (searchOpen) {
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = activeSearchField?.let { "Search ${it.label}…" } ?: "Search Mail",
                                            fontFamily = IosFontFamily,
                                            fontSize = 16.sp,
                                            color = colors.secondaryLabel
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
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

                    // Animated `pinch_right` Crystal Clear-Query Droplet (splits smoothly out when typing!)
                    AnimatedVisibility(
                        visible = searchOpen && searchQuery.isNotEmpty(),
                        enter = expandHorizontally(animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f)) + scaleIn(initialScale = 0.45f) + fadeIn(),
                        exit = shrinkHorizontally(animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f)) + scaleOut(targetScale = 0.45f) + fadeOut()
                    ) {
                        IosLiquidGlassCircleButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Clear search text",
                            onClick = { searchQuery = "" },
                            backdrop = listBackdrop,
                            hazeState = screenHaze,
                            size = 40.dp,
                            iconSize = 18.dp,
                            iconTint = colors.blue
                        )
                    }

                    IosLiquidGlassCircleButton(
                        icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Edit,
                        contentDescription = if (searchOpen) "Close search" else "Compose",
                        onClick = {
                            if (searchOpen) {
                                searchOpen = false
                                searchQuery = ""
                                activeSearchField = null
                            } else {
                                onCompose()
                            }
                        },
                        backdrop = listBackdrop,
                        hazeState = screenHaze,
                        size = 46.dp,
                        iconSize = 20.dp,
                        iconTint = colors.label
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryPillStrip(
    selected: MailCategory,
    onSelect: (MailCategory) -> Unit
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MailCategory.entries.forEach { cat ->
            val active = selected == cat
            val weightAnim by animateFloatAsState(
                targetValue = if (active) 2.35f else 1f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f),
                label = "cat_w_${cat.name}"
            )
            val bgAnim by animateColorAsState(
                targetValue = when {
                    active && cat == MailCategory.ALL -> colors.label
                    active -> cat.tint
                    colors.isDark -> Color(0xFF1C1C1E)
                    else -> Color(0xFFE5E5EA)
                },
                label = "cat_bg_${cat.name}"
            )
            val fg = when {
                active && cat == MailCategory.ALL -> if (colors.isDark) Color.Black else Color.White
                active -> Color.White
                else -> colors.secondaryLabel
            }

            Row(
                modifier = Modifier
                    .weight(weightAnim)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(bgAnim)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(cat)
                    }
                    .padding(horizontal = if (active) 12.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = categoryIcon(cat),
                    contentDescription = cat.label,
                    tint = fg,
                    modifier = Modifier.size(17.dp)
                )
                if (active) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = cat.label,
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun categoryIcon(cat: MailCategory): ImageVector = when (cat) {
    MailCategory.ALL -> Icons.Rounded.Mail
    MailCategory.PRIMARY -> Icons.Rounded.Person
    MailCategory.TRANSACTIONS -> Icons.Rounded.ShoppingCart
    MailCategory.UPDATES -> Icons.Rounded.Forum
    MailCategory.PROMOTIONS -> Icons.Rounded.Campaign
}

@Composable
private fun PriorityCard(
    items: List<MailItem>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpen: (MailItem) -> Unit
) {
    val colors = LocalAppColors.current
    val cardBrush = if (colors.isDark) {
        Brush.linearGradient(
            listOf(Color(0xFF281F2D), Color(0xFF1A1E2B), Color(0xFF162034))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFFF9F3FA), Color(0xFFF2F6FF))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBrush)
            .border(0.75.dp, colors.separator, RoundedCornerShape(24.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFBF5AF2), modifier = Modifier.size(16.dp))
                Text(
                    text = "PRIORITY · ${items.size}",
                    fontFamily = IosFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = colors.secondaryLabel
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.secondaryLabel,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items.forEach { pm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(pm) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(pm.avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(pm.initials, fontFamily = IosFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pm.senderName,
                                fontFamily = IosFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = colors.label,
                                maxLines = 1
                            )
                            Text(
                                text = pm.prioritySummary ?: pm.snippet,
                                fontFamily = IosFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                                color = colors.secondaryLabel,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleMailRow(
    item: MailItem,
    selectMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onToggleRead: () -> Unit,
    onTrash: () -> Unit
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val offsetX = remember { Animatable(0f) }
    val thresholdPx = with(density) { 108.dp.toPx() }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val rowBg = when {
        selected -> colors.blue.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
        pressed -> if (colors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
        colors.isDark -> Color(0xFF000000)
        else -> Color(0xFFFFFFFF)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (offsetX.value > 4f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF0A84FF))
                    .padding(start = 22.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    imageVector = if (item.isUnread) Icons.Rounded.MarkEmailRead else Icons.Rounded.MarkEmailUnread,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else if (offsetX.value < -4f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFFFF3B30))
                    .padding(end = 22.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(rowBg)
                .pointerInput(selectMode, item.id) {
                    if (selectMode) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, delta ->
                            val next = (offsetX.value + delta).coerceIn(-thresholdPx * 1.4f, thresholdPx * 1.4f)
                            scope.launch { offsetX.snapTo(next) }
                        },
                        onDragEnd = {
                            val cur = offsetX.value
                            scope.launch {
                                when {
                                    cur >= thresholdPx -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleRead()
                                    }
                                    cur <= -thresholdPx -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onTrash()
                                    }
                                }
                                offsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 400f))
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 400f)) }
                        }
                    )
                }
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier.width(20.dp).padding(top = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectMode) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.blue else Color.Transparent)
                                .border(1.5.dp, if (selected) colors.blue else colors.tertiaryLabel, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                    } else if (item.isUnread) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(colors.blue))
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 11.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(item.avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.initials,
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.senderName,
                            fontFamily = IosFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            letterSpacing = (-0.41).sp,
                            color = colors.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (item.isFlagged) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, tint = Color(0xFFFF9F0A), modifier = Modifier.size(13.dp))
                            }
                            if (item.hasAttachments) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = colors.tertiaryLabel, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = item.timestampLabel,
                                fontFamily = IosFontFamily,
                                fontSize = 14.5.sp,
                                color = colors.secondaryLabel
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.quaternaryLabel,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.subject,
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        letterSpacing = (-0.24).sp,
                        color = colors.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.snippet,
                        fontFamily = IosFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        letterSpacing = (-0.24).sp,
                        color = colors.secondaryLabel,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(start = 32.dp),
                thickness = 0.5.dp,
                color = colors.separator
            )
        }
    }
}
