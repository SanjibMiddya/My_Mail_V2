package com.mail.my

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import androidx.navigation3.runtime.NavEntry
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SampleMailData
import com.mail.my.data.model.SearchScope
import com.mail.my.data.model.ThemeMode
import com.mail.my.ui.screens.AppleMailConversationRow
import com.mail.my.ui.screens.ComposeSheet
import com.mail.my.ui.screens.InboxScreen
import com.mail.my.ui.screens.MailboxesScreen
import com.mail.my.ui.screens.SettingsSheet
import com.mail.my.ui.screens.ThreadReaderScreen
import com.mail.my.ui.screens.WelcomeScreen
import com.mail.my.ui.screens.welcomeWaveRevealEffect
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.GlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.GlasmioToolbarContactRow
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.rememberDetachedSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.rememberGlasmioMenuAnchorState
import io.github.neoruaa.glasmio.glass.rememberSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.configureGlassDynamicRange
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioFloatingSearch
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderGroup
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderScrollState
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderSpec
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBackMenu
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationScaffold
import io.github.neoruaa.glasmio.scaffold.GlasmioPageTitle
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavDisplay
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavHeaderMotion
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioSearchTransition
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomToolbar
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost
import io.github.neoruaa.glasmio.ui.GlasmioToastHost
import io.github.neoruaa.glasmio.ui.rememberGlasmioToastHostState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ROUTE_MAILBOXES = "mailboxes"
private const val ROUTE_INBOX = "inbox"
private const val ROUTE_READER_PREFIX = "reader:"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        requestHighestRefreshRate()

        setContent {
            MyMailGlasmioApp(
                onWindowConfig = { dark, hdr ->
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
                    runCatching { configureGlassDynamicRange(window, hdr) }
                }
            )
        }
    }

    private fun requestHighestRefreshRate() {
        runCatching {
            val activeDisplay = window.decorView.display ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (window.attributes.preferredDisplayModeId != bestMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }
}

@Composable
private fun MyMailGlasmioApp(onWindowConfig: (isDark: Boolean, hdrEnabled: Boolean) -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current

    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    var glassDiffusion by remember { mutableFloatStateOf(0.5f) }
    var progressiveTopBarBlur by remember { mutableStateOf(false) }
    var reduceTransparency by remember { mutableStateOf(false) }
    var hdrEffects by remember { mutableStateOf(false) }

    SideEffect { onWindowConfig(isDark, hdrEffects && !reduceTransparency) }

    val sfSymbolTypeface = remember(context.applicationContext) {
        runCatching { ResourcesCompat.getFont(context.applicationContext, R.font.sf_pro) }.getOrNull()
    }
    val sfFontFamily = remember {
        runCatching { FontFamily(Font(R.font.sf_pro)) }.getOrDefault(FontFamily.Default)
    }
    val typography = remember(sfFontFamily) { glasmioTypography(sfFontFamily) }
    val colorScheme = remember(isDark) {
        glasmioColorScheme(
            isDark = isDark,
            accent = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
        )
    }
    val appearance = remember(glassDiffusion, reduceTransparency) {
        GlassAppearance(
            liquidGlassEnabled = !reduceTransparency,
            reduceTransparency = reduceTransparency,
            glassDiffusion = glassDiffusion
        )
    }

    // Welcome overlay state
    var showWelcome by remember { mutableStateOf(true) }
    var revealingWelcome by remember { mutableStateOf(false) }
    var welcomeRevealOriginPx by remember { mutableStateOf<Offset?>(null) }
    val welcomeRevealAnim = remember { Animatable(0f) }

    // True Glasmio Navigation 3 BackStack: starts on Mailboxes -> All Inboxes (just like Apple Mail!)
    val backStack = remember { mutableStateListOf(ROUTE_MAILBOXES, ROUTE_INBOX) }
    val currentRoute = backStack.lastOrNull() ?: ROUTE_MAILBOXES
    val headerMotion = remember { GlasmioNavHeaderMotion(ROUTE_INBOX) }
    val collapseMap = remember { mutableStateMapOf<String, Float>() }

    // Mail state
    var activeMailboxTitle by remember { mutableStateOf("All Inboxes") }
    var activeMailboxFilter by remember { mutableStateOf("all_inboxes") }
    var activeCategory by remember { mutableStateOf(MailCategory.ALL) }
    var unreadFilterOn by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var messages by remember { mutableStateOf(SampleMailData.initialMessages) }

    // Floating Search state (exact Glasmio sample wiring!)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var searchScope by remember { mutableStateOf(SearchScope.ALL) }
    var searchSourceBounds by remember { mutableStateOf<Rect?>(null) }
    val searchTransition = rememberGlasmioSearchTransition(searchOpen)

    // Menus, Sheets & Dialogs
    val inboxMenuAnchor = rememberGlasmioMenuAnchorState()
    val mailboxesMenuAnchor = rememberGlasmioMenuAnchorState()
    var inboxMenuOpen by remember { mutableStateOf(false) }
    var mailboxesMenuOpen by remember { mutableStateOf(false) }
    var showCompose by remember { mutableStateOf(false) }
    var composeReplyTo by remember { mutableStateOf("") }
    var composeReplySubj by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var confirmTrashMessageId by remember { mutableStateOf<String?>(null) }

    val filteredMailboxMessages = remember(messages, activeMailboxFilter) {
        when {
            activeMailboxFilter == "all_inboxes" -> messages.filter { it.folderName == "Inbox" }
            activeMailboxFilter == "unread" -> messages.filter { it.isUnread }
            activeMailboxFilter == "flagged" -> messages.filter { it.isFlagged }
            activeMailboxFilter == "attachments" -> messages.filter { it.hasAttachments }
            activeMailboxFilter.startsWith("folder:") -> {
                val parts = activeMailboxFilter.split(":")
                val accId = parts.getOrNull(1).orEmpty()
                val folder = parts.getOrNull(2).orEmpty()
                messages.filter { it.accountId == accId && it.folderName.equals(folder, ignoreCase = true) }
            }
            else -> messages
        }
    }

    val searchMatches = remember(messages, searchQuery.text, searchScope) {
        val q = searchQuery.text.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else messages.filter { m ->
            when (searchScope) {
                SearchScope.FROM -> m.senderName.lowercase().contains(q) || m.senderEmail.lowercase().contains(q)
                SearchScope.SUBJECT -> m.subject.lowercase().contains(q)
                SearchScope.BODY -> m.body.lowercase().contains(q) || m.snippet.lowercase().contains(q)
                SearchScope.ALL -> m.senderName.lowercase().contains(q) ||
                    m.senderEmail.lowercase().contains(q) ||
                    m.subject.lowercase().contains(q) ||
                    m.body.lowercase().contains(q)
            }
        }
    }

    val toastHost = rememberGlasmioToastHostState()

    val toggleRead: (String) -> Unit = { id ->
        messages = messages.map { if (it.id == id) it.copy(isUnread = !it.isUnread) else it }
        toastHost.show(
            title = "Updated Read Status",
            icon = { SfIcon("envelope.open", null, tint = GlasmioTheme.colors.accent) }
        )
    }
    val toggleFlag: (String) -> Unit = { id ->
        messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it }
        toastHost.show(
            title = "Flag Updated",
            icon = { SfIcon("flag.fill", null, tint = Color(0xFFFF9500)) }
        )
    }
    val trashMessage: (String) -> Unit = { id ->
        messages = messages.filterNot { it.id == id }
        if (currentRoute == "$ROUTE_READER_PREFIX$id" && backStack.size > 1) {
            backStack.removeLastOrNull()
        }
        toastHost.show(
            title = "Moved to Trash",
            icon = { SfIcon("trash.fill", null, tint = GlasmioTheme.colors.destructive) }
        )
    }
    val triggerSync: () -> Unit = {
        if (!isRefreshing) {
            scope.launch {
                isRefreshing = true
                delay(850L)
                isRefreshing = false
            }
        }
    }
    val openReader: (MailItem) -> Unit = { msg ->
        messages = messages.map { if (it.id == msg.id) it.copy(isUnread = false) else it }
        val key = "$ROUTE_READER_PREFIX${msg.id}"
        if (backStack.lastOrNull() != key) {
            backStack.add(key)
        }
    }
    val openReply: (MailItem) -> Unit = { msg ->
        composeReplyTo = msg.senderEmail
        composeReplySubj = if (msg.subject.startsWith("Re:", ignoreCase = true)) msg.subject else "Re: ${msg.subject}"
        showCompose = true
    }

    val launchWelcomeReveal: (Offset) -> Unit = { origin ->
        if (!revealingWelcome) {
            welcomeRevealOriginPx = origin
            scope.launch {
                if (backStack.lastOrNull() != ROUTE_INBOX) {
                    backStack.clear()
                    backStack.add(ROUTE_MAILBOXES)
                    backStack.add(ROUTE_INBOX)
                }
                revealingWelcome = true
                welcomeRevealAnim.snapTo(0f)
                welcomeRevealAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1280, easing = LinearEasing)
                )
                showWelcome = false
                revealingWelcome = false
                welcomeRevealAnim.snapTo(0f)
            }
        }
    }

    // Glasmio 0.1.8 Official Acyclic Backdrop Graph (exact sample/MainActivity.kt hierarchy!):
    // navigationBackdrop is recorded EXCLUSIVELY by GlasmioNavigationScaffold around the page body.
    // FloatingSearch, BottomBar, TextSelectionHost & Modals sit OUTSIDE -> ZERO cyclic feedback crash!
    val navigationBackdrop = rememberLayerBackdrop()
    val bottomBackdrop = rememberSharedGlassBackdrop(navigationBackdrop, navigationBackdrop)
    val modalBackdrop = rememberDetachedSharedGlassBackdrop(bottomBackdrop) { true }

    val routeTitle: (String) -> String = { key ->
        when {
            key == ROUTE_MAILBOXES -> "Mailboxes"
            key == ROUTE_INBOX -> activeMailboxTitle
            key.startsWith(ROUTE_READER_PREFIX) -> {
                val id = key.removePrefix(ROUTE_READER_PREFIX)
                messages.firstOrNull { it.id == id }?.senderName ?: "Message"
            }
            else -> "Mail"
        }
    }

    GlasmioIconProvider(symbolTypeface = sfSymbolTypeface) {
        GlasmioTheme(
            isDark = isDark,
            colorScheme = colorScheme,
            typography = typography,
            appearance = appearance
        ) {
            val colors = GlasmioTheme.colors
            val topBarEffect = if (progressiveTopBarBlur) {
                GlasmioTopBarEffect.ProgressiveBlur
            } else {
                GlasmioTopBarEffect.UIKit
            }

            CompositionLocalProvider(
                LocalGlasmioTopBarEffect provides topBarEffect,
                LocalBlurBackdrop provides modalBackdrop
            ) {
                Box(Modifier.fillMaxSize()) {
                    GlasmioTextSelectionHost(backdrop = navigationBackdrop) {
                        GlasmioFloatingSearch(
                            active = searchOpen,
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearch = {},
                            onDismiss = {
                                searchOpen = false
                                searchQuery = TextFieldValue("")
                            },
                            placeholder = "Search Mail",
                            cancelLabel = "Cancel",
                            backdrop = navigationBackdrop,
                            handleBack = true,
                            transition = searchTransition,
                            sourceBoundsInWindow = searchSourceBounds,
                            glassFusion = true,
                            results = { resPadding ->
                                LazyColumn(
                                    flingBehavior = rememberGlasmioFlingBehavior(),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        top = resPadding.calculateTopPadding() + 10.dp,
                                        bottom = resPadding.calculateBottomPadding() + 16.dp
                                    )
                                ) {
                                    item(key = "search_scopes") {
                                        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                            GlasmioSegmentedControl(
                                                items = SearchScope.entries.map { it to it.label },
                                                selected = searchScope,
                                                onSelected = { searchScope = it },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    if (searchMatches.isEmpty()) {
                                        item(key = "search_empty") {
                                            GlasmioContentUnavailableView(
                                                GlasmioContentUnavailableConfiguration.search(
                                                    text = "No Results",
                                                    secondaryText = "Try searching by sender, subject, or keyword."
                                                )
                                            )
                                        }
                                    } else {
                                        items(searchMatches.size, key = { searchMatches[it].id }) { idx ->
                                            val msg = searchMatches[idx]
                                            AppleMailConversationRow(
                                                item = msg,
                                                selectMode = false,
                                                selected = false,
                                                showTopSeparator = idx > 0,
                                                onClick = {
                                                    searchOpen = false
                                                    searchQuery = TextFieldValue("")
                                                    openReader(msg)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        ) {
                            GlasmioNavigationBackMenu(
                                backStack = backStack,
                                pageTitle = routeTitle,
                                onBackStackChange = { retained ->
                                    if (retained.size < backStack.size) {
                                        backStack.subList(retained.size, backStack.size).clear()
                                    }
                                },
                                backdrop = navigationBackdrop,
                                pageIcon = { key ->
                                    when {
                                        key == ROUTE_MAILBOXES -> "tray.2"
                                        key == ROUTE_INBOX -> "tray.full"
                                        else -> "envelope"
                                    }
                                }
                            ) { backAction ->
                                GlasmioNavigationScaffold(
                                    contentBackdrop = navigationBackdrop,
                                    motion = headerMotion,
                                    header = { entryKey ->
                                        val key = entryKey as String
                                        val scrollState = remember(key) {
                                            GlasmioHeaderScrollState(
                                                collapseProgress = { collapseMap[key] ?: if (key.startsWith(ROUTE_READER_PREFIX)) 1f else 0f }
                                            )
                                        }
                                        val leadingGroups = if (key == ROUTE_MAILBOXES) {
                                            emptyList()
                                        } else {
                                            listOf(GlasmioHeaderGroup("nav", listOf(backAction(key))))
                                        }
                                        val trailingGroups = when {
                                            key == ROUTE_MAILBOXES -> listOf(
                                                GlasmioHeaderGroup(
                                                    key = "mailboxes_actions",
                                                    actions = listOf(
                                                        GlasmioHeaderAction(
                                                            key = "mbx.more",
                                                            visualKey = "ellipsis",
                                                            contentDescription = "More options",
                                                            onClick = { mailboxesMenuOpen = true },
                                                            menuAnchor = mailboxesMenuAnchor
                                                        ) { SfIcon("ellipsis", null) }
                                                    )
                                                )
                                            )
                                            key == ROUTE_INBOX -> listOf(
                                                GlasmioHeaderGroup(
                                                    key = "inbox_actions",
                                                    actions = listOf(
                                                        GlasmioHeaderAction(
                                                            key = "inbox.select",
                                                            visualKey = if (selectMode) "checkmark" else "checklist",
                                                            contentDescription = if (selectMode) "Done" else "Select",
                                                            onClick = {
                                                                selectMode = !selectMode
                                                                selectedIds = emptySet()
                                                            }
                                                        ) {
                                                            SfIcon(
                                                                systemName = if (selectMode) "checkmark" else "checklist",
                                                                contentDescription = null,
                                                                tint = if (selectMode) colors.accent else colors.content
                                                            )
                                                        },
                                                        GlasmioHeaderAction(
                                                            key = "inbox.more",
                                                            visualKey = "ellipsis",
                                                            contentDescription = "More options",
                                                            onClick = { inboxMenuOpen = true },
                                                            menuAnchor = inboxMenuAnchor
                                                        ) { SfIcon("ellipsis", null) }
                                                    )
                                                )
                                            )
                                            key.startsWith(ROUTE_READER_PREFIX) -> {
                                                val msgId = key.removePrefix(ROUTE_READER_PREFIX)
                                                val msg = messages.firstOrNull { it.id == msgId }
                                                val flagged = msg?.isFlagged == true
                                                listOf(
                                                    GlasmioHeaderGroup(
                                                        key = "reader_actions",
                                                        actions = listOf(
                                                            GlasmioHeaderAction(
                                                                key = "reader.flag",
                                                                visualKey = if (flagged) "flag.fill" else "flag",
                                                                contentDescription = if (flagged) "Unflag" else "Flag",
                                                                onClick = { if (msg != null) toggleFlag(msg.id) }
                                                            ) {
                                                                SfIcon(
                                                                    systemName = if (flagged) "flag.fill" else "flag",
                                                                    contentDescription = null,
                                                                    tint = if (flagged) Color(0xFFFF9500) else colors.content
                                                                )
                                                            }
                                                        )
                                                    )
                                                )
                                            }
                                            else -> emptyList()
                                        }
                                        GlasmioHeaderSpec(
                                            title = routeTitle(key),
                                            leading = leadingGroups,
                                            trailing = trailingGroups,
                                            scrollState = scrollState
                                        )
                                    },
                                    bottomBar = {
                                        val searchMorph = searchTransition.progressState.value.coerceIn(0f, 1f)
                                        if (!searchOpen || searchMorph < 0.99f) {
                                            GlasmioBackdropProvider(bottomBackdrop) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .fillMaxWidth()
                                                        .navigationBarsPadding()
                                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                                        .graphicsLayer {
                                                            alpha = (1f - searchMorph).coerceIn(0f, 1f)
                                                            val s = 1f - 0.06f * searchMorph
                                                            scaleX = s
                                                            scaleY = s
                                                            transformOrigin = TransformOrigin(
                                                                if (layoutDirection == LayoutDirection.Rtl) 0f else 1f,
                                                                1f
                                                            )
                                                        }
                                                ) {
                                                    when {
                                                        currentRoute == ROUTE_MAILBOXES -> {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text(
                                                                    text = "Updated Just Now",
                                                                    style = IosTypography.footnote,
                                                                    color = colors.secondaryContent,
                                                                    modifier = Modifier.padding(start = 6.dp)
                                                                )
                                                                GlasmioIconButton(
                                                                    onClick = {
                                                                        composeReplyTo = ""
                                                                        composeReplySubj = ""
                                                                        showCompose = true
                                                                    },
                                                                    backdrop = bottomBackdrop
                                                                ) {
                                                                    SfIcon("square.and.pencil", "Compose")
                                                                }
                                                            }
                                                        }

                                                        currentRoute == ROUTE_INBOX && selectMode -> {
                                                            GlasmioToolbarContactRow(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                backdrop = bottomBackdrop
                                                            ) {
                                                                GlasmioButton(
                                                                    onClick = {
                                                                        selectedIds.forEach(toggleRead)
                                                                        selectMode = false
                                                                        selectedIds = emptySet()
                                                                    },
                                                                    modifier = Modifier.weight(1f),
                                                                    backdrop = bottomBackdrop,
                                                                    enabled = selectedIds.isNotEmpty()
                                                                ) { Text("Mark Read") }

                                                                GlasmioButton(
                                                                    onClick = {
                                                                        selectedIds.forEach(toggleFlag)
                                                                        selectMode = false
                                                                        selectedIds = emptySet()
                                                                    },
                                                                    modifier = Modifier.weight(1f),
                                                                    backdrop = bottomBackdrop,
                                                                    enabled = selectedIds.isNotEmpty()
                                                                ) { Text("Flag") }

                                                                GlasmioButton(
                                                                    onClick = {
                                                                        selectedIds.forEach(trashMessage)
                                                                        selectMode = false
                                                                        selectedIds = emptySet()
                                                                    },
                                                                    modifier = Modifier.weight(1f),
                                                                    backdrop = bottomBackdrop,
                                                                    destructive = true,
                                                                    enabled = selectedIds.isNotEmpty()
                                                                ) { Text("Trash") }
                                                            }
                                                        }

                                                        currentRoute == ROUTE_INBOX -> {
                                                            // Native Glasmio C++ CASDF Fused Bottom Toolbar!
                                                            GlasmioToolbarContactRow(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                backdrop = bottomBackdrop
                                                            ) {
                                                                GlasmioIconButton(
                                                                    onClick = { unreadFilterOn = !unreadFilterOn },
                                                                    backdrop = bottomBackdrop,
                                                                    emphasis = if (unreadFilterOn) GlassEmphasis.Prominent else GlassEmphasis.Regular
                                                                ) {
                                                                    SfIcon(
                                                                        systemName = "line.3.horizontal.decrease",
                                                                        contentDescription = "Filter unread",
                                                                        tint = if (unreadFilterOn) Color.White else colors.content
                                                                    )
                                                                }

                                                                GlasmioButton(
                                                                    onClick = { searchOpen = true },
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .onGloballyPositioned { searchSourceBounds = it.boundsInWindow() },
                                                                    backdrop = bottomBackdrop
                                                                ) {
                                                                    SfIcon(
                                                                        systemName = "magnifyingglass",
                                                                        contentDescription = null,
                                                                        size = 16.dp,
                                                                        tint = colors.secondaryContent
                                                                    )
                                                                    Spacer(Modifier.width(8.dp))
                                                                    Text(
                                                                        text = "Search",
                                                                        style = IosTypography.body,
                                                                        color = colors.secondaryContent
                                                                    )
                                                                }

                                                                GlasmioIconButton(
                                                                    onClick = {
                                                                        composeReplyTo = ""
                                                                        composeReplySubj = ""
                                                                        showCompose = true
                                                                    },
                                                                    backdrop = bottomBackdrop
                                                                ) {
                                                                    SfIcon("square.and.pencil", "Compose")
                                                                }
                                                            }
                                                        }

                                                        currentRoute.startsWith(ROUTE_READER_PREFIX) -> {
                                                            val msgId = currentRoute.removePrefix(ROUTE_READER_PREFIX)
                                                            val msg = messages.firstOrNull { it.id == msgId }
                                                            if (msg != null) {
                                                                GlasmioBottomToolbar(
                                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                                    backdrop = bottomBackdrop
                                                                ) {
                                                                    GlasmioIconButton(
                                                                        onClick = { confirmTrashMessageId = msg.id },
                                                                        backdrop = bottomBackdrop,
                                                                        sampleBackdrop = false
                                                                    ) {
                                                                        SfIcon("trash", "Trash", tint = colors.destructive)
                                                                    }
                                                                    Spacer(Modifier.weight(1f))
                                                                    GlasmioIconButton(
                                                                        onClick = { toggleFlag(msg.id) },
                                                                        backdrop = bottomBackdrop,
                                                                        sampleBackdrop = false
                                                                    ) {
                                                                        SfIcon(
                                                                            systemName = if (msg.isFlagged) "flag.fill" else "flag",
                                                                            contentDescription = "Flag",
                                                                            tint = if (msg.isFlagged) Color(0xFFFF9500) else colors.content
                                                                        )
                                                                    }
                                                                    Spacer(Modifier.weight(1f))
                                                                    GlasmioIconButton(
                                                                        onClick = { openReply(msg) },
                                                                        backdrop = bottomBackdrop,
                                                                        sampleBackdrop = false
                                                                    ) {
                                                                        SfIcon("arrowshape.turn.up.left", "Reply", tint = colors.accent)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                ) { headerPadding ->
                                    GlasmioNavDisplay(
                                        backStack = backStack,
                                        motion = headerMotion,
                                        modifier = Modifier.fillMaxSize(),
                                        swipeBackEnabled = !showWelcome && !searchOpen && !showCompose && !showSettings,
                                        onBack = {
                                            if (backStack.size > 1) backStack.removeLastOrNull()
                                        }
                                    ) { entryKey ->
                                        NavEntry(key = entryKey, contentKey = entryKey) {
                                            Box(Modifier.fillMaxSize()) {
                                                when {
                                                    entryKey == ROUTE_MAILBOXES -> {
                                                        MailboxesScreen(
                                                            accounts = SampleMailData.accounts,
                                                            messages = messages,
                                                            headerPadding = headerPadding,
                                                            bottomBarHeight = 76.dp,
                                                            onCollapseChanged = { collapseMap[entryKey] = it },
                                                            onSelectMailbox = { title, filterKey ->
                                                                activeMailboxTitle = title
                                                                activeMailboxFilter = filterKey
                                                                selectMode = false
                                                                selectedIds = emptySet()
                                                                if (backStack.lastOrNull() != ROUTE_INBOX) {
                                                                    backStack.add(ROUTE_INBOX)
                                                                }
                                                            }
                                                        )
                                                    }

                                                    entryKey == ROUTE_INBOX -> {
                                                        InboxScreen(
                                                            title = activeMailboxTitle,
                                                            messages = filteredMailboxMessages,
                                                            activeCategory = activeCategory,
                                                            onSelectCategory = { activeCategory = it },
                                                            unreadFilterOn = unreadFilterOn,
                                                            selectMode = selectMode,
                                                            selectedIds = selectedIds,
                                                            onToggleSelectId = { id ->
                                                                selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                                                            },
                                                            isRefreshing = isRefreshing,
                                                            onRefresh = triggerSync,
                                                            headerPadding = headerPadding,
                                                            bottomBarHeight = 82.dp,
                                                            onCollapseChanged = { collapseMap[entryKey] = it },
                                                            onOpenMessage = openReader,
                                                            onReplyMessage = openReply,
                                                            onToggleRead = toggleRead,
                                                            onToggleFlag = toggleFlag,
                                                            onTrash = trashMessage
                                                        )
                                                    }

                                                    entryKey.startsWith(ROUTE_READER_PREFIX) -> {
                                                        val id = entryKey.removePrefix(ROUTE_READER_PREFIX)
                                                        val msg = messages.firstOrNull { it.id == id }
                                                        if (msg != null) {
                                                            ThreadReaderScreen(
                                                                message = msg,
                                                                headerPadding = headerPadding,
                                                                bottomBarHeight = 86.dp,
                                                                onCollapseChanged = { collapseMap[entryKey] = it }
                                                            )
                                                        }
                                                    }
                                                }
                                                // Native Glasmio inline title synced with GlasmioNavigationScaffold!
                                                GlasmioPageTitle(entryKey)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Toolbar-anchored C++ SDF Cascading Menu for Inbox •••
                    if (inboxMenuOpen) {
                        GlasmioCascadingMenu(
                            anchorBounds = inboxMenuAnchor.bounds,
                            menuAnchorState = inboxMenuAnchor,
                            expandFromAnchor = Alignment.End,
                            title = "Mailbox Options",
                            expandedDescription = "Mailbox actions",
                            collapsedDescription = "Close",
                            onDismiss = { inboxMenuOpen = false },
                            headerActions = listOf(
                                GlasmioCascadingMenuItem("Sync", systemName = "arrow.clockwise", onClick = triggerSync),
                                GlasmioCascadingMenuItem(
                                    title = "Read All",
                                    systemName = "envelope.open",
                                    onClick = {
                                        messages = messages.map { it.copy(isUnread = false) }
                                        toastHost.show(
                                            title = "All Marked as Read",
                                            icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
                                        )
                                    }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = if (isDark) "Light" else "Dark",
                                    systemName = if (isDark) "sun.max" else "moon",
                                    onClick = {
                                        val next = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                        themeMode = next
                                        toastHost.show(
                                            title = if (next == ThemeMode.DARK) "Dark Mode" else "Light Mode",
                                            icon = { SfIcon(if (next == ThemeMode.DARK) "moon" else "sun.max", null, tint = colors.accent) }
                                        )
                                    }
                                )
                            ),
                            items = listOf(
                                GlasmioCascadingMenuItem(
                                    title = "Quick Filter",
                                    systemName = "line.3.horizontal.decrease",
                                    children = listOf(
                                        GlasmioCascadingMenuItem(
                                            title = "All Mail",
                                            systemName = "tray.full",
                                            checked = !unreadFilterOn && activeCategory == MailCategory.ALL,
                                            onClick = {
                                                activeCategory = MailCategory.ALL
                                                unreadFilterOn = false
                                            }
                                        ),
                                        GlasmioCascadingMenuItem(
                                            title = "Unread Only",
                                            systemName = "envelope.badge",
                                            checked = unreadFilterOn,
                                            onClick = { unreadFilterOn = !unreadFilterOn }
                                        ),
                                        GlasmioCascadingMenuItem(
                                            title = "Primary",
                                            systemName = "person.fill",
                                            checked = activeCategory == MailCategory.PRIMARY,
                                            onClick = { activeCategory = MailCategory.PRIMARY }
                                        ),
                                        GlasmioCascadingMenuItem(
                                            title = "Transactions",
                                            systemName = "cart.fill",
                                            checked = activeCategory == MailCategory.TRANSACTIONS,
                                            onClick = { activeCategory = MailCategory.TRANSACTIONS }
                                        )
                                    )
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Settings",
                                    systemName = "gearshape",
                                    separatorBefore = true,
                                    onClick = { showSettings = true }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Replay Welcome",
                                    systemName = "sparkles",
                                    onClick = {
                                        revealingWelcome = false
                                        showWelcome = true
                                    }
                                )
                            )
                        )
                    }

                    // Toolbar-anchored C++ SDF Menu for Mailboxes •••
                    if (mailboxesMenuOpen) {
                        GlasmioCascadingMenu(
                            anchorBounds = mailboxesMenuAnchor.bounds,
                            menuAnchorState = mailboxesMenuAnchor,
                            expandFromAnchor = Alignment.End,
                            title = "Mailboxes",
                            expandedDescription = "Mailbox actions",
                            collapsedDescription = "Close",
                            onDismiss = { mailboxesMenuOpen = false },
                            items = listOf(
                                GlasmioCascadingMenuItem(
                                    title = "Settings",
                                    systemName = "gearshape",
                                    onClick = { showSettings = true }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Replay Welcome",
                                    systemName = "sparkles",
                                    separatorBefore = true,
                                    onClick = {
                                        revealingWelcome = false
                                        showWelcome = true
                                    }
                                )
                            )
                        )
                    }

                    // Native Glasmio Sheets & Alert Dialogs
                    ComposeSheet(
                        visible = showCompose,
                        initialTo = composeReplyTo,
                        initialSubject = composeReplySubj,
                        onDismiss = { showCompose = false },
                        onSend = { to, subj, body, scheduled ->
                            val newItem = MailItem(
                                id = "sent_${System.currentTimeMillis()}",
                                accountId = "acc_work",
                                folderName = "Sent",
                                senderName = "Me",
                                senderEmail = "work@mymail.app",
                                toEmails = to.ifBlank { "recipient@example.com" },
                                subject = subj,
                                snippet = body.ifBlank { "(No content)" },
                                body = body.ifBlank { "(No content)" },
                                timestampLabel = if (scheduled) "Scheduled" else "Just now",
                                isUnread = false
                            )
                            messages = listOf(newItem) + messages
                            showCompose = false
                            toastHost.show(
                                title = if (scheduled) "Message Scheduled" else "Message Sent",
                                body = newItem.subject,
                                icon = { SfIcon("paperplane.fill", null, tint = colors.accent) }
                            )
                        }
                    )

                    SettingsSheet(
                        visible = showSettings,
                        themeMode = themeMode,
                        onThemeModeChange = { themeMode = it },
                        glassDiffusion = glassDiffusion,
                        onGlassDiffusionChange = { glassDiffusion = it },
                        progressiveTopBarBlur = progressiveTopBarBlur,
                        onProgressiveTopBarBlurChange = { progressiveTopBarBlur = it },
                        reduceTransparency = reduceTransparency,
                        onReduceTransparencyChange = { reduceTransparency = it },
                        hdrEffects = hdrEffects,
                        onHdrEffectsChange = { hdrEffects = it },
                        onReplayWelcome = {
                            revealingWelcome = false
                            showWelcome = true
                        },
                        onDismiss = { showSettings = false }
                    )

                    GlasmioAlertDialog(
                        visible = confirmTrashMessageId != null,
                        onDismissRequest = { confirmTrashMessageId = null },
                        title = "Move to Trash?",
                        message = "This conversation will be moved out of your inbox.",
                        buttons = listOf(
                            GlasmioAlertButtonSpec("Cancel", { confirmTrashMessageId = null }, GlasmioAlertButtonRole.Cancel),
                            GlasmioAlertButtonSpec(
                                label = "Trash",
                                onClick = {
                                    val target = confirmTrashMessageId
                                    confirmTrashMessageId = null
                                    if (target != null) trashMessage(target)
                                },
                                role = GlasmioAlertButtonRole.Destructive
                            )
                        )
                    )

                    // Welcome Overlay dissolving smoothly into the stationary GlasmioNavigationScaffold!
                    if (showWelcome) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .welcomeWaveRevealEffect(
                                    revealProgress = welcomeRevealAnim.value,
                                    originPx = welcomeRevealOriginPx,
                                    isDark = isDark
                                )
                        ) {
                            WelcomeScreen(
                                isDark = isDark,
                                onEnterInboxFromOrigin = { origin -> launchWelcomeReveal(origin) }
                            )
                        }
                    }

                    GlasmioToastHost(toastHost)
                }
            }
        }
    }
}
