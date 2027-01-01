package com.mail.my

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SampleMailData
import com.mail.my.data.model.ThemeMode
import com.mail.my.ui.screens.ComposeSheet
import com.mail.my.ui.screens.InboxScreen
import com.mail.my.ui.screens.MailboxesScreen
import com.mail.my.ui.screens.SettingsSheet
import com.mail.my.ui.screens.ThreadReaderScreen
import com.mail.my.ui.screens.WelcomeScreen
import com.mail.my.ui.screens.welcomeWaveRevealEffect
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.LocalGlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.render.configureGlassDynamicRange
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioToastHost
import io.github.neoruaa.glasmio.ui.rememberGlasmioToastHostState
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        requestHighestRefreshRate()

        setContent {
            MyMailGlasmioRoot(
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
private fun MyMailGlasmioRoot(onWindowConfig: (isDark: Boolean, hdrEnabled: Boolean) -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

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

    // Mail state
    var showWelcome by remember { mutableStateOf(true) }
    var revealingWelcome by remember { mutableStateOf(false) }
    var welcomeRevealOriginPx by remember { mutableStateOf<Offset?>(null) }
    val welcomeRevealAnim = remember { Animatable(0f) }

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

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    val screenW = with(density) { cfg.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)

    val navSpring = remember { spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f) }
    val navProgAnim = remember { Animatable(if (inboxOpen) 1f else 0f) }
    val readerProgAnim = remember { Animatable(if (openMessage != null) 1f else 0f) }

    val launchWelcomeReveal: (Offset) -> Unit = { origin ->
        if (!revealingWelcome) {
            inboxOpen = true
            welcomeRevealOriginPx = origin
            scope.launch {
                navProgAnim.snapTo(1f)
                readerProgAnim.snapTo(0f)
                openMessageId = null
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

    LaunchedEffect(inboxOpen) {
        val target = if (inboxOpen) 1f else 0f
        if (abs(navProgAnim.value - target) > 0.002f) {
            navProgAnim.animateTo(target, navSpring)
        }
    }
    LaunchedEffect(openMessage != null) {
        val target = if (openMessage != null) 1f else 0f
        if (abs(readerProgAnim.value - target) > 0.002f) {
            readerProgAnim.animateTo(target, navSpring)
        }
    }

    val navProg = navProgAnim.value.coerceIn(0f, 1f)
    val readerProg = readerProgAnim.value.coerceIn(0f, 1f)

    BackHandler(enabled = !showWelcome && !showSettings && !showCompose && (openMessage != null || inboxOpen)) {
        when {
            openMessage != null -> openMessageId = null
            inboxOpen -> inboxOpen = false
        }
    }

    val toastHost = rememberGlasmioToastHostState()

    GlasmioIconProvider(symbolTypeface = sfSymbolTypeface) {
        GlasmioTheme(
            isDark = isDark,
            colorScheme = colorScheme,
            typography = typography,
            appearance = appearance
        ) {
            val topBarEffect = if (progressiveTopBarBlur) {
                GlasmioTopBarEffect.ProgressiveBlur
            } else {
                GlasmioTopBarEffect.UIKit
            }

            CompositionLocalProvider(LocalGlasmioTopBarEffect provides topBarEffect) {
                Box(Modifier.fillMaxSize()) {
                    GlasmioBackdropHost(
                        modifier = Modifier.fillMaxSize(),
                        sampledContent = {
                            Box(Modifier.fillMaxSize()) {
                                if (!showWelcome || revealingWelcome) {
                                    // Layer 1: Mailboxes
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

                                    // Layer 2: Inbox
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
                                                isDark = isDark,
                                                onBackToMailboxes = { inboxOpen = false },
                                                onOpenMessage = { msg ->
                                                    messages = messages.map { if (it.id == msg.id) it.copy(isUnread = false) else it }
                                                    openMessageId = msg.id
                                                },
                                                onToggleRead = { id ->
                                                    messages = messages.map { if (it.id == id) it.copy(isUnread = !it.isUnread) else it }
                                                    toastHost.show(
                                                        title = "Updated Read Status",
                                                        icon = { SfIcon("envelope.open", null, tint = GlasmioTheme.colors.accent) }
                                                    )
                                                },
                                                onToggleFlag = { id ->
                                                    messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it }
                                                    toastHost.show(
                                                        title = "Flag Updated",
                                                        icon = { SfIcon("flag.fill", null, tint = Color(0xFFFF9500)) }
                                                    )
                                                },
                                                onTrash = { id ->
                                                    messages = messages.filterNot { it.id == id }
                                                    if (openMessageId == id) openMessageId = null
                                                    toastHost.show(
                                                        title = "Moved to Trash",
                                                        icon = { SfIcon("trash.fill", null, tint = GlasmioTheme.colors.destructive) }
                                                    )
                                                },
                                                onMarkAllRead = {
                                                    messages = messages.map { it.copy(isUnread = false) }
                                                    toastHost.show(
                                                        title = "All Marked as Read",
                                                        icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
                                                    )
                                                },
                                                onCompose = {
                                                    composeReplyTo = ""
                                                    composeReplySubj = ""
                                                    showCompose = true
                                                },
                                                onOpenSettings = { showSettings = true },
                                                onToggleTheme = {
                                                    val next = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                                    themeMode = next
                                                    toastHost.show(
                                                        title = if (next == ThemeMode.DARK) "Dark Mode" else "Light Mode",
                                                        icon = { SfIcon(if (next == ThemeMode.DARK) "moon" else "sun.max", null, tint = GlasmioTheme.colors.accent) }
                                                    )
                                                }
                                            )

                                            if (!showWelcome && openMessage == null && !showCompose && !showSettings) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterStart)
                                                        .width(24.dp)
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

                                    // Layer 3: Thread Reader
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
                                                    composeReplySubj = if (openMessage.subject.startsWith("Re:", true)) {
                                                        openMessage.subject
                                                    } else {
                                                        "Re: ${openMessage.subject}"
                                                    }
                                                    showCompose = true
                                                },
                                                onToggleFlag = {
                                                    val id = openMessage.id
                                                    messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it }
                                                    toastHost.show(
                                                        title = "Flag Updated",
                                                        icon = { SfIcon("flag.fill", null, tint = Color(0xFFFF9500)) }
                                                    )
                                                },
                                                onDelete = {
                                                    val id = openMessage.id
                                                    messages = messages.filterNot { it.id == id }
                                                    openMessageId = null
                                                    toastHost.show(
                                                        title = "Moved to Trash",
                                                        icon = { SfIcon("trash.fill", null, tint = GlasmioTheme.colors.destructive) }
                                                    )
                                                }
                                            )

                                            if (!showCompose && !showSettings) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterStart)
                                                        .width(24.dp)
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

                                // Welcome Overlay dissolving cleanly into stationary Inbox!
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
                            }
                        },
                        overlayContent = {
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
                                        icon = { SfIcon("paperplane.fill", null, tint = GlasmioTheme.colors.accent) }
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
                        }
                    )

                    GlasmioToastHost(toastHost)
                }
            }
        }
    }
}
