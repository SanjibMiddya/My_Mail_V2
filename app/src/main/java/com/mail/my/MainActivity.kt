package com.mail.my

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SampleMailData
import com.mail.my.data.settings.AuroraPalette
import com.mail.my.data.settings.EffectiveLiquidGlassConfig
import com.mail.my.data.settings.GlassSurfaceOpticalTuning
import com.mail.my.data.settings.GlassSurfaceStyle
import com.mail.my.data.settings.LiquidGlassConfig
import com.mail.my.data.settings.ThemeMode
import com.mail.my.ui.components.IosLiquidGlassMorphMenuHost
import com.mail.my.ui.components.rememberIosMorphMenuController
import com.mail.my.ui.screens.ComposeSheet
import com.mail.my.ui.screens.InboxScreen
import com.mail.my.ui.screens.MailboxesScreen
import com.mail.my.ui.screens.SettingsSheet
import com.mail.my.ui.screens.ThreadReaderScreen
import com.mail.my.ui.screens.WelcomeScreen
import com.mail.my.ui.shaders.AuroraWaveOverlay
import com.mail.my.ui.shaders.LocalHazeState
import com.mail.my.ui.theme.AppTheme
import com.mail.my.ui.theme.LocalLiquidGlassConfig
import com.mail.my.ui.theme.LocalScreenBackdrop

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

    var glassStyle by remember { mutableStateOf(GlassSurfaceStyle.LIQUID_GLASS) }
    var interactiveDrag by remember { mutableStateOf(true) }
    var liveBlurDp by remember { mutableFloatStateOf(4f) }
    var liveRefractionDp by remember { mutableFloatStateOf(26f) }
    var liveTintAlpha by remember { mutableFloatStateOf(0.20f) }

    var auroraEnabled by remember { mutableStateOf(false) }
    var auroraPalette by remember { mutableStateOf(AuroraPalette.COLORFUL) }
    var waveTriggerId by remember { mutableIntStateOf(0) }

    val customTuning = remember(liveBlurDp, liveRefractionDp, liveTintAlpha) {
        GlassSurfaceOpticalTuning(
            blurRadiusDp = liveBlurDp,
            refractionHeightDp = 14f,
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
            blurRadiusDp = (liveBlurDp + 8f).coerceAtMost(24f),
            tintOpacity = (liveTintAlpha + 0.14f).coerceAtMost(0.65f)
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

    var showWelcome by remember { mutableStateOf(true) }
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

    val anySheetOpen = showCompose || showSettings
    val recession by animateFloatAsState(
        targetValue = if (anySheetOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f),
        label = "card_recession"
    )
    val navProg by animateFloatAsState(
        targetValue = if (inboxOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "nav_prog"
    )
    val readerProg by animateFloatAsState(
        targetValue = if (openMessage != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "reader_prog"
    )

    BackHandler(enabled = showSettings || showCompose || openMessage != null || inboxOpen) {
        when {
            showSettings -> showSettings = false
            showCompose -> showCompose = false
            openMessage != null -> openMessageId = null
            inboxOpen -> inboxOpen = false
        }
    }

    val screenW = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }

    AppTheme(darkTheme = isDark) {
        val morphController = rememberIosMorphMenuController()
        // Dedicated morph menu backdrop — NEVER passed into descendants of Box(layerBackdrop(morphBackdrop))!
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
            ) {
                IosLiquidGlassMorphMenuHost(
                    backdrop = morphBackdrop,
                    controller = morphController
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 1f - recession * 0.07f
                                scaleX = s
                                scaleY = s
                                translationY = recession * 26f
                            }
                            .clip(RoundedCornerShape((recession * 26f).dp))
                            .then(
                                if (morphController.isActive && effectiveGlass.needsPopupsLiveBackdrop) {
                                    Modifier.layerBackdrop(morphBackdrop)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        if (showWelcome) {
                            WelcomeScreen(
                                isDark = isDark,
                                onToggleTheme = {
                                    themeMode = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                    waveTriggerId += 1
                                },
                                onTriggerWave = { waveTriggerId += 1 },
                                onEnterInbox = {
                                    showWelcome = false
                                    inboxOpen = true
                                }
                            )
                        } else {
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
                                    onReplayWelcome = { showWelcome = true }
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
                                        },
                                        onToggleFlag = { id ->
                                            messages = messages.map { if (it.id == id) it.copy(isFlagged = !it.isFlagged) else it }
                                        },
                                        onTrash = { id ->
                                            messages = messages.filterNot { it.id == id }
                                            if (openMessageId == id) openMessageId = null
                                        },
                                        onMarkAllRead = {
                                            messages = messages.map { it.copy(isUnread = false) }
                                        },
                                        onCompose = {
                                            composeReplyTo = ""
                                            composeReplySubj = ""
                                            showCompose = true
                                        },
                                        onOpenSettings = { showSettings = true },
                                        onToggleTheme = {
                                            themeMode = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                            waveTriggerId += 1
                                        }
                                    )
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
                                        },
                                        onDelete = {
                                            val id = openMessage.id
                                            messages = messages.filterNot { it.id == id }
                                            openMessageId = null
                                        }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showCompose,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f)
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 400f)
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
                                waveTriggerId += 1
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showSettings,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f)
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 400f)
                        ) + fadeOut()
                    ) {
                        SettingsSheet(
                            themeMode = themeMode,
                            onThemeModeChange = {
                                themeMode = it
                                waveTriggerId += 1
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
                            onTriggerWave = { waveTriggerId += 1 },
                            onReplayWelcome = { showWelcome = true },
                            onDismiss = { showSettings = false }
                        )
                    }
                }

                AuroraWaveOverlay(
                    auroraEnabled = auroraEnabled,
                    palette = auroraPalette,
                    waveTriggerId = waveTriggerId,
                    isDark = isDark
                )
            }
        }
    }
}
