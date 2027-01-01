package com.mail.my

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SampleMailData
import com.mail.my.data.model.SearchScope
import com.mail.my.data.model.ThemeMode
import com.mail.my.ui.screens.ComposeSheet
import com.mail.my.ui.screens.GlassMaterialStudioScreen
import com.mail.my.ui.screens.GlasmioMailRow
import com.mail.my.ui.screens.InboxScreen
import com.mail.my.ui.screens.MailboxesScreen
import com.mail.my.ui.screens.SettingsScreen
import com.mail.my.ui.screens.ThreadReaderScreen
import com.mail.my.ui.screens.WelcomeScreen
import com.mail.my.ui.screens.welcomeWaveRevealEffect
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.GlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.GlasmioToolbarContactRow
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.rememberDetachedSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.rememberGlasmioMenuAnchorState
import io.github.neoruaa.glasmio.glass.rememberSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.LocalGlassAdaptiveLuminanceRange
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.configureGlassDynamicRange
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationDefaults
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationScaffold
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.GlasmioFloatingSearch
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderGroup
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderScrollState
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderSpec
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBackMenu
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationLayout
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationOperation
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationScaffold
import io.github.neoruaa.glasmio.scaffold.GlasmioPageTitle
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarStyle
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationLayout
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioDecoratedNavDisplay
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavHeaderMotion
import io.github.neoruaa.glasmio.scaffold.navigation.iosPopTransitionSpec
import io.github.neoruaa.glasmio.scaffold.navigation.iosPredictivePopTransitionSpec
import io.github.neoruaa.glasmio.scaffold.navigation.iosTransitionSpec
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioAdaptiveNavigationState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioSearchTransition
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBarButtonItemBadge
import io.github.neoruaa.glasmio.ui.GlasmioBottomToolbar
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioNavigationIcon
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSidebarRow
import io.github.neoruaa.glasmio.ui.GlasmioSidebarSearchField
import io.github.neoruaa.glasmio.ui.GlasmioSidebarSectionHeader
import io.github.neoruaa.glasmio.ui.GlasmioSidebarToggleIcon
import io.github.neoruaa.glasmio.ui.GlasmioSidebarToolbar
import io.github.neoruaa.glasmio.ui.GlasmioTabBar
import io.github.neoruaa.glasmio.ui.GlasmioTabBarDefaults
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost
import io.github.neoruaa.glasmio.ui.GlasmioToastHost
import io.github.neoruaa.glasmio.ui.rememberGlasmioToastHostState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAB_INBOX = "InboxTab"
private const val TAB_MAILBOXES = "MailboxesTab"
private const val TAB_FLAGGED = "FlaggedTab"
private const val TAB_SETTINGS = "SettingsTab"
private const val TAB_SEARCH = "SearchTab"

private val ROOT_TABS = listOf(TAB_INBOX, TAB_MAILBOXES, TAB_FLAGGED, TAB_SETTINGS)

private const val ROUTE_FOLDER_PREFIX = "folder|"
private const val ROUTE_READER_PREFIX = "reader|"
private const val ROUTE_GLASS_STUDIO = "glass_studio"

private fun entryKey(route: String, tab: String) = "$route#$tab"
private fun String.routeOf() = substringBefore('#')
private fun String.tabOf() = substringAfter('#', this)

private fun AnimatedContentTransitionScope<Scene<String>>.rootTabTransition(): ContentTransform =
    fadeIn() togetherWith fadeOut()

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        requestHighestRefreshRate()

        setContent {
            MyMailPureGlasmioApp(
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
private fun MyMailPureGlasmioApp(onWindowConfig: (isDark: Boolean, hdrEnabled: Boolean) -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current
    val navigationDensity = LocalDensity.current.density

    // Glasmio 0.1.8 live appearance controls (ALL native Glasmio Demo toggles!)
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    var adaptiveGlass by remember { mutableStateOf(true) }
    var glassDiffusion by remember { mutableFloatStateOf(0.5f) }
    var progressiveTopBarBlur by remember { mutableStateOf(false) }
    var detachSearchItem by remember { mutableStateOf(true) }
    var alwaysExpandNavBar by remember { mutableStateOf(false) }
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
    val appearance = remember(adaptiveGlass, glassDiffusion, reduceTransparency) {
        GlassAppearance(
            liquidGlassEnabled = !reduceTransparency,
            reduceTransparency = reduceTransparency,
            adaptiveColorScheme = adaptiveGlass && !reduceTransparency,
            glassDiffusion = glassDiffusion
        )
    }

    // Welcome overlay state
    var showWelcome by remember { mutableStateOf(true) }
    var revealingWelcome by remember { mutableStateOf(false) }
    var welcomeRevealOriginPx by remember { mutableStateOf<Offset?>(null) }
    val welcomeRevealAnim = remember { Animatable(0f) }

    // Per-tab Navigation 3 back stacks (EXACT Glasmio sample/MainActivity.kt multi-tab model!)
    var selectedTab by remember { mutableStateOf(TAB_INBOX) }
    val tabStacks = remember {
        mapOf(
            TAB_INBOX to mutableStateListOf(entryKey(TAB_INBOX, TAB_INBOX)),
            TAB_MAILBOXES to mutableStateListOf(entryKey(TAB_MAILBOXES, TAB_MAILBOXES)),
            TAB_FLAGGED to mutableStateListOf(entryKey(TAB_FLAGGED, TAB_FLAGGED)),
            TAB_SETTINGS to mutableStateListOf(entryKey(TAB_SETTINGS, TAB_SETTINGS))
        )
    }
    val activeStack = tabStacks.getValue(selectedTab)
    val currentKey = activeStack.last()
    val currentRoute = currentKey.routeOf()
    val isRootRoute = currentRoute in ROOT_TABS

    val collapseMap = remember { mutableStateMapOf<String, Float>() }
    val pageScrollMap = remember { mutableStateMapOf<String, ScrollableState?>() }

    val headerMotion = remember {
        GlasmioNavHeaderMotion(currentKey) { from, to, pop ->
            val f = from as String
            val t = to as String
            if (f.tabOf() != t.tabOf()) GlasmioNavigationOperation.Tab
            else if (pop) GlasmioNavigationOperation.Pop
            else GlasmioNavigationOperation.Push
        }
    }

    // Mail state
    var messages by remember { mutableStateOf(SampleMailData.initialMessages) }
    var activeCategory by remember { mutableStateOf(MailCategory.ALL) }
    var unreadFilterOn by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var isRefreshing by remember { mutableStateOf(false) }

    // Native Floating Search state (EXACT Glasmio Demo transition!)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var searchScope by remember { mutableStateOf(SearchScope.ALL) }
    var searchSourceBounds by remember { mutableStateOf<Rect?>(null) }
    val searchTransition = rememberGlasmioSearchTransition(searchOpen)

    // Scroll-linked Navigation Bar Compaction (EXACT Glasmio Demo behavior!)
    val currentScrollState = pageScrollMap[currentKey]
    val navigationScrollState = rememberGlasmioNavigationScrollState(
        scrollState = currentScrollState,
        enabled = !alwaysExpandNavBar && !searchOpen && isRootRoute && !selectMode
    )
    LaunchedEffect(alwaysExpandNavBar, isRootRoute, selectMode) {
        if (alwaysExpandNavBar || !isRootRoute || selectMode) {
            navigationScrollState.expand()
        }
    }
    val compactProgress = navigationScrollState.compactProgress

    // Menus, Sheets, Alerts & Toasts
    val inboxMenuAnchor = rememberGlasmioMenuAnchorState()
    var inboxMenuOpen by remember { mutableStateOf(false) }
    var showCompose by remember { mutableStateOf(false) }
    var composeReplyTo by remember { mutableStateOf("") }
    var composeReplySubj by remember { mutableStateOf("") }
    var confirmTrashId by remember { mutableStateOf<String?>(null) }
    val toastHost = rememberGlasmioToastHostState()

    val unreadInboxCount = remember(messages) { messages.count { it.folderName == "Inbox" && it.isUnread } }
    val flaggedCount = remember(messages) { messages.count { it.isFlagged } }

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

    // Navigation helpers
    val selectTab: (String) -> Unit = { tab ->
        if (tab == TAB_SEARCH) {
            searchOpen = true
        } else if (tab == selectedTab) {
            val st = tabStacks.getValue(tab)
            if (st.size > 1) st.subList(1, st.size).clear()
            navigationScrollState.expand()
        } else {
            selectMode = false
            selectedIds = emptySet()
            selectedTab = tab
        }
    }
    val pushRoute: (String) -> Unit = { route ->
        val k = entryKey(route, selectedTab)
        if (activeStack.lastOrNull() != k) {
            activeStack.add(k)
        }
    }
    val popRoute: () -> Unit = {
        if (activeStack.size > 1) {
            activeStack.removeLastOrNull()
        }
    }

    // Mail actions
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
        if (currentRoute == "$ROUTE_READER_PREFIX$id") popRoute()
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
        pushRoute("$ROUTE_READER_PREFIX${msg.id}")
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
                selectedTab = TAB_INBOX
                val st = tabStacks.getValue(TAB_INBOX)
                if (st.size > 1) st.subList(1, st.size).clear()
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

    // Official Glasmio 0.1.8 Acyclic Backdrop & Adaptive Navigation Setup (verbatim sample pattern!)
    val navigationBackdrop = rememberLayerBackdrop()
    val bottomBackdrop = rememberSharedGlassBackdrop(navigationBackdrop, navigationBackdrop)
    val modalBackdrop = rememberDetachedSharedGlassBackdrop(bottomBackdrop) { true }

    val adaptiveNavigation = rememberGlasmioAdaptiveNavigationState()
    val navigationLayout = glasmioNavigationLayout()
    val topTabs = navigationLayout == GlasmioNavigationLayout.TopTabs
    val bottomBarStyle = glasmioNavigationBarStyle()
    val bottomSafeInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
    val bottomBarInsets = if (bottomBarStyle == GlasmioNavigationBarStyle.Horizontal) {
        bottomSafeInsets.only(WindowInsetsSides.Bottom)
    } else bottomSafeInsets
    val bottomBarMargin = glasmioNavigationBarBottomMargin(bottomBarInsets)
    val bottomPadding by rememberUpdatedState(
        if (topTabs) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        else bottomBarInsets.asPaddingValues().calculateBottomPadding() + bottomBarStyle.surfaceHeight + bottomBarMargin
    )

    val tabItems = remember(unreadInboxCount, flaggedCount) {
        listOf(
            GlasmioTabItem(
                key = TAB_INBOX,
                label = "Inbox",
                symbol = SfSymbol.HouseFilled,
                badge = unreadInboxCount.takeIf { it > 0 }?.let { GlasmioBarButtonItemBadge.badgeWithCount(it) }
            ),
            GlasmioTabItem(
                key = TAB_MAILBOXES,
                label = "Mailboxes",
                symbol = SfSymbol.Layers,
                badge = null
            ),
            GlasmioTabItem(
                key = TAB_FLAGGED,
                label = "Flagged",
                symbol = SfSymbol.StarFilled,
                badge = flaggedCount.takeIf { it > 0 }?.let { GlasmioBarButtonItemBadge.badgeWithCount(it) }
            ),
            GlasmioTabItem(
                key = TAB_SETTINGS,
                label = "Settings",
                symbol = SfSymbol.Gearshape,
                badge = null
            )
        )
    }

    val tabIconOverrides: Map<String, GlasmioNavigationIcon> = remember {
        mapOf(
            TAB_INBOX to { mod, size, tint -> SfIcon("tray.full", null, modifier = mod, size = size, tint = tint) },
            TAB_MAILBOXES to { mod, size, tint -> SfIcon("tray.2", null, modifier = mod, size = size, tint = tint) },
            TAB_FLAGGED to { mod, size, tint -> SfIcon("flag.fill", null, modifier = mod, size = size, tint = tint) },
            TAB_SETTINGS to { mod, size, tint -> SfIcon("gearshape", null, modifier = mod, size = size, tint = tint) },
            TAB_SEARCH to { mod, size, tint -> SfIcon("magnifyingglass", null, modifier = mod, size = size, tint = tint) }
        )
    }

    val routeTitle: (String) -> String = { key ->
        val r = key.routeOf()
        when {
            r == TAB_INBOX -> "All Inboxes"
            r == TAB_MAILBOXES -> "Mailboxes"
            r == TAB_FLAGGED -> "Flagged"
            r == TAB_SETTINGS -> "Settings"
            r == ROUTE_GLASS_STUDIO -> "Adaptive Glass"
            r.startsWith(ROUTE_FOLDER_PREFIX) -> r.removePrefix(ROUTE_FOLDER_PREFIX).substringBefore('|')
            r.startsWith(ROUTE_READER_PREFIX) -> {
                val id = r.removePrefix(ROUTE_READER_PREFIX)
                messages.firstOrNull { it.id == id }?.senderName ?: "Message"
            }
            else -> "Mail"
        }
    }

    val retainedTopLevelKeys = remember(tabStacks) {
        ROOT_TABS.map { tabStacks.getValue(it).first() }.toSet()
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
                LocalGlassAdaptiveLuminanceRange provides (0.2f..0.5f),
                LocalBlurBackdrop provides modalBackdrop
            ) {
                Box(Modifier.fillMaxSize()) {
                    GlasmioTextSelectionHost(backdrop = navigationBackdrop) {
                        GlasmioAdaptiveNavigationScaffold(
                            state = adaptiveNavigation,
                            contentBackdrop = navigationBackdrop,
                            layout = navigationLayout,
                            sidebar = {
                                MailSidebar(
                                    selectedTab = selectedTab,
                                    unreadCount = unreadInboxCount,
                                    flaggedCount = flaggedCount,
                                    onSelectTab = { tab ->
                                        selectTab(tab)
                                        adaptiveNavigation.sidebarExpanded = false
                                    },
                                    onOpenSearch = {
                                        adaptiveNavigation.sidebarExpanded = false
                                        searchOpen = true
                                    },
                                    onHideSidebar = { adaptiveNavigation.sidebarExpanded = false }
                                )
                            }
                        ) {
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
                                            start = IosPageHorizontalPadding,
                                            end = IosPageHorizontalPadding,
                                            top = resPadding.calculateTopPadding() + 12.dp,
                                            bottom = resPadding.calculateBottomPadding() + 16.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        item(key = "search_scopes") {
                                            GlasmioSegmentedControl(
                                                items = SearchScope.entries.map { it to it.label },
                                                selected = searchScope,
                                                onSelected = { searchScope = it },
                                                modifier = Modifier.fillMaxWidth()
                                            )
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
                                            item(key = "search_group") {
                                                GlasmioGroupedList {
                                                    searchMatches.forEachIndexed { idx, msg ->
                                                        GlasmioMailRow(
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
                                    }
                                }
                            ) {
                                GlasmioNavigationBackMenu(
                                    backStack = activeStack,
                                    pageTitle = routeTitle,
                                    onBackStackChange = { retained ->
                                        if (retained.size < activeStack.size) {
                                            activeStack.subList(retained.size, activeStack.size).clear()
                                        }
                                    },
                                    backdrop = navigationBackdrop,
                                    pageIcon = { key ->
                                        when (key.routeOf()) {
                                            TAB_INBOX -> "tray.full"
                                            TAB_MAILBOXES -> "tray.2"
                                            TAB_FLAGGED -> "flag.fill"
                                            TAB_SETTINGS -> "gearshape"
                                            else -> "envelope"
                                        }
                                    }
                                ) { backAction ->
                                    Box(Modifier.fillMaxSize()) {
                                        GlasmioNavigationScaffold(
                                            contentBackdrop = navigationBackdrop,
                                            motion = headerMotion,
                                            header = { entryKey ->
                                                val key = entryKey as String
                                                val r = key.routeOf()
                                                val isTopLevel = r in ROOT_TABS
                                                val scrollState = remember(key) {
                                                    GlasmioHeaderScrollState(
                                                        collapseProgress = {
                                                            collapseMap[key] ?: if (r.startsWith(ROUTE_READER_PREFIX) || r == ROUTE_GLASS_STUDIO) 1f else 0f
                                                        }
                                                    )
                                                }
                                                val leadingGroups = if (isTopLevel) emptyList() else listOf(
                                                    GlasmioHeaderGroup("nav", listOf(backAction(key)))
                                                )
                                                val trailingGroups = when {
                                                    r == TAB_INBOX || r == TAB_FLAGGED || r.startsWith(ROUTE_FOLDER_PREFIX) -> listOf(
                                                        GlasmioHeaderGroup(
                                                            key = "mail_actions",
                                                            actions = listOf(
                                                                GlasmioHeaderAction(
                                                                    key = "mail.compose",
                                                                    visualKey = "square.and.pencil",
                                                                    contentDescription = "Compose",
                                                                    onClick = {
                                                                        composeReplyTo = ""
                                                                        composeReplySubj = ""
                                                                        showCompose = true
                                                                    }
                                                                ) { SfIcon("square.and.pencil", null) },
                                                                GlasmioHeaderAction(
                                                                    key = "mail.select",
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
                                                                    key = "mail.more",
                                                                    visualKey = "ellipsis",
                                                                    contentDescription = "More options",
                                                                    onClick = { inboxMenuOpen = true },
                                                                    menuAnchor = inboxMenuAnchor
                                                                ) { SfIcon("ellipsis", null) }
                                                            )
                                                        )
                                                    )
                                                    r == TAB_MAILBOXES -> listOf(
                                                        GlasmioHeaderGroup(
                                                            key = "mbx_actions",
                                                            actions = listOf(
                                                                GlasmioHeaderAction(
                                                                    key = "mbx.compose",
                                                                    visualKey = "square.and.pencil",
                                                                    contentDescription = "Compose",
                                                                    onClick = {
                                                                        composeReplyTo = ""
                                                                        composeReplySubj = ""
                                                                        showCompose = true
                                                                    }
                                                                ) { SfIcon("square.and.pencil", null) }
                                                            )
                                                        )
                                                    )
                                                    r == TAB_SETTINGS -> listOf(
                                                        GlasmioHeaderGroup(
                                                            key = "settings_actions",
                                                            actions = listOf(
                                                                GlasmioHeaderAction(
                                                                    key = "appearance.toggle",
                                                                    visualKey = if (isDark) "sun.max" else "moon",
                                                                    contentDescription = if (isDark) "Light Mode" else "Dark Mode",
                                                                    onClick = {
                                                                        themeMode = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                                                    }
                                                                ) { SfIcon(if (isDark) "sun.max" else "moon", null) }
                                                            )
                                                        )
                                                    )
                                                    r.startsWith(ROUTE_READER_PREFIX) -> {
                                                        val msgId = r.removePrefix(ROUTE_READER_PREFIX)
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
                                            topBarPreferredWidth = if (topTabs) {
                                                minOf(560.dp, GlasmioTabBarDefaults.preferredWidth(tabItems, showsSidebar = true))
                                            } else null,
                                            topBar = if (topTabs) ({ availableWidth ->
                                                GlasmioTabBar(
                                                    items = tabItems,
                                                    selectedKey = selectedTab,
                                                    onSelected = selectTab,
                                                    onSearchClick = { selectTab(TAB_SEARCH) },
                                                    searchKey = TAB_SEARCH,
                                                    onSidebarToggle = adaptiveNavigation::toggleSidebar,
                                                    sidebarToggleLabel = if (adaptiveNavigation.sidebarExpanded) "Hide Sidebar" else "Show Sidebar",
                                                    onSearchBoundsChanged = { searchSourceBounds = it },
                                                    modifier = Modifier
                                                        .widthIn(max = minOf(560.dp, availableWidth))
                                                        .onGloballyPositioned { adaptiveNavigation.tabBarBounds.value = it.boundsInWindow() }
                                                )
                                            }) else null
                                        ) { headerPadding ->
                                            val entryProvider: (String) -> NavEntry<String> = { entryKey ->
                                                NavEntry(key = entryKey, contentKey = entryKey) {
                                                    val r = entryKey.routeOf()
                                                    GlasmioBackdropHost(
                                                        sampledColor = colors.groupedBackground,
                                                        modifier = Modifier.fillMaxSize(),
                                                        overlayContent = {
                                                            CompositionLocalProvider(LocalBlurBackdrop provides modalBackdrop) {
                                                                Box(
                                                                    Modifier
                                                                        .fillMaxSize()
                                                                        .then(
                                                                            if (currentKey == entryKey) {
                                                                                Modifier.nestedScroll(navigationScrollState.nestedScrollConnection)
                                                                            } else Modifier
                                                                        )
                                                                ) {
                                                                    when {
                                                                        r == TAB_INBOX -> {
                                                                            InboxScreen(
                                                                                title = "All Inboxes",
                                                                                messages = messages.filter { it.folderName == "Inbox" },
                                                                                showCategories = true,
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
                                                                                bottomPadding = bottomPadding,
                                                                                onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                                                onCollapseChanged = { collapseMap[entryKey] = it },
                                                                                onOpenMessage = openReader,
                                                                                onReplyMessage = openReply,
                                                                                onToggleRead = toggleRead,
                                                                                onToggleFlag = toggleFlag,
                                                                                onTrash = trashMessage
                                                                            )
                                                                        }

                                                                        r == TAB_MAILBOXES -> {
                                                                            MailboxesScreen(
                                                                                accounts = SampleMailData.accounts,
                                                                                messages = messages,
                                                                                headerPadding = headerPadding,
                                                                                bottomPadding = bottomPadding,
                                                                                onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                                                onCollapseChanged = { collapseMap[entryKey] = it },
                                                                                onSelectMailbox = { title, filterKey ->
                                                                                    pushRoute("$ROUTE_FOLDER_PREFIX$title|$filterKey")
                                                                                }
                                                                            )
                                                                        }

                                                                        r == TAB_FLAGGED -> {
                                                                            InboxScreen(
                                                                                title = "Flagged",
                                                                                messages = messages.filter { it.isFlagged },
                                                                                showCategories = false,
                                                                                activeCategory = MailCategory.ALL,
                                                                                onSelectCategory = {},
                                                                                unreadFilterOn = unreadFilterOn,
                                                                                selectMode = selectMode,
                                                                                selectedIds = selectedIds,
                                                                                onToggleSelectId = { id ->
                                                                                    selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                                                                                },
                                                                                isRefreshing = isRefreshing,
                                                                                onRefresh = triggerSync,
                                                                                headerPadding = headerPadding,
                                                                                bottomPadding = bottomPadding,
                                                                                onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                                                onCollapseChanged = { collapseMap[entryKey] = it },
                                                                                onOpenMessage = openReader,
                                                                                onReplyMessage = openReply,
                                                                                onToggleRead = toggleRead,
                                                                                onToggleFlag = toggleFlag,
                                                                                onTrash = trashMessage
                                                                            )
                                                                        }

                                                                        r == TAB_SETTINGS -> {
                                                                            SettingsScreen(
                                                                                themeMode = themeMode,
                                                                                onThemeModeChange = { themeMode = it },
                                                                                adaptiveGlass = adaptiveGlass,
                                                                                onAdaptiveGlassChange = { adaptiveGlass = it },
                                                                                glassDiffusion = glassDiffusion,
                                                                                onGlassDiffusionChange = { glassDiffusion = it },
                                                                                progressiveTopBarBlur = progressiveTopBarBlur,
                                                                                onProgressiveTopBarBlurChange = { progressiveTopBarBlur = it },
                                                                                detachSearchItem = detachSearchItem,
                                                                                onDetachSearchItemChange = { detachSearchItem = it },
                                                                                alwaysExpandNavBar = alwaysExpandNavBar,
                                                                                onAlwaysExpandNavBarChange = { alwaysExpandNavBar = it },
                                                                                reduceTransparency = reduceTransparency,
                                                                                onReduceTransparencyChange = { reduceTransparency = it },
                                                                                hdrEffects = hdrEffects,
                                                                                onHdrEffectsChange = { hdrEffects = it },
                                                                                headerPadding = headerPadding,
                                                                                bottomPadding = bottomPadding,
                                                                                onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                                                onCollapseChanged = { collapseMap[entryKey] = it },
                                                                                onOpenGlassStudio = { pushRoute(ROUTE_GLASS_STUDIO) },
                                                                                onReplayWelcome = {
                                                                                    revealingWelcome = false
                                                                                    showWelcome = true
                                                                                }
                                                                            )
                                                                        }

                                                                        r == ROUTE_GLASS_STUDIO -> {
                                                                            GlassMaterialStudioScreen(
                                                                                headerPadding = headerPadding,
                                                                                bottomPadding = bottomPadding,
                                                                                onCollapseChanged = { collapseMap[entryKey] = it }
                                                                            )
                                                                        }

                                                                        r.startsWith(ROUTE_FOLDER_PREFIX) -> {
                                                                            val payload = r.removePrefix(ROUTE_FOLDER_PREFIX)
                                                                            val fTitle = payload.substringBefore('|')
                                                                            val fKey = payload.substringAfter('|', "all_inboxes")
                                                                            val fMsgs = remember(messages, fKey) {
                                                                                when {
                                                                                    fKey == "all_inboxes" -> messages.filter { it.folderName == "Inbox" }
                                                                                    fKey == "unread" -> messages.filter { it.isUnread }
                                                                                    fKey == "flagged" -> messages.filter { it.isFlagged }
                                                                                    fKey == "attachments" -> messages.filter { it.hasAttachments }
                                                                                    fKey.startsWith("folder:") -> {
                                                                                        val parts = fKey.split(":")
                                                                                        val accId = parts.getOrNull(1).orEmpty()
                                                                                        val folder = parts.getOrNull(2).orEmpty()
                                                                                        messages.filter {
                                                                                            it.accountId == accId && it.folderName.equals(folder, ignoreCase = true)
                                                                                        }
                                                                                    }
                                                                                    else -> messages
                                                                                }
                                                                            }
                                                                            InboxScreen(
                                                                                title = fTitle,
                                                                                messages = fMsgs,
                                                                                showCategories = fKey == "all_inboxes",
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
                                                                                bottomPadding = bottomPadding,
                                                                                onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                                                onCollapseChanged = { collapseMap[entryKey] = it },
                                                                                onOpenMessage = openReader,
                                                                                onReplyMessage = openReply,
                                                                                onToggleRead = toggleRead,
                                                                                onToggleFlag = toggleFlag,
                                                                                onTrash = trashMessage
                                                                            )
                                                                        }

                                                                        r.startsWith(ROUTE_READER_PREFIX) -> {
                                                                            val id = r.removePrefix(ROUTE_READER_PREFIX)
                                                                            val msg = messages.firstOrNull { it.id == id }
                                                                            if (msg != null) {
                                                                                ThreadReaderScreen(
                                                                                    message = msg,
                                                                                    headerPadding = headerPadding,
                                                                                    bottomPadding = bottomPadding,
                                                                                    onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                                                    onCollapseChanged = { collapseMap[entryKey] = it }
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                    GlasmioPageTitle(entryKey)
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            }

                                            // Decorate each tab stack independently so scroll state survives tab switches!
                                            val tabEntries = ROOT_TABS.associateWith { tab ->
                                                key(tab) {
                                                    rememberDecoratedNavEntries(
                                                        backStack = tabStacks.getValue(tab),
                                                        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                                                        entryProvider = entryProvider
                                                    )
                                                }
                                            }
                                            val selectedEntries = tabEntries.getValue(selectedTab)
                                            val activeEntries = if (selectedTab == TAB_INBOX) {
                                                selectedEntries
                                            } else {
                                                listOf(tabEntries.getValue(TAB_INBOX).last()) + selectedEntries
                                            }

                                            GlasmioDecoratedNavDisplay(
                                                motion = headerMotion,
                                                entries = activeEntries,
                                                modifier = Modifier.fillMaxSize(),
                                                retainedTabKeys = retainedTopLevelKeys,
                                                swipeBackEnabled = !showWelcome && !searchOpen && !showCompose,
                                                onBack = popRoute,
                                                transitionSpec = {
                                                    val from = initialState.key as? String
                                                    val to = targetState.key as? String
                                                    if (from != null && to != null && from.tabOf() != to.tabOf()) rootTabTransition()
                                                    else iosTransitionSpec<String>(layoutDirection, navigationDensity).invoke(this)
                                                },
                                                popTransitionSpec = {
                                                    val from = initialState.key as? String
                                                    val to = targetState.key as? String
                                                    if (from != null && to != null && from.tabOf() != to.tabOf()) rootTabTransition()
                                                    else iosPopTransitionSpec<String>(layoutDirection, navigationDensity).invoke(this)
                                                },
                                                predictivePopTransitionSpec = { swipeEdge ->
                                                    val from = initialState.key as? String
                                                    val to = targetState.key as? String
                                                    if (from != null && to != null && from.tabOf() != to.tabOf()) rootTabTransition()
                                                    else iosPredictivePopTransitionSpec<String>(layoutDirection, navigationDensity).invoke(this, swipeEdge)
                                                }
                                            )
                                        }

                                        // Native Floating Bottom Chrome (GlasmioNavigationBarWithTrailingItem / Selection Bar / Reader Toolbar!)
                                        val searchMorph = searchTransition.progressState.value.coerceIn(0f, 1f)
                                        if (!topTabs && (!searchOpen || searchMorph < 0.99f)) {
                                            GlasmioBackdropProvider(bottomBackdrop) {
                                                when {
                                                    currentRoute.startsWith(ROUTE_READER_PREFIX) -> {
                                                        val msgId = currentRoute.removePrefix(ROUTE_READER_PREFIX)
                                                        val msg = messages.firstOrNull { it.id == msgId }
                                                        if (msg != null) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomCenter)
                                                                    .fillMaxWidth()
                                                                    .navigationBarsPadding()
                                                                    .padding(horizontal = 24.dp, vertical = 14.dp)
                                                            ) {
                                                                GlasmioBottomToolbar(backdrop = bottomBackdrop) {
                                                                    GlasmioIconButton(
                                                                        onClick = { confirmTrashId = msg.id },
                                                                        backdrop = bottomBackdrop,
                                                                        sampleBackdrop = false
                                                                    ) { SfIcon("trash", "Trash", tint = colors.destructive) }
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
                                                                    ) { SfIcon("arrowshape.turn.up.left", "Reply", tint = colors.accent) }
                                                                }
                                                            }
                                                        }
                                                    }

                                                    selectMode -> {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomCenter)
                                                                .fillMaxWidth()
                                                                .navigationBarsPadding()
                                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                        ) {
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
                                                    }

                                                    else -> {
                                                        val horizontalMargin = if (bottomBarStyle == GlasmioNavigationBarStyle.Horizontal) {
                                                            GlasmioAdaptiveNavigationDefaults.HorizontalLayoutSideMargin
                                                        } else {
                                                            GlasmioAdaptiveNavigationDefaults.PortraitLayoutSideMargin
                                                        }
                                                        // 100% Native Glasmio iOS 27 Navigation Bar:
                                                        // - Sliding magnifying lens across tabs
                                                        // - Dragging toward Search merges via C++ 6-point CASDF union!
                                                        // - Auto-compacts into a circle on scroll down & expands on scroll up/tap!
                                                        GlasmioNavigationBarWithTrailingItem(
                                                            items = tabItems,
                                                            trailingItem = GlasmioTabItem(TAB_SEARCH, "Search", SfSymbol.Search),
                                                            selectedKey = selectedTab,
                                                            onSelected = selectTab,
                                                            onReselect = selectTab,
                                                            onExpand = navigationScrollState::expand,
                                                            compactProgress = compactProgress,
                                                            style = bottomBarStyle,
                                                            detachTrailingItem = detachSearchItem,
                                                            backdrop = bottomBackdrop,
                                                            onItemBoundsChanged = { k, bounds ->
                                                                if (k == TAB_SEARCH) searchSourceBounds = bounds
                                                            },
                                                            iconOverrides = tabIconOverrides,
                                                            modifier = Modifier
                                                                .align(Alignment.BottomCenter)
                                                                .fillMaxWidth()
                                                                .padding(horizontal = horizontalMargin)
                                                                .padding(bottom = bottomBarMargin)
                                                                .glasmioNavigationScrollHint(navigationScrollState.scrollHintProgress)
                                                                .windowInsetsPadding(bottomBarInsets)
                                                                .graphicsLayer {
                                                                    alpha = (1f - searchMorph).coerceIn(0f, 1f)
                                                                    val s = 1f - 0.08f * searchMorph
                                                                    scaleX = s
                                                                    scaleY = s
                                                                    transformOrigin = TransformOrigin(
                                                                        if (layoutDirection == LayoutDirection.Rtl) 0f else 1f,
                                                                        1f
                                                                    )
                                                                }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Toolbar-anchored C++ SDF Cascading Menu (Inbox/Flagged/Folder •••)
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
                                    title = "Filter",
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
                                            title = "Orders",
                                            systemName = "cart.fill",
                                            checked = activeCategory == MailCategory.TRANSACTIONS,
                                            onClick = { activeCategory = MailCategory.TRANSACTIONS }
                                        )
                                    )
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Adaptive Glass Preview",
                                    systemName = "sparkles",
                                    separatorBefore = true,
                                    onClick = { pushRoute(ROUTE_GLASS_STUDIO) }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Replay Welcome",
                                    systemName = "arrow.clockwise",
                                    onClick = {
                                        revealingWelcome = false
                                        showWelcome = true
                                    }
                                )
                            )
                        )
                    }

                    // Native Glasmio Compose Sheet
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

                    // Native Glasmio Destructive Alert Dialog
                    GlasmioAlertDialog(
                        visible = confirmTrashId != null,
                        onDismissRequest = { confirmTrashId = null },
                        title = "Move to Trash?",
                        message = "This conversation will be moved out of your inbox.",
                        buttons = listOf(
                            GlasmioAlertButtonSpec("Cancel", { confirmTrashId = null }, GlasmioAlertButtonRole.Cancel),
                            GlasmioAlertButtonSpec(
                                label = "Trash",
                                onClick = {
                                    val target = confirmTrashId
                                    confirmTrashId = null
                                    if (target != null) trashMessage(target)
                                },
                                role = GlasmioAlertButtonRole.Destructive
                            )
                        )
                    )

                    // Welcome Overlay dissolving cleanly into the live Glasmio app!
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

@Composable
private fun MailSidebar(
    selectedTab: String,
    unreadCount: Int,
    flaggedCount: Int,
    onSelectTab: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onHideSidebar: () -> Unit
) {
    val colors = GlasmioTheme.colors
    var query by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .windowInsetsPadding(WindowInsets.captionBar.only(WindowInsetsSides.Top))
            .padding(horizontal = 10.dp)
    ) {
        GlasmioSidebarToolbar(
            leading = { Text("My Mail", style = IosTypography.headline, modifier = Modifier.padding(start = 12.dp)) },
            trailing = {
                GlasmioIconButton(onClick = onHideSidebar) {
                    GlasmioSidebarToggleIcon()
                }
            }
        )
        GlasmioSidebarSearchField(
            query = query,
            onQueryChange = { query = it },
            onSearch = onOpenSearch,
            placeholder = "Search Mail"
        )
        GlasmioSidebarSectionHeader("Mail")
        GlasmioSidebarRow(
            title = "All Inboxes",
            selected = selectedTab == TAB_INBOX,
            onClick = { onSelectTab(TAB_INBOX) },
            leading = { SfIcon("tray.full", null, size = 20.dp, tint = colors.accent) },
            trailing = {
                if (unreadCount > 0) Text(unreadCount.toString(), style = IosTypography.subheadline, color = colors.secondaryContent)
            }
        )
        GlasmioSidebarRow(
            title = "Mailboxes",
            selected = selectedTab == TAB_MAILBOXES,
            onClick = { onSelectTab(TAB_MAILBOXES) },
            leading = { SfIcon("tray.2", null, size = 20.dp, tint = colors.accent) }
        )
        GlasmioSidebarRow(
            title = "Flagged",
            selected = selectedTab == TAB_FLAGGED,
            onClick = { onSelectTab(TAB_FLAGGED) },
            leading = { SfIcon("flag.fill", null, size = 20.dp, tint = Color(0xFFFF9500)) },
            trailing = {
                if (flaggedCount > 0) Text(flaggedCount.toString(), style = IosTypography.subheadline, color = colors.secondaryContent)
            }
        )
        GlasmioSidebarRow(
            title = "Settings",
            selected = selectedTab == TAB_SETTINGS,
            onClick = { onSelectTab(TAB_SETTINGS) },
            leading = { SfIcon("gearshape", null, size = 20.dp, tint = colors.accent) }
        )
    }
}
