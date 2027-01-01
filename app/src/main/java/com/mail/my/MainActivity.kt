package com.mail.my

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.mail.my.ui.shaders.pageGatherLeanEffect
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SampleMailData
import com.mail.my.data.settings.AuroraPalette
import com.mail.my.data.settings.EffectiveLiquidGlassConfig
import com.mail.my.data.settings.GlassSurfaceOpticalTuning
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.data.settings.LiquidGlassConfig
import com.mail.my.data.settings.ThemeMode
import com.mail.my.ui.components.GlassToastItem
import com.mail.my.ui.components.IosLiquidGlassMorphMenuHost
import com.mail.my.ui.components.LiquidGlassToastHost
import com.mail.my.ui.components.rememberIosMorphMenuController
import com.mail.my.ui.screens.ComposeSheet
import com.mail.my.ui.screens.InboxScreen
import com.mail.my.ui.screens.MailboxesScreen
import com.mail.my.ui.screens.SettingsSheet
import com.mail.my.ui.screens.ThreadReaderScreen
import com.mail.my.ui.screens.WelcomeScreen
import com.mail.my.ui.shaders.AuroraWaveOverlay
import com.mail.my.ui.shaders.DistortionWaveType
import com.mail.my.ui.shaders.LocalHazeState
import com.mail.my.ui.shaders.distortionWaveEffect
import com.mail.my.ui.shaders.welcomeWaveRevealEffect
import com.mail.my.ui.theme.AppTheme
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import com.mail.my.ui.theme.LocalScreenBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighestRefreshRate()

        setContent {
            MyMailV2Root(
                onStatusBarStyle = { dark ->
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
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
private fun MyMailV2Root(onStatusBarStyle: (isDark: Boolean) -> Unit) {
    val systemDark = isSystemInDarkTheme()
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    SideEffect { onStatusBarStyle(isDark) }

    // Calibrated Core Liquid Glass defaults
    var glassStyle by remember { mutableStateOf(GlassSurfaceStyle.LIQUID_GLASS) }
    var interactiveDrag by remember { mutableStateOf(true) }
    var liveBlurDp by remember { mutableFloatStateOf(7.0f) }
    var liveRefractionDp by remember { mutableFloatStateOf(26f) }
    var liveTintAlpha by remember { mutableFloatStateOf(0.22f) }

    var auroraEnabled by remember { mutableStateOf(false) }
    var auroraPalette by remember { mutableStateOf(AuroraPalette.COLORFUL) }

    // Top-to-Bottom Theme Sweep & Wave state
    var waveTriggerId by remember { mutableIntStateOf(0) }
    var activeWaveType by remember { mutableStateOf(DistortionWaveType.VERTICAL) }
    var waveOriginPx by remember { mutableStateOf<Offset?>(null) }
    val waveProgressAnim = remember { Animatable(0f) }

    // Welcome -> Inbox True Radial Wave Reveal state
    var showWelcome by remember { mutableStateOf(true) }
    var revealingWelcome by remember { mutableStateOf(false) }
    var welcomeRevealOriginPx by remember { mutableStateOf<Offset?>(null) }
    val welcomeRevealAnim = remember { Animatable(0f) }

    // Stacked Liquid Glass Toast queue + Page Gather Lean (`video_4.mp4`!)
    var toasts by remember { mutableStateOf(listOf<GlassToastItem>()) }
    val toastGatherAnim = remember { Animatable(0f) }
    var toastGatherToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(toastGatherToken) {
        if (toastGatherToken > 0) {
            toastGatherAnim.snapTo(0f)
            toastGatherAnim.animateTo(0.58f, tween(durationMillis = 220))
            toastGatherAnim.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 260f))
        }
    }

    val showToast: (String, String, ImageVector, Color, String?, (() -> Unit)?) -> Unit =
        { title, desc, icon, accent, actionLabel, onAction ->
            val item = GlassToastItem(
                id = System.nanoTime(),
                title = title,
                description = desc,
                icon = icon,
                accent = accent,
                actionLabel = actionLabel,
                onAction = onAction
            )
            toasts = (toasts + item).takeLast(5)
            toastGatherToken += 1
        }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    val screenW = with(density) { cfg.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val screenH = with(density) { cfg.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)

    LaunchedEffect(waveTriggerId) {
        if (waveTriggerId > 0) {
            val durationMs = if (activeWaveType == DistortionWaveType.VERTICAL) 1180 else 1420
            waveProgressAnim.snapTo(0f)
            waveProgressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
            waveProgressAnim.snapTo(0f)
        }
    }

    val fireWave: (DistortionWaveType, Offset?) -> Unit = { type, origin ->
        activeWaveType = type
        waveOriginPx = origin
        waveTriggerId += 1
    }

    // Authentic `6884.mp4` Top-to-Bottom Theme Sweep: starts the luminous violet-blue-magenta wave
    // from top -> bottom and switches the theme smoothly right as the wave crest sweeps across!
    val switchThemeWithTopSweep: (ThemeMode) -> Unit = { nextMode ->
        fireWave(DistortionWaveType.VERTICAL, Offset(screenW * 0.5f, 0f))
        scope.launch {
            delay(230L)
            themeMode = nextMode
        }
    }

    val customTuning = remember(liveBlurDp, liveRefractionDp, liveTintAlpha) {
        GlassSurfaceOpticalTuning(
            blurRadiusDp = liveBlurDp,
            refractionHeightDp = 15f,
            refractionAmountDp = liveRefractionDp,
            tintOpacity = liveTintAlpha,
            glassGlow = true,
            edgeHighlight = true,
            chromaticAberration = true,
            depthEffect = true,
            vibrancy = true,
            shadowEnabled = true
        )
    }

    val effectiveGlass = remember(glassStyle, interactiveDrag, customTuning) {
        val popupTuning = customTuning.copy(
            blurRadiusDp = (liveBlurDp + 8f).coerceAtMost(22f),
            refractionHeightDp = 13f,
            refractionAmountDp = (liveRefractionDp * 0.78f).coerceAtLeast(16f),
            tintOpacity = (liveTintAlpha + 0.16f).coerceAtMost(0.55f)
        )
        EffectiveLiquidGlassConfig(
            storedConfig = LiquidGlassConfig(
                buttonsAndPillsStyle = glassStyle,
                popupsAndMenusStyle = glassStyle,
                controlsStyle = glassStyle,
                cardsAndToolbarsStyle = glassStyle,
                interactiveDragEnabled = interactiveDrag,
                advancedCustomizationEnabled = true,
                customButtonsTuning = customTuning,
                customPopupsTuning = popupTuning,
                customControlsTuning = customTuning
            ),
            buttonsAndPillsStyle = glassStyle,
            popupsAndMenusStyle = glassStyle,
            controlsStyle = glassStyle,
            cardsAndToolbarsStyle = glassStyle,
            interactiveDragEnabled = interactiveDrag,
            advancedCustomizationEnabled = true,
            customButtonsTuning = customTuning,
            customPopupsTuning = popupTuning,
            customControlsTuning = customTuning
        )
    }

    var inboxOpen by remember { mutableStateOf(true) }
    var activeMailboxTitle by remember { mutableStateOf("All Inboxes") }
    var activeMailboxFilter by remember { mutableStateOf("all_inboxes") }
    var messages by remember { mutableStateOf(SampleMailData.initialMessages) }
    var openMessageId by remember { mutableStateOf<String?>(null) }
    var showCompose by remember { mutableStateOf(false) }
    var composeReplyTo by remember { mutableStateOf("") }
    var composeReplySubj by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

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

    val openMessage = remember(messages, openMessageId) {
        messages.firstOrNull { it.id == openMessageId }
    }

    val navSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f) }
    val navProgAnim = remember { Animatable(if (inboxOpen) 1f else 0f) }
    val readerProgAnim = remember { Animatable(if (openMessage != null) 1f else 0f) }

    val launchWelcomeReveal: (Offset) -> Unit = { origin ->
        if (!revealingWelcome) {
            inboxOpen = true
            welcomeRevealOriginPx = origin
            scope.launch {
                // Keep Inbox 100% stationary at translationX = 0f underneath (NEVER slides from right!)
                navProgAnim.snapTo(1f)
                readerProgAnim.snapTo(0f)
                openMessageId = null
                revealingWelcome = true
                welcomeRevealAnim.snapTo(0f)
                welcomeRevealAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1350, easing = LinearEasing)
                )
                showWelcome = false
                revealingWelcome = false
                welcomeRevealAnim.snapTo(0f)
            }
        }
    }

    val anySheetOpen = showCompose || showSettings
    val recessionRaw by animateFloatAsState(
        targetValue = if (anySheetOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f),
        label = "card_recession"
    )
    val safeRecession = recessionRaw.coerceIn(0f, 1f)

    LaunchedEffect(inboxOpen) {
        val target = if (inboxOpen) 1f else 0f
        if (kotlin.math.abs(navProgAnim.value - target) > 0.002f) {
            navProgAnim.animateTo(target, navSpring)
        }
    }
    LaunchedEffect(openMessage != null) {
        readerProgAnim.animateTo(if (openMessage != null) 1f else 0f, navSpring)
    }

    val navProg = navProgAnim.value.coerceIn(0f, 1f)
    val readerProg = readerProgAnim.value.coerceIn(0f, 1f)

    BackHandler(enabled = !showWelcome && (showSettings || showCompose || openMessage != null || inboxOpen)) {
        when {
            showSettings -> showSettings = false
            showCompose -> showCompose = false
            openMessage != null -> openMessageId = null
            inboxOpen -> inboxOpen = false
        }
    }

    AppTheme(darkTheme = isDark) {
        val morphController = rememberIosMorphMenuController()
        val morphBackdrop = rememberLayerBackdrop()

        CompositionLocalProvider(
            LocalLiquidGlassConfig provides effectiveGlass,
            LocalScreenBackdrop provides null,
            LocalHazeState provides null
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .distortionWaveEffect(
                        waveProgress = waveProgressAnim.value,
                        waveType = activeWaveType,
                        originPx = waveOriginPx,
                        palette = auroraPalette,
                        isDark = isDark
                    )
            ) {
                IosLiquidGlassMorphMenuHost(
                    backdrop = morphBackdrop,
                    controller = morphController
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pageGatherLeanEffect(
                                gather = toastGatherAnim.value,
                                haze = toastGatherAnim.value * 0.72f,
                                originPx = Offset(screenW * 0.5f, screenH * 0.08f)
                            )
                            .graphicsLayer {
                                val s = 1f - safeRecession * 0.07f
                                scaleX = s
                                scaleY = s
                                translationY = safeRecession * 26f
                            }
                            .clip(RoundedCornerShape((safeRecession * 26f).coerceAtLeast(0f).dp))
                            .then(
                                if (morphController.isActive && effectiveGlass.needsPopupsLiveBackdrop) {
                                    Modifier.layerBackdrop(morphBackdrop)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        // Base Mail App Layer (mounted whenever Welcome is hidden OR revealing into Inbox!)
                        if (!showWelcome || revealingWelcome) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { translationX = -screenW * 0.28f * navProg }
                            ) {
                                MailboxesScreen(
                                    accounts = SampleMailData.accounts,
                                    messages = messages,
                                    onSelectMailbox = { title, key ->
                                        activeMailboxTitle = title
                                        activeMailboxFilter = key
                                        inboxOpen = true
                                    },
                                    onCompose = {
                                        composeReplyTo = ""
                                        composeReplySubj = ""
                                        showCompose = true
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onReplayWelcome = {
                                        revealingWelcome = false
                                        showWelcome = true
                                    }
                                )
                                if (navProg > 0.01f) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.14f * navProg))
                                    )
                                }
                            }

                            if (navProg > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationX = (1f - navProg) * screenW - screenW * 0.28f * readerProg
                                        }
                                ) {
                                    InboxScreen(
                                        title = activeMailboxTitle,
                                        messages = filteredMailboxMessages,
                                        onBackToMailboxes = { inboxOpen = false },
                                        onOpenMessage = { msg ->
                                            messages = messages.map { if (it.id == msg.id) it.copy(isUnread = false) else it }
                                            openMessageId = msg.id
                                        },
                                        onToggleRead = { id ->
                                            messages = messages.map { if (it.id == id) it.copy(isUnread = !it.isUnread) else it }
                                            showToast("Updated read status", "Message status synced", Icons.Rounded.MarkEmailRead, Color(0xFF0A84FF), "Undo") { messages = messages.map { if (it.id == id) it.copy(isUnread = !it.isUnread) else it } }
                                        },
                                        onToggleFlag = { id ->
                                            messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it }
                                            showToast("Flag updated", "Saved to Flagged mailbox", Icons.Rounded.Flag, Color(0xFFFF9F0A), "Undo") { messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it } }
                                        },
                                        onTrash = { id ->
                                            messages = messages.filterNot { it.id == id }
                                            if (openMessageId == id) openMessageId = null
                                            showToast("Moved to Trash", "Removed from Inbox", Icons.Rounded.DeleteOutline, Color(0xFFFF453A), null, null)
                                        },
                                        onMarkAllRead = {
                                            messages = messages.map { it.copy(isUnread = false) }
                                            showToast("Inbox cleared", "All messages marked as read", Icons.Rounded.CheckCircle, Color(0xFF30D158), null, null)
                                        },
                                        onCompose = {
                                            composeReplyTo = ""
                                            composeReplySubj = ""
                                            showCompose = true
                                        },
                                        onOpenSettings = { showSettings = true },
                                        onToggleTheme = {
                                            val next = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                            switchThemeWithTopSweep(next)
                                            showToast(
                                                if (next == ThemeMode.DARK) "Dark Mode" else "Light Mode",
                                                "Appearance updated",
                                                Icons.Rounded.AutoAwesome,
                                                Color(0xFFBF5AF2),
                                                null,
                                                null
                                            )
                                        }
                                    )

                                    if (!showWelcome && openMessage == null && !anySheetOpen) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .width(28.dp)
                                                .fillMaxHeight()
                                                .pointerInput(screenW) {
                                                    val vt = VelocityTracker()
                                                    detectHorizontalDragGestures(
                                                        onDragStart = { vt.resetTracking() },
                                                        onHorizontalDrag = { change, dragAmount ->
                                                            vt.addPosition(change.uptimeMillis, change.position)
                                                            val next = (navProgAnim.value - dragAmount / screenW).coerceIn(0f, 1f)
                                                            scope.launch { navProgAnim.snapTo(next) }
                                                        },
                                                        onDragEnd = {
                                                            val vx = vt.calculateVelocity().x
                                                            if (navProgAnim.value < 0.65f || vx > 450f) {
                                                                inboxOpen = false
                                                                scope.launch { navProgAnim.animateTo(0f, navSpring) }
                                                            } else {
                                                                scope.launch { navProgAnim.animateTo(1f, navSpring) }
                                                            }
                                                        },
                                                        onDragCancel = {
                                                            scope.launch { navProgAnim.animateTo(if (inboxOpen) 1f else 0f, navSpring) }
                                                        }
                                                    )
                                                }
                                        )
                                    }

                                    if (readerProg > 0.01f) {
                                        Box(
                                            Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.14f * readerProg))
                                        )
                                    }
                                }
                            }

                            if (openMessage != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { translationX = (1f - readerProg) * screenW }
                                ) {
                                    ThreadReaderScreen(
                                        message = openMessage,
                                        onBack = { openMessageId = null },
                                        onReply = {
                                            composeReplyTo = openMessage.senderEmail
                                            composeReplySubj = if (openMessage.subject.startsWith("Re:", true)) openMessage.subject else "Re: ${openMessage.subject}"
                                            showCompose = true
                                        },
                                        onToggleFlag = {
                                            val id = openMessage.id
                                            messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it }
                                            showToast("Flag updated", "Saved to Flagged mailbox", Icons.Rounded.Flag, Color(0xFFFF9F0A), "Undo") { messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it } }
                                        },
                                        onDelete = {
                                            val id = openMessage.id
                                            messages = messages.filterNot { it.id == id }
                                            openMessageId = null
                                            showToast("Moved to Trash", "Removed from Inbox", Icons.Rounded.DeleteOutline, Color(0xFFFF453A), null, null)
                                        }
                                    )

                                    if (!anySheetOpen) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .width(28.dp)
                                                .fillMaxHeight()
                                                .pointerInput(screenW, openMessage.id) {
                                                    val vt = VelocityTracker()
                                                    detectHorizontalDragGestures(
                                                        onDragStart = { vt.resetTracking() },
                                                        onHorizontalDrag = { change, dragAmount ->
                                                            vt.addPosition(change.uptimeMillis, change.position)
                                                            val next = (readerProgAnim.value - dragAmount / screenW).coerceIn(0f, 1f)
                                                            scope.launch { readerProgAnim.snapTo(next) }
                                                        },
                                                        onDragEnd = {
                                                            val vx = vt.calculateVelocity().x
                                                            if (readerProgAnim.value < 0.65f || vx > 450f) {
                                                                scope.launch {
                                                                    readerProgAnim.animateTo(0f, navSpring)
                                                                    openMessageId = null
                                                                }
                                                            } else {
                                                                scope.launch { readerProgAnim.animateTo(1f, navSpring) }
                                                            }
                                                        },
                                                        onDragCancel = {
                                                            scope.launch { readerProgAnim.animateTo(1f, navSpring) }
                                                        }
                                                    )
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        // Clean Minimal Welcome Overlay (radially dissolves into live Inbox!)
                        if (showWelcome) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .welcomeWaveRevealEffect(
                                        revealProgress = welcomeRevealAnim.value,
                                        originPx = welcomeRevealOriginPx,
                                        palette = auroraPalette,
                                        isDark = isDark
                                    )
                            ) {
                                WelcomeScreen(
                                    isDark = isDark,
                                    onEnterInboxFromOrigin = { sliderEndOrigin ->
                                        launchWelcomeReveal(sliderEndOrigin)
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showCompose,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f)
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)
                        ) + fadeOut()
                    ) {
                        ComposeSheet(
                            initialTo = composeReplyTo,
                            initialSubject = composeReplySubj,
                            onDismiss = { showCompose = false },
                            onSend = { to, subj, body ->
                                val newItem = MailItem(
                                    id = "sent_${System.currentTimeMillis()}",
                                    accountId = "acc_work",
                                    folderName = "Sent",
                                    senderName = "Me",
                                    senderEmail = "work@example.in",
                                    toEmails = to.ifBlank { "recipient@example.com" },
                                    subject = subj,
                                    snippet = body.ifBlank { "(No content)" },
                                    body = body.ifBlank { "(No content)" },
                                    timestampLabel = "Just now",
                                    isUnread = false
                                )
                                messages = listOf(newItem) + messages
                                showCompose = false
                                showToast("Message sent", "Saved to Sent mailbox", Icons.AutoMirrored.Rounded.Send, Color(0xFF0A84FF), "View", null)
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showSettings,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f)
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)
                        ) + fadeOut()
                    ) {
                        SettingsSheet(
                            themeMode = themeMode,
                            onThemeModeChange = { nextMode ->
                                switchThemeWithTopSweep(nextMode)
                            },
                            glassStyle = glassStyle,
                            onGlassStyleChange = { glassStyle = it },
                            interactiveDrag = interactiveDrag,
                            onInteractiveDragChange = { interactiveDrag = it },
                            liveBlurDp = liveBlurDp,
                            onLiveBlurChange = { liveBlurDp = it },
                            liveRefractionDp = liveRefractionDp,
                            onLiveRefractionChange = { liveRefractionDp = it },
                            liveTintAlpha = liveTintAlpha,
                            onLiveTintChange = { liveTintAlpha = it },
                            auroraEnabled = auroraEnabled,
                            onAuroraEnabledChange = { auroraEnabled = it },
                            auroraPalette = auroraPalette,
                            onAuroraPaletteChange = { auroraPalette = it },
                            onTriggerWave = { wt ->
                                val origin = when (wt) {
                                    DistortionWaveType.RING -> Offset(screenW * 0.5f, screenH * 0.72f)
                                    DistortionWaveType.VERTICAL -> Offset(screenW * 0.5f, 0f)
                                    DistortionWaveType.HORIZONTAL -> Offset(0f, screenH * 0.5f)
                                }
                                fireWave(wt, origin)
                            },
                            onReplayWelcome = {
                                revealingWelcome = false
                                showWelcome = true
                            },
                            onDismiss = { showSettings = false }
                        )
                    }
                }

                // Stacked Floating iOS 27 Liquid Glass Toasts
                LiquidGlassToastHost(
                    toasts = toasts,
                    onDismiss = { id -> toasts = toasts.filterNot { it.id == id } },
                    onClearAll = { toasts = emptyList() }
                )

                // Tight 7-Lump OKLab Aurora Rim + Starry Wave Particles
                val activeParticleProg = if (revealingWelcome) welcomeRevealAnim.value else waveProgressAnim.value
                val activeParticleType = if (revealingWelcome) DistortionWaveType.RING else activeWaveType
                val activeParticleOrigin = if (revealingWelcome) welcomeRevealOriginPx else waveOriginPx
                AuroraWaveOverlay(
                    auroraEnabled = auroraEnabled,
                    palette = auroraPalette,
                    waveProgress = activeParticleProg,
                    waveType = activeParticleType,
                    waveOriginPx = activeParticleOrigin,
                    isDark = isDark
                )
            }
        }
    }
}
