package com.mail.my

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.net.Uri
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.FileProvider
import com.mail.my.data.contacts.AvatarPriorityPreset
import com.mail.my.data.contacts.DeviceContactsRepository
import com.mail.my.data.contacts.SenderAvatarResolver
import com.mail.my.data.storage.PersistedUiPrefs
import com.mail.my.data.storage.MailLocalStore
import com.mail.my.data.sync.ImapSmtpMailEngine
import com.mail.my.data.sync.MailServerFlag
import io.github.neoruaa.glasmio.glass.glasmioMenuAnchor
import com.mail.my.data.contacts.EmailSuggestion
import com.mail.my.data.model.AttachmentDraft
import com.mail.my.ui.components.Ios27DocumentPickerSheet
import com.mail.my.ui.components.Ios27PhotoPickerSheet
import com.mail.my.ui.components.Ios27VideoPickerSheet
import com.mail.my.ui.screens.ComposeAttachmentAction
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import java.io.File
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import androidx.navigation3.runtime.NavEntry
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.DraftSnapshot
import com.mail.my.data.model.InboxViewMode
import com.mail.my.data.model.MailCategory
import com.mail.my.data.model.MailFilterConfig
import com.mail.my.data.model.MailItem
import com.mail.my.data.model.SampleMailData
import com.mail.my.data.model.SearchFilterToken
import com.mail.my.data.model.SearchMailboxScope
import com.mail.my.data.model.ThemeMode
import com.mail.my.data.model.MailSyncWindow
import com.mail.my.notifications.MailLiveUpdateManager
import com.mail.my.notifications.MailSyncJobService
import com.mail.my.ui.components.AboutCategoriesSheet
import com.mail.my.ui.components.AddAccountFlowSheet
import com.mail.my.ui.components.CategorizeSenderSheet
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Brush
import com.mail.my.data.model.LiveUpdateKind
import com.mail.my.data.model.LiveUpdatePreferences
import com.mail.my.ui.components.ContactPosterSheet
import com.mail.my.ui.components.DocumentPreviewRequest
import com.mail.my.ui.components.DocumentViewerSheet
import com.mail.my.ui.components.FiltersSheet
import com.mail.my.ui.components.LiquidGlassToastHost
import com.mail.my.ui.components.NewMailboxSheet
import com.mail.my.ui.components.ReaderReplyActionSheet
import com.mail.my.ui.components.RemindMeSheet
import com.mail.my.ui.components.VipListSheet
import com.mail.my.ui.components.rememberLiquidGlassToastHostState
import com.mail.my.ui.screens.AppleMailConversationRow
import com.mail.my.ui.screens.ComposeSheet
import com.mail.my.ui.screens.GlassMaterialStudioScreen
import com.mail.my.ui.screens.InboxScreen
import com.mail.my.ui.screens.MailboxesScreen
import com.mail.my.ui.screens.SettingsScreen
import com.mail.my.ui.screens.ThreadReaderScreen
import com.mail.my.ui.screens.WelcomeScreen
import com.mail.my.ui.screens.welcomeWaveRevealEffect
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosDynamicTypeSize
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.GlasmioToolbarContactRow
import io.github.neoruaa.glasmio.glass.GlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import com.kyant.shapes.Capsule
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import io.github.neoruaa.glasmio.glass.LocalGlasmioTopBarEffect
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.rememberDetachedSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.rememberGlasmioMenuAnchorState
import io.github.neoruaa.glasmio.glass.rememberSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.LocalGlassAdaptiveLuminanceRange
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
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
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavDisplay
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavHeaderMotion
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioSearchTransition
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomToolbar
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSearchScopeBar
import io.github.neoruaa.glasmio.ui.GlasmioSearchToken
import io.github.neoruaa.glasmio.ui.GlasmioTextSelectionHost
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val ROUTE_MAILBOXES = "mailboxes"
private const val ROUTE_INBOX = "inbox"
private const val ROUTE_READER = "reader"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_GLASS_STUDIO = "glass_studio"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashRecorder()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        requestHighestRefreshRate()

        val contentHost = requireViewById<View>(android.R.id.content)
        setContent {
            var insetsReady by remember { mutableStateOf(false) }
            DisposableEffect(contentHost) {
                val reveal = Runnable { insetsReady = true }
                contentHost.setOnApplyWindowInsetsListener { host, insets ->
                    host.setOnApplyWindowInsetsListener(null)
                    host.post(reveal)
                    host.onApplyWindowInsets(insets)
                }
                contentHost.requestApplyInsets()
                contentHost.postDelayed(reveal, 120L)
                onDispose {
                    contentHost.setOnApplyWindowInsetsListener(null)
                    contentHost.removeCallbacks(reveal)
                }
            }
            if (insetsReady) {
                MyMailUiFreezeApp(
                    onWindowConfig = { dark, hdr ->
                        val controller = WindowCompat.getInsetsController(window, window.decorView)
                        controller.isAppearanceLightStatusBars = !dark
                        controller.isAppearanceLightNavigationBars = !dark
                        runCatching { configureGlassDynamicRange(window, hdr) }
                    }
                )
            }
        }
    }

    private fun installCrashRecorder() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sb = StringBuilder()
                sb.append("Thread: ").append(thread.name).append('\n')
                sb.append(throwable.javaClass.name).append(": ").append(throwable.message ?: "").append('\n')
                throwable.stackTrace.take(18).forEach { el ->
                    sb.append("  at ").append(el.toString()).append('\n')
                }
                throwable.cause?.let { c ->
                    sb.append("Caused by: ").append(c.javaClass.name).append(": ").append(c.message ?: "").append('\n')
                    c.stackTrace.take(10).forEach { el ->
                        sb.append("  at ").append(el.toString()).append('\n')
                    }
                }
                MailLocalStore.saveLastCrash(applicationContext, sb.toString())
            }
            prev?.uncaughtException(thread, throwable)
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
private fun MyMailUiFreezeApp(onWindowConfig: (isDark: Boolean, hdrEnabled: Boolean) -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current

    // Appearance & Glasmio 0.1.8 Liquid Glass state (persisted via MailLocalStore!)
    var themeMode by remember { mutableStateOf(MailLocalStore.getThemeMode(context)) }
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val savedUi = remember { MailLocalStore.loadUiPrefs(context) }
    var dynamicTypeSize by remember { mutableStateOf(savedUi.dynamicTypeSize) }
    var adaptiveGlass by remember { mutableStateOf(savedUi.adaptiveGlass) }
    var glassDiffusion by remember { mutableFloatStateOf(savedUi.glassDiffusion) }
    var progressiveTopBarBlur by remember { mutableStateOf(savedUi.progressiveTopBarBlur) }
    var reduceTransparency by remember { mutableStateOf(savedUi.reduceTransparency) }
    var hdrEffects by remember { mutableStateOf(savedUi.hdrEffects) }
    var avatarPriority by remember { mutableStateOf(savedUi.avatarPriority) }
    var livePrefs by remember { mutableStateOf(MailLocalStore.loadLivePrefs(context)) }
    var syncWindow by remember { mutableStateOf(MailLocalStore.getSyncWindow(context)) }
    var showSampleMails by remember { mutableStateOf(MailLocalStore.getShowSampleMails(context)) }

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

    // Runtime notification permission helper for Android 16 Live Updates
    var pendingLiveAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingLiveAction?.invoke()
        pendingLiveAction = null
    }
    fun runWithNotifPermission(action: () -> Unit) {
        if (!livePrefs.masterEnabled) return
        if (MailLiveUpdateManager.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingLiveAction = action
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Welcome overlay state — persisted so minimize & reopen from Recents NEVER restarts Welcome!
    var showWelcome by remember { mutableStateOf(!MailLocalStore.isWelcomeCompleted(context)) }
    var revealingWelcome by remember { mutableStateOf(false) }
    var welcomeRevealOriginPx by remember { mutableStateOf<Offset?>(null) }
    val welcomeRevealAnim = remember { Animatable(0f) }

    // Authentic Apple Mail 3D BackStack: Mailboxes -> Inbox -> Reader / Settings / Glass Studio
    val backStack = remember { mutableStateListOf(ROUTE_MAILBOXES, ROUTE_INBOX) }
    val currentRoute = backStack.lastOrNull() ?: ROUTE_MAILBOXES
    val headerMotion = remember { GlasmioNavHeaderMotion(ROUTE_INBOX) }
    // Live State<Float> map so GlasmioHeaderScrollState reads scroll collapse in real-time (ZERO double-title bug — Flaw #7!)
    val collapseStateMap = remember { mutableStateMapOf<String, State<Float>>() }
    // Reactive headerPadding holder so memoized NavEntry lambdas ALWAYS recompose when statusBars insets arrive!
    val liveHeaderPaddingState = remember { mutableStateOf(PaddingValues()) }
    val pageScrollMap = remember { mutableStateMapOf<String, ScrollableState?>() }

    val navigationScrollState = rememberGlasmioNavigationScrollState(
        scrollState = pageScrollMap[currentRoute],
        enabled = !showWelcome && currentRoute == ROUTE_INBOX
    )

    // Phase 2 Persistent Mail Data State (Real Live IMAP Accounts + Cached Messages + Optional Sample Preview)
    var accounts by remember {
        mutableStateOf(
            MailLocalStore.loadAccounts(context).takeIf { it.isNotEmpty() } ?: SampleMailData.initialAccounts
        )
    }
    var smartMailboxes by remember { mutableStateOf(MailLocalStore.loadSmartMailboxes(context, SampleMailData.initialSmartMailboxes)) }
    var vips by remember {
        mutableStateOf(MailLocalStore.loadVips(context) ?: SampleMailData.initialVips)
    }
    var messages by remember {
        mutableStateOf(
            buildList {
                addAll(MailLocalStore.loadSyncedMessages(context))
                if (MailLocalStore.getShowSampleMails(context)) {
                    addAll(SampleMailData.createInitialMessages())
                }
            }
        )
    }

    var mailboxesEditMode by remember { mutableStateOf(false) }
    var activeMailboxTitle by remember { mutableStateOf("Inbox") }
    var activeMailboxFilter by remember { mutableStateOf("all_inboxes") }
    var inboxViewMode by remember { mutableStateOf(savedUi.inboxViewMode) }
    var showContactPhotos by remember { mutableStateOf(savedUi.showContactPhotos) }
    var activeCategory by remember { mutableStateOf(MailCategory.PRIMARY) }
    var filterConfig by remember { mutableStateOf(MailFilterConfig()) }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var syncProgress by remember { mutableFloatStateOf(0f) }

    // Minimized Draft & Undo Send Live Countdown state
    var minimizedDraft by remember { mutableStateOf<DraftSnapshot?>(null) }
    var composeVisible by remember { mutableStateOf(false) }
    var composeInitialDraft by remember { mutableStateOf<DraftSnapshot?>(null) }
    var pendingSendDraft by remember { mutableStateOf<DraftSnapshot?>(null) }
    var pendingSentMailId by remember { mutableStateOf<String?>(null) }
    var undoSendSeconds by remember { mutableIntStateOf(0) }
    var undoSendJob by remember { mutableStateOf<Job?>(null) }
    var otpLiveJob by remember { mutableStateOf<Job?>(null) }
    var transferLiveJob by remember { mutableStateOf<Job?>(null) }

    // Search state (GlasmioFloatingSearch + Scope Bar + Removable Tokens!)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var searchScope by remember { mutableStateOf(SearchMailboxScope.ALL_MAILBOXES) }
    var searchTokens by remember { mutableStateOf(setOf<SearchFilterToken>()) }
    var searchSourceBounds by remember { mutableStateOf<Rect?>(null) }
    val searchTransition = rememberGlasmioSearchTransition(searchOpen)

    // Menus & Sheets state
    val inboxMenuAnchor = rememberGlasmioMenuAnchorState()
    val readerReplyMenuAnchor = rememberGlasmioMenuAnchorState()
    var contactsReloadTick by remember { mutableIntStateOf(0) }
    var deviceEmailContacts by remember { mutableStateOf<List<EmailSuggestion>>(emptyList()) }
    var contactPhotoMap by remember { mutableStateOf<Map<String, ImageBitmap>>(emptyMap()) }
    val composeAttachments = remember { mutableStateListOf<AttachmentDraft>() }
    var showComposePhotoPicker by remember { mutableStateOf(false) }
    var showComposeVideoPicker by remember { mutableStateOf(false) }
    var showComposeDocPicker by remember { mutableStateOf(false) }
    var pendingDiscardSnapshot by remember { mutableStateOf<DraftSnapshot?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var readerReplyMenuOpen by remember { mutableStateOf(false) }
    var activeReaderMessageId by remember { mutableStateOf<String?>(null) }
    var loadingFullReaderBody by remember { mutableStateOf(false) }
    var readerStepDirection by remember { mutableIntStateOf(1) }
    var docPreviewRequest by remember { mutableStateOf<DocumentPreviewRequest?>(null) }
    var contactPosterSender by remember { mutableStateOf<MailItem?>(null) }
    var inboxMenuOpen by remember { mutableStateOf(false) }
    var showFiltersSheet by remember { mutableStateOf(false) }
    var showAboutCategories by remember { mutableStateOf(false) }
    var showVipList by remember { mutableStateOf(false) }
    var showNewMailbox by remember { mutableStateOf(false) }
    var showAddAccount by remember { mutableStateOf(false) }
    var remindTarget by remember { mutableStateOf<MailItem?>(null) }
    var categorizeTarget by remember { mutableStateOf<MailItem?>(null) }
    var replyActionTarget by remember { mutableStateOf<MailItem?>(null) }
    var confirmTrashId by remember { mutableStateOf<String?>(null) }
    var recordedCrashReport by remember { mutableStateOf(MailLocalStore.loadLastCrash(context)) }

    val toastHost = rememberLiquidGlassToastHostState()

    val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val f = pendingCaptureFile
        if (saved && f != null && f.exists()) {
            val kb = (f.length() / 1024L).coerceAtLeast(1L)
            composeAttachments.add(
                AttachmentDraft(
                    id = "cam_img_${System.currentTimeMillis()}",
                    name = f.name,
                    sizeLabel = if (kb >= 1024L) String.format("%.1f MB", kb / 1024.0) else "$kb KB",
                    isImage = true,
                    uriString = Uri.fromFile(f).toString()
                )
            )
            toastHost.show("Photo Attached", f.name, icon = { SfIcon("camera", null, tint = Color(0xFF0A84FF)) })
        }
        pendingCaptureFile = null
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { saved ->
        val f = pendingCaptureFile
        if (saved && f != null && f.exists()) {
            val kb = (f.length() / 1024L).coerceAtLeast(1L)
            composeAttachments.add(
                AttachmentDraft(
                    id = "cam_vid_${System.currentTimeMillis()}",
                    name = f.name,
                    sizeLabel = if (kb >= 1024L) String.format("%.1f MB", kb / 1024.0) else "$kb KB",
                    isImage = false,
                    uriString = Uri.fromFile(f).toString()
                )
            )
            toastHost.show("Video Attached", f.name, icon = { SfIcon("video.fill", null, tint = Color(0xFF0A84FF)) })
        }
        pendingCaptureFile = null
    }

    fun launchCameraCapture(isVideo: Boolean) {
        runCatching {
            val dir = File(context.cacheDir, "captured").apply { mkdirs() }
            val ext = if (isVideo) "mp4" else "jpg"
            val prefix = if (isVideo) "VID_" else "IMG_"
            val outFile = File(dir, "$prefix${System.currentTimeMillis()}.$ext")
            pendingCaptureFile = outFile
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            if (isVideo) recordVideoLauncher.launch(uri) else takePhotoLauncher.launch(uri)
        }.onFailure {
            toastHost.show("Camera Unavailable", it.message, icon = { SfIcon("camera", null, tint = Color(0xFFFF3B30)) })
        }
    }

    // Priority-Ordered Multi-Source Avatar Engine (Disk Cache Frame 1 -> Contacts -> WhatsApp -> Gravatar -> Brand Logo!)
    var avatarRefreshTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(contactsReloadTick, avatarPriority, avatarRefreshTick, messages.size) {
        if (DeviceContactsRepository.hasContactsPermission(context)) {
            deviceEmailContacts = DeviceContactsRepository.loadAllEmailContacts(context)
        }
        val allEmails = messages.map { it.senderEmail.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        if (allEmails.isEmpty()) return@LaunchedEffect

        // 1. Instant disk cache load (zero network lag on open!)
        if (avatarRefreshTick == 0) {
            val cached = SenderAvatarResolver.loadCachedDiskAvatars(context, allEmails)
            if (cached.isNotEmpty()) {
                contactPhotoMap = contactPhotoMap + cached
            }
        }

        // 2. Extract phone hints from email signatures (`Ph: 8334867432`, `Mob: 8617778268`) for WhatsApp matching!
        val phoneRe = Regex("""(?:\+91[\s-]?)?([6-9]\d{9})""")
        val phoneHints = buildMap<String, String> {
            messages.forEach { m ->
                val em = m.senderEmail.trim().lowercase()
                if (em !in this) {
                    phoneRe.find(m.body)?.groupValues?.getOrNull(1)?.let { put(em, it) }
                }
            }
        }

        // 3. Resolve missing avatars strictly by user's selected priority preset!
        val resolved = SenderAvatarResolver.resolveAvatarsForEmails(
            context = context,
            emails = allEmails,
            preset = avatarPriority,
            senderPhonesHint = phoneHints,
            forceRefresh = avatarRefreshTick > 0
        )
        if (resolved.isNotEmpty()) {
            contactPhotoMap = if (avatarRefreshTick > 0) resolved else (contactPhotoMap + resolved)
        }
    }

    val mergedEmailSuggestions = remember(deviceEmailContacts, messages, accounts) {
        val seen = LinkedHashSet<String>()
        buildList {
            deviceEmailContacts.forEach { s ->
                if (seen.add(s.email.lowercase())) add(s)
            }
            messages.forEach { m ->
                if (seen.add(m.senderEmail.lowercase())) {
                    add(EmailSuggestion(name = m.senderName, email = m.senderEmail, fromDeviceContacts = false))
                }
            }
            accounts.forEach { a ->
                if (seen.add(a.email.lowercase())) {
                    add(EmailSuggestion(name = a.title, email = a.email, fromDeviceContacts = false))
                }
            }
        }
    }

    // Sync hoisted attachments whenever ComposeSheet opens
    LaunchedEffect(composeVisible, composeInitialDraft) {
        if (composeVisible) {
            composeAttachments.clear()
            composeInitialDraft?.attachments?.let { composeAttachments.addAll(it) }
        }
    }

    val filteredMailboxMessages = remember(messages, activeMailboxFilter) {
        when {
            activeMailboxFilter == "all_inboxes" -> messages.filter { it.folderName == "Inbox" }
            activeMailboxFilter == "vip" -> messages.filter { it.isVip }
            activeMailboxFilter == "unread" -> messages.filter { it.isUnread }
            activeMailboxFilter == "flagged" -> messages.filter { it.isFlagged }
            activeMailboxFilter == "remind_me" -> messages.filter { !it.reminderLabel.isNullOrBlank() }
            activeMailboxFilter == "attachments" -> messages.filter { it.hasAttachments }
            activeMailboxFilter == "today" -> messages.filter { it.isToday }
            activeMailboxFilter == "send_later" -> messages.filter { it.timestampLabel == "Scheduled" }
            activeMailboxFilter.startsWith("folder:") -> {
                val parts = activeMailboxFilter.split(":")
                val accId = parts.getOrNull(1).orEmpty()
                val folder = parts.getOrNull(2).orEmpty()
                messages.filter { it.accountId == accId && it.folderName.equals(folder, ignoreCase = true) }
            }
            else -> messages
        }
    }

    val searchMatches = remember(messages, filteredMailboxMessages, searchQuery.text, searchScope, searchTokens) {
        val base = if (searchScope == SearchMailboxScope.ALL_MAILBOXES) messages else filteredMailboxMessages
        val q = searchQuery.text.trim().lowercase()
        base.filter { m ->
            val textOk = q.isEmpty() ||
                m.senderName.lowercase().contains(q) ||
                m.senderEmail.lowercase().contains(q) ||
                m.subject.lowercase().contains(q) ||
                m.body.lowercase().contains(q)
            val tokOk = searchTokens.all { tok ->
                when (tok) {
                    SearchFilterToken.UNREAD -> m.isUnread
                    SearchFilterToken.FLAGGED -> m.isFlagged
                    SearchFilterToken.ATTACHMENTS -> m.hasAttachments
                    SearchFilterToken.VIP -> m.isVip
                    SearchFilterToken.TODAY -> m.isToday
                }
            }
            textOk && tokOk
        }
    }

    val pushRoute: (String) -> Unit = { route ->
        if (backStack.lastOrNull() != route) backStack.add(route)
    }
    val popRoute: () -> Unit = {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    fun copyTextToClipboard(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
    }

    // Android 16 Live Update launchers!
    val startOtpLiveUpdate: (sender: String, otpCode: String) -> Unit = { sender, otpCode ->
        runWithNotifPermission {
            otpLiveJob?.cancel()
            otpLiveJob = scope.launch {
                val total = 120
                val endTimeMs = System.currentTimeMillis() + total * 1000L
                MailLiveUpdateManager.showOtpLiveUpdate(context, sender, otpCode, endTimeMs, total, total)
                // Keep progress bar smooth while foregrounded; SystemUI chronometer ticks independently in background!
                while (isActive) {
                    val rem = ((endTimeMs - System.currentTimeMillis()) / 1000L).toInt()
                    if (rem <= 0) break
                    MailLiveUpdateManager.showOtpLiveUpdate(context, sender, otpCode, endTimeMs, rem, total)
                    delay(5000L)
                }
                MailLiveUpdateManager.cancel(context, MailLiveUpdateManager.NOTIF_ID_OTP)
            }
            toastHost.show(
                title = "OTP Live Update Active",
                body = "Code $otpCode pinned with Copy button",
                actionLabel = "Copy",
                onAction = {
                    copyTextToClipboard("OTP", otpCode)
                    MailLiveUpdateManager.cancel(context, MailLiveUpdateManager.NOTIF_ID_OTP)
                    otpLiveJob?.cancel()
                },
                icon = { SfIcon("key.fill", null, tint = Color(0xFF0A84FF)) }
            )
        }
    }

    val startSmartLiveUpdate: (MailItem) -> Unit = { msg ->
        val kind = msg.liveUpdateKind
        when {
            !msg.otpCode.isNullOrBlank() && livePrefs.otpEnabled -> startOtpLiveUpdate(msg.senderName, msg.otpCode)
            kind == LiveUpdateKind.DELIVERY && livePrefs.deliveryEnabled -> runWithNotifPermission {
                MailLiveUpdateManager.showSmartEventLiveUpdate(
                    context = context,
                    kind = kind,
                    title = msg.contextualActionTitle ?: msg.subject,
                    subtitle = msg.contextualActionSubtitle ?: msg.snippet,
                    shortPillText = msg.liveUpdateBadgeText ?: "Delivery",
                    progressPct = msg.liveUpdateProgressPct.coerceIn(10, 100)
                )
                toastHost.show("Delivery Live Update Active", msg.contextualActionTitle ?: msg.subject, icon = { SfIcon(kind.sfSymbol, null, tint = kind.accentColor) })
            }
            kind == LiveUpdateKind.TICKET && livePrefs.ticketEnabled -> runWithNotifPermission {
                MailLiveUpdateManager.showSmartEventLiveUpdate(
                    context = context,
                    kind = kind,
                    title = msg.contextualActionTitle ?: msg.subject,
                    subtitle = msg.contextualActionSubtitle ?: msg.snippet,
                    shortPillText = msg.liveUpdateBadgeText ?: "Ticket",
                    progressPct = msg.liveUpdateProgressPct.coerceIn(10, 100)
                )
                toastHost.show("Ticket Live Update Active", msg.contextualActionTitle ?: msg.subject, icon = { SfIcon(kind.sfSymbol, null, tint = kind.accentColor) })
            }
            (kind == LiveUpdateKind.BANK_DEBIT || kind == LiveUpdateKind.BANK_CREDIT || kind == LiveUpdateKind.REFUND) && livePrefs.financeEnabled -> runWithNotifPermission {
                MailLiveUpdateManager.showSmartEventLiveUpdate(
                    context = context,
                    kind = kind,
                    title = msg.contextualActionTitle ?: msg.subject,
                    subtitle = msg.contextualActionSubtitle ?: msg.snippet,
                    shortPillText = msg.liveUpdateBadgeText ?: kind.label,
                    progressPct = 100
                )
                toastHost.show("${kind.label} Live Update", msg.contextualActionTitle ?: msg.subject, icon = { SfIcon(kind.sfSymbol, null, tint = kind.accentColor) })
            }
        }
    }

    // Automatic OTP Validity Expiry -> Auto-Trash + Refractive Undo Toast (Feature #9!)
    LaunchedEffect(livePrefs.autoTrashExpiredOtp) {
        if (!livePrefs.autoTrashExpiredOtp) return@LaunchedEffect
        while (isActive) {
            delay(3000L)
            val now = System.currentTimeMillis()
            val expired = messages.filter { m ->
                val isReplyOrFwd = m.subject.trimStart().startsWith("re:", true) ||
                    m.subject.trimStart().startsWith("fw:", true) ||
                    m.subject.trimStart().startsWith("fwd:", true)
                val ageMs = (now - m.receivedAtMillis).coerceAtLeast(0L)
                m.folderName == "Inbox" &&
                    !m.otpCode.isNullOrBlank() &&
                    !m.hasAttachments &&
                    !m.isVip &&
                    !m.isFlagged &&
                    !isReplyOrFwd &&
                    ageMs < 24 * 3_600_000L &&
                    (m.otpExpiresAtMillis ?: (m.receivedAtMillis + 3_600_000L)) <= now
            }
            if (expired.isNotEmpty()) {
                val expIds = expired.map { it.id }.toSet()
                val snapshotBefore = messages
                messages = messages.map { if (it.id in expIds) it.copy(folderName = "Trash", isUnread = false) else it }
                MailLiveUpdateManager.cancel(context, MailLiveUpdateManager.NOTIF_ID_OTP)
                val first = expired.first()
                toastHost.show(
                    title = "Expired OTP Auto-Trashed",
                    body = "${first.senderName} (${first.otpCode})",
                    actionLabel = "Undo",
                    onAction = { messages = snapshotBefore },
                    durationMillis = 4_500L,
                    icon = { SfIcon("trash.fill", null, tint = Color(0xFFFF3B30)) }
                )
            }
        }
    }

    val startDownloadLiveUpdate: (String) -> Unit = { fileName ->
        runWithNotifPermission {
            transferLiveJob?.cancel()
            transferLiveJob = scope.launch {
                for (pct in 0..100 step 10) {
                    if (!isActive) break
                    MailLiveUpdateManager.showTransferLiveUpdate(context, fileName, pct, isUpload = false)
                    delay(350L)
                }
                MailLiveUpdateManager.cancel(context, MailLiveUpdateManager.NOTIF_ID_TRANSFER)
                toastHost.show(
                    title = "Saved to Downloads",
                    body = fileName,
                    icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
                )
            }
        }
    }

    val performUndoSend: () -> Unit = {
        undoSendJob?.cancel()
        undoSendSeconds = 0
        MailLiveUpdateManager.cancel(context, MailLiveUpdateManager.NOTIF_ID_UNDO_SEND)
        pendingSentMailId?.let { id -> messages = messages.filterNot { it.id == id } }
        pendingSentMailId = null
        pendingSendDraft?.let { draft ->
            composeInitialDraft = draft
            composeVisible = true
        }
        pendingSendDraft = null
        toastHost.show(
            title = "Send Undone",
            body = "Draft reopened for editing",
            icon = { SfIcon("arrowshape.turn.up.left", null, tint = Color(0xFF0A84FF)) }
        )
    }

    // Connect BroadcastReceiver callbacks back into live Compose state!
    DisposableEffect(Unit) {
        MailLiveUpdateManager.onOtpCopied = { code ->
            otpLiveJob?.cancel()
            toastHost.show(
                title = "OTP Copied",
                body = code,
                icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
            )
        }
        MailLiveUpdateManager.onUndoSendFromNotification = { performUndoSend() }
        MailLiveUpdateManager.onCancelTransfer = { transferLiveJob?.cancel() }
        MailLiveUpdateManager.onMarkReadFromNotification = { mailId ->
            messages = messages.map { if (it.id == mailId) it.copy(isUnread = false) else it }
        }
        onDispose {
            MailLiveUpdateManager.onOtpCopied = null
            MailLiveUpdateManager.onUndoSendFromNotification = null
            MailLiveUpdateManager.onCancelTransfer = null
            MailLiveUpdateManager.onMarkReadFromNotification = null
        }
    }

    // Persist ALL messages, accounts, VIPs, Smart Mailboxes & UI Settings automatically (ZERO reset on update!)
    LaunchedEffect(messages) { MailLocalStore.saveSyncedMessages(context, messages) }
    LaunchedEffect(accounts) { MailLocalStore.saveAccounts(context, accounts) }
    LaunchedEffect(vips) { MailLocalStore.saveVips(context, vips) }
    LaunchedEffect(smartMailboxes) { MailLocalStore.saveSmartMailboxes(context, smartMailboxes) }
    LaunchedEffect(dynamicTypeSize, adaptiveGlass, glassDiffusion, progressiveTopBarBlur, reduceTransparency, hdrEffects, inboxViewMode, showContactPhotos, avatarPriority) {
        MailLocalStore.saveUiPrefs(
            context,
            PersistedUiPrefs(
                dynamicTypeSize = dynamicTypeSize,
                adaptiveGlass = adaptiveGlass,
                glassDiffusion = glassDiffusion,
                progressiveTopBarBlur = progressiveTopBarBlur,
                reduceTransparency = reduceTransparency,
                hdrEffects = hdrEffects,
                inboxViewMode = inboxViewMode,
                showContactPhotos = showContactPhotos,
                avatarPriority = avatarPriority
            )
        )
    }

    // Core Mail Mutations (with Refractive Liquid Glass Undo Toasts + Real IMAP Flag Sync!)
    val toggleRead: (String) -> Unit = { id ->
        val target = messages.firstOrNull { it.id == id }
        val nextUnread = !(target?.isUnread ?: false)
        messages = messages.map { if (it.id == id) it.copy(isUnread = nextUnread) else it }
        if (target != null && !target.isSample && target.serverUid > 0L) {
            val acc = accounts.firstOrNull { it.id == target.accountId && it.isLiveConnected }
            val pwd = acc?.let { MailLocalStore.getAccountPassword(context, it.id) }
            if (acc != null && !pwd.isNullOrBlank()) {
                scope.launch {
                    ImapSmtpMailEngine.syncFlagToServer(acc, pwd, target.serverUid, MailServerFlag.SEEN, !nextUnread, target.serverFolderName)
                }
            }
        }
    }
    val toggleFlag: (String) -> Unit = { id ->
        val target = messages.firstOrNull { it.id == id }
        val nextFlag = !(target?.isFlagged ?: false)
        messages = messages.map { if (it.id == id) it.copy(isFlagged = nextFlag) else it }
        toastHost.show(
            title = "Flag Updated",
            icon = { SfIcon("flag.fill", null, tint = Color(0xFFFF9500)) }
        )
        if (target != null && !target.isSample && target.serverUid > 0L) {
            val acc = accounts.firstOrNull { it.id == target.accountId && it.isLiveConnected }
            val pwd = acc?.let { MailLocalStore.getAccountPassword(context, it.id) }
            if (acc != null && !pwd.isNullOrBlank()) {
                scope.launch {
                    ImapSmtpMailEngine.syncFlagToServer(acc, pwd, target.serverUid, MailServerFlag.FLAGGED, nextFlag, target.serverFolderName)
                }
            }
        }
    }
    val archiveMessage: (String) -> Unit = { id ->
        val old = messages.firstOrNull { it.id == id }
        if (old != null) {
            messages = messages.map { if (it.id == id) it.copy(folderName = "Archive") else it }
            if (currentRoute == ROUTE_READER && activeReaderMessageId == id) popRoute()
            if (!old.isSample && old.serverUid > 0L) {
                val acc = accounts.firstOrNull { it.id == old.accountId && it.isLiveConnected }
                val pwd = acc?.let { MailLocalStore.getAccountPassword(context, it.id) }
                if (acc != null && !pwd.isNullOrBlank()) {
                    scope.launch { ImapSmtpMailEngine.moveMessageOnServer(acc, pwd, old.serverUid, old.serverFolderName, "Archive") }
                }
            }
            toastHost.show(
                title = "Archived",
                body = old.subject,
                actionLabel = "Undo",
                onAction = { messages = messages.map { if (it.id == id) old else it } },
                icon = { SfIcon("archivebox.fill", null, tint = Color(0xFF5856D6)) }
            )
        }
    }
    val trashMessage: (String) -> Unit = { id ->
        val removed = messages.firstOrNull { it.id == id }
        if (removed != null) {
            val prevIdx = messages.indexOfFirst { it.id == id }.coerceAtLeast(0)
            messages = messages.map { if (it.id == id) it.copy(folderName = "Trash") else it }
            if (currentRoute == ROUTE_READER && activeReaderMessageId == id) popRoute()
            if (!removed.isSample && removed.serverUid > 0L) {
                val acc = accounts.firstOrNull { it.id == removed.accountId && it.isLiveConnected }
                val pwd = acc?.let { MailLocalStore.getAccountPassword(context, it.id) }
                if (acc != null && !pwd.isNullOrBlank()) {
                    scope.launch { ImapSmtpMailEngine.moveMessageOnServer(acc, pwd, removed.serverUid, removed.serverFolderName, "Trash") }
                }
            }
            toastHost.show(
                title = "Moved to Trash",
                body = removed.subject,
                actionLabel = "Undo",
                onAction = {
                    val list = messages.toMutableList()
                    list.add(prevIdx.coerceAtMost(list.size), removed)
                    messages = list
                },
                icon = { SfIcon("trash.fill", null, tint = Color(0xFFFF3B30)) }
            )
        }
    }
    var syncJobInFlight by remember { mutableStateOf(false) }

    val syncLiveAccounts: (showUi: Boolean, overrideWindow: MailSyncWindow?) -> Unit = { showUi, overrideWindow ->
        if (!syncJobInFlight) {
            scope.launch {
                syncJobInFlight = true
                if (showUi) {
                    isRefreshing = true
                    syncProgress = 0.14f
                }
                try {
                    val liveAccs = accounts.filter { it.isLiveConnected }
                    if (liveAccs.isEmpty()) {
                        if (showUi) {
                            for (step in 1..5) {
                                syncProgress = step / 5f
                                delay(120L)
                            }
                        }
                        return@launch
                    }

                    val activeWindow = overrideWindow ?: syncWindow
                    val vipSet = vips.map { it.second.lowercase() }.toSet()
                    val existingCacheById = messages.filter { !it.isSample }.associateBy { it.id }
                    val notifiedIds = MailLocalStore.loadNotifiedIds(context).toMutableSet()
                    val isFirstBaseline = notifiedIds.isEmpty() && existingCacheById.isEmpty()

                    val fetchedAll = mutableListOf<MailItem>()
                    var syncedCount = 0
                    var lastErr: String? = null

                    liveAccs.forEachIndexed { idx, acc ->
                        val pwd = MailLocalStore.getAccountPassword(context, acc.id)
                        if (!pwd.isNullOrBlank()) {
                            val res = ImapSmtpMailEngine.syncAccount(
                                account = acc,
                                password = pwd,
                                vipEmails = vipSet,
                                syncWindow = activeWindow,
                                existingCacheById = existingCacheById,
                                includeSecondaryFolders = true
                            )
                            res.onSuccess { list ->
                                fetchedAll.addAll(list)
                                syncedCount += 1
                            }.onFailure { err ->
                                lastErr = err.message ?: err.javaClass.simpleName
                            }
                        }
                        if (showUi) {
                            syncProgress = ((idx + 1).toFloat() / liveAccs.size.coerceAtLeast(1)).coerceIn(0.25f, 0.95f)
                        }
                    }

                    if (fetchedAll.isNotEmpty()) {
                        val fetchedIds = fetchedAll.map { it.id }.toSet()
                        val preservedSample = messages.filter { it.isSample && showSampleMails }
                        val nextMessages = (fetchedAll + preservedSample)
                            .sortedByDescending { it.receivedAtMillis }
                        messages = nextMessages
                        MailLocalStore.saveSyncedMessages(context, nextMessages)
                        MailLocalStore.setLastSyncMillis(context, System.currentTimeMillis())

                        if (isFirstBaseline) {
                            notifiedIds.addAll(fetchedAll.map { it.id })
                            MailLocalStore.saveNotifiedIds(context, notifiedIds)
                        } else {
                            val brandNewUnread = fetchedAll.filter { m ->
                                m.folderName == "Inbox" && m.isUnread && m.id !in notifiedIds
                            }
                            if (brandNewUnread.isNotEmpty()) {
                                notifiedIds.addAll(brandNewUnread.map { it.id })
                                MailLocalStore.saveNotifiedIds(context, notifiedIds)
                                if (livePrefs.newMailNotifications) {
                                    MailLiveUpdateManager.showNewMailBatchNotifications(context, brandNewUnread)
                                }
                                val freshOtp = brandNewUnread.firstOrNull { !it.otpCode.isNullOrBlank() }
                                if (freshOtp?.otpCode != null && livePrefs.masterEnabled && livePrefs.otpEnabled) {
                                    startOtpLiveUpdate(freshOtp.senderName, freshOtp.otpCode)
                                }
                            }
                        }
                    }

                    if (showUi) {
                        syncProgress = 1f
                        delay(140L)
                        if (syncedCount > 0) {
                            toastHost.show(
                                title = "All Folders Synced",
                                body = "${fetchedAll.size} emails · ${activeWindow.label}",
                                icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
                            )
                        } else if (!lastErr.isNullOrBlank()) {
                            toastHost.show(
                                title = "Sync Error",
                                body = lastErr,
                                icon = { SfIcon("nosign", null, tint = Color(0xFFFF3B30)) }
                            )
                        }
                    }
                } catch (t: Throwable) {
                    if (showUi) {
                        toastHost.show(
                            title = "Sync Error",
                            body = "${t.javaClass.simpleName}: ${t.message ?: "Connection failed"}",
                            icon = { SfIcon("nosign", null, tint = Color(0xFFFF3B30)) }
                        )
                    }
                } finally {
                    syncJobInFlight = false
                    isRefreshing = false
                    syncProgress = 0f
                }
            }
        }
    }
    val triggerSync: () -> Unit = { syncLiveAccounts(true, null) }

    // Exact Gmail-style launch: instant offline-first load with ZERO spinner on open!
    // Background 15-min JobService handles passive syncing & notifications; user pulls-to-refresh manually anytime!
    LaunchedEffect(Unit) {
        MailLiveUpdateManager.ensureAllChannels(context)
        if (accounts.any { it.isLiveConnected }) {
            MailSyncJobService.schedulePeriodicSync(context)
            // Only do an automatic silent initial fetch if disk cache is completely empty (brand-new account)
            val hasRealCache = messages.any { !it.isSample }
            if (!hasRealCache) {
                syncLiveAccounts(false, null)
            }
        }
    }

    // On-demand full HTML + inline `cid:` images loader whenever a real IMAP email is opened in Reader!
    LaunchedEffect(activeReaderMessageId) {
        val targetId = activeReaderMessageId ?: return@LaunchedEffect
        val msg = messages.firstOrNull { it.id == targetId } ?: return@LaunchedEffect
        if (msg.isSample || msg.serverUid <= 0L || msg.fullBodyLoaded) {
            loadingFullReaderBody = false
            return@LaunchedEffect
        }
        val acc = accounts.firstOrNull { it.id == msg.accountId && it.isLiveConnected } ?: return@LaunchedEffect
        val pwd = MailLocalStore.getAccountPassword(context, acc.id) ?: return@LaunchedEffect
        loadingFullReaderBody = true
        try {
            val res = ImapSmtpMailEngine.fetchFullMessage(acc, pwd, msg.serverUid, msg.serverFolderName)
            res.onSuccess { full ->
                messages = messages.map { m ->
                    if (m.id == targetId) {
                        m.copy(
                            body = full.plainBody,
                            htmlBody = full.htmlBody,
                            snippet = full.snippet,
                            attachments = full.attachments,
                            hasAttachments = full.attachments.isNotEmpty(),
                            attachmentName = full.attachments.firstOrNull()?.name ?: m.attachmentName,
                            attachmentSizeLabel = full.attachments.firstOrNull()?.sizeLabel ?: m.attachmentSizeLabel,
                            fullBodyLoaded = true
                        )
                    } else m
                }
            }
        } finally {
            loadingFullReaderBody = false
        }
    }
    val openReader: (MailItem) -> Unit = { msg ->
        messages = messages.map { if (it.id == msg.id) it.copy(isUnread = false) else it }
        activeReaderMessageId = msg.id
        readerStepDirection = 1
        pushRoute(ROUTE_READER)
    }
    val openReplyCompose: (MailItem, prefix: String) -> Unit = { msg, prefix ->
        val subj = if (msg.subject.startsWith(prefix, ignoreCase = true)) msg.subject else "$prefix ${msg.subject}"
        composeInitialDraft = DraftSnapshot(
            id = "reply_${System.currentTimeMillis()}",
            fromAccountId = msg.accountId,
            to = if (prefix == "Fwd:") "" else msg.senderEmail,
            subject = subj,
            body = "\n\nOn ${msg.timestampLabel}, ${msg.senderName} wrote:\n${msg.body}"
        )
        composeVisible = true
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
                welcomeRevealAnim.animateTo(1f, tween(durationMillis = 1280, easing = LinearEasing))
                MailLocalStore.setWelcomeCompleted(context, true)
                showWelcome = false
                revealingWelcome = false
                welcomeRevealAnim.snapTo(0f)
            }
        }
    }

    // Official Glasmio 0.1.8 Acyclic Backdrop Graph (ZERO cyclic crashes!)
    val navigationBackdrop = rememberLayerBackdrop()
    val bottomBackdrop = rememberSharedGlassBackdrop(navigationBackdrop, navigationBackdrop)
    val modalBackdrop = rememberDetachedSharedGlassBackdrop(bottomBackdrop) { true }

    val routeTitle: (String) -> String = { key ->
        when {
            key == ROUTE_MAILBOXES -> "Mailboxes"
            key == ROUTE_INBOX -> activeMailboxTitle
            key == ROUTE_SETTINGS -> "Settings"
            key == ROUTE_GLASS_STUDIO -> "Adaptive Glass"
            key == ROUTE_READER -> {
                val subj = messages.firstOrNull { it.id == activeReaderMessageId }?.subject ?: "Message"
                if (subj.length > 18) subj.take(17).trimEnd() + "…" else subj
            }
            else -> "Mail"
        }
    }

    GlasmioIconProvider(symbolTypeface = sfSymbolTypeface) {
        GlasmioTheme(
            isDark = isDark,
            colorScheme = colorScheme,
            typography = typography,
            appearance = appearance,
            dynamicTypeSize = dynamicTypeSize
        ) {
            val colors = GlasmioTheme.colors
            val topBarEffect = if (progressiveTopBarBlur) GlasmioTopBarEffect.ProgressiveBlur else GlasmioTopBarEffect.UIKit

            CompositionLocalProvider(
                LocalGlasmioTopBarEffect provides topBarEffect,
                LocalGlassAdaptiveLuminanceRange provides (0.2f..0.5f),
                LocalGlassBackdrop provides bottomBackdrop,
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
                                searchTokens = emptySet()
                            },
                            placeholder = "Search",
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
                                        top = resPadding.calculateTopPadding() + 8.dp,
                                        bottom = resPadding.calculateBottomPadding() + 20.dp
                                    )
                                ) {
                                    // Authentic Apple Mail Scope Bar (`4325.jpg`: All Mailboxes | Current Mailbox)
                                    item(key = "search_scope_bar") {
                                        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                            GlasmioSearchScopeBar(
                                                items = SearchMailboxScope.entries.map { it to it.label },
                                                selected = searchScope,
                                                onSelected = { searchScope = it },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }

                                    // Native GlasmioSearchToken removable filter pills + quick token adders!
                                    item(key = "search_tokens_row") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SearchFilterToken.entries.forEach { tok ->
                                                if (tok in searchTokens) {
                                                    GlasmioSearchToken(
                                                        label = tok.label,
                                                        onRemove = { searchTokens = searchTokens - tok }
                                                    )
                                                } else {
                                                    Row(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(colors.systemGray5)
                                                            .clickable { searchTokens = searchTokens + tok }
                                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        SfIcon(tok.sfSymbol, null, size = 12.dp, tint = colors.secondaryContent)
                                                        Text(tok.label, style = IosTypography.footnote, color = colors.secondaryContent)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (searchMatches.isEmpty()) {
                                        item(key = "search_empty") {
                                            GlasmioContentUnavailableView(
                                                GlasmioContentUnavailableConfiguration.search(
                                                    text = "No Results",
                                                    secondaryText = "Try searching by sender, subject, OTP, or keyword."
                                                )
                                            )
                                        }
                                    } else {
                                        val topHits = searchMatches.take(2)
                                        val moreResults = searchMatches.drop(2)

                                        item(key = "top_hits_hdr") {
                                            Text(
                                                text = "Top Hits",
                                                style = IosTypography.footnote,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.secondaryContent,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                            )
                                        }
                                        items(topHits.size, key = { "th_${topHits[it].id}" }) { idx ->
                                            val msg = topHits[idx]
                                            AppleMailConversationRow(
                                                item = msg,
                                                contactPhoto = contactPhotoMap[msg.senderEmail.lowercase()],
                                                showContactPhoto = showContactPhotos,
                                                selectMode = false,
                                                selected = false,
                                                showTopSeparator = idx > 0,
                                                onAvatarClick = { contactPosterSender = msg },
                                                onClick = {
                                                    searchOpen = false
                                                    searchQuery = TextFieldValue("")
                                                    openReader(msg)
                                                }
                                            )
                                        }

                                        if (moreResults.isNotEmpty()) {
                                            item(key = "more_res_hdr") {
                                                Text(
                                                    text = "More Results",
                                                    style = IosTypography.footnote,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.secondaryContent,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                                )
                                            }
                                            items(moreResults.size, key = { "mr_${moreResults[it].id}" }) { idx ->
                                                val msg = moreResults[idx]
                                                AppleMailConversationRow(
                                                    item = msg,
                                                    showContactPhoto = showContactPhotos,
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
                                        key == ROUTE_SETTINGS -> "gearshape"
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
                                                collapseProgress = {
                                                    collapseStateMap[key]?.value ?: if (key == ROUTE_READER || key == ROUTE_GLASS_STUDIO) 1f else 0f
                                                }
                                            )
                                        }
                                        val leadingGroups = if (key == ROUTE_MAILBOXES) emptyList() else listOf(
                                            GlasmioHeaderGroup("nav", listOf(backAction(key)))
                                        )
                                        val trailingGroups = when {
                                            // Mailboxes Top-Right: Edit / Done (`4332.jpg` / `4334.jpg`!)
                                            key == ROUTE_MAILBOXES -> listOf(
                                                GlasmioHeaderGroup(
                                                    key = "mbx_actions",
                                                    actions = listOf(
                                                        GlasmioHeaderAction(
                                                            key = "mbx.edit",
                                                            visualKey = if (mailboxesEditMode) "checkmark" else "gearshape",
                                                            contentDescription = if (mailboxesEditMode) "Done" else "Edit",
                                                            onClick = { mailboxesEditMode = !mailboxesEditMode }
                                                        ) {
                                                            SfIcon(
                                                                systemName = if (mailboxesEditMode) "checkmark" else "checklist",
                                                                contentDescription = null,
                                                                tint = if (mailboxesEditMode) colors.accent else colors.content
                                                            )
                                                        },
                                                        GlasmioHeaderAction(
                                                            key = "mbx.settings",
                                                            visualKey = "gearshape",
                                                            contentDescription = "Settings",
                                                            onClick = { pushRoute(ROUTE_SETTINGS) }
                                                        ) { SfIcon("gearshape", null) }
                                                    )
                                                )
                                            )

                                            // Inbox Top-Right: Select + ••• (`4326.jpg`, `4327.jpg`!)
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

                                            // Thread Reader Top-Right: `^` / `v` Previous/Next with vertical Up/Down animation (Flaw #5!)
                                            key == ROUTE_READER -> {
                                                val idx = filteredMailboxMessages.indexOfFirst { it.id == activeReaderMessageId }
                                                val hasPrev = idx > 0
                                                val hasNext = idx in 0 until filteredMailboxMessages.lastIndex
                                                listOf(
                                                    GlasmioHeaderGroup(
                                                        key = "reader_step",
                                                        actions = listOf(
                                                            GlasmioHeaderAction(
                                                                key = "reader.prev",
                                                                visualKey = "chevron.up",
                                                                contentDescription = "Previous Message",
                                                                enabled = hasPrev,
                                                                onClick = {
                                                                    if (hasPrev) {
                                                                        readerStepDirection = -1
                                                                        activeReaderMessageId = filteredMailboxMessages[idx - 1].id
                                                                    }
                                                                }
                                                            ) { SfIcon("chevron.up", null) },
                                                            GlasmioHeaderAction(
                                                                key = "reader.next",
                                                                visualKey = "chevron.down",
                                                                contentDescription = "Next Message",
                                                                enabled = hasNext,
                                                                onClick = {
                                                                    if (hasNext) {
                                                                        readerStepDirection = 1
                                                                        activeReaderMessageId = filteredMailboxMessages[idx + 1].id
                                                                    }
                                                                }
                                                            ) { SfIcon("chevron.down", null) }
                                                        )
                                                    )
                                                )
                                            }

                                            key == ROUTE_SETTINGS -> listOf(
                                                GlasmioHeaderGroup(
                                                    key = "settings_actions",
                                                    actions = listOf(
                                                        GlasmioHeaderAction(
                                                            key = "settings.theme",
                                                            visualKey = if (isDark) "sun.max" else "moon",
                                                            contentDescription = "Toggle Theme",
                                                            onClick = { themeMode = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK }
                                                        ) { SfIcon(if (isDark) "sun.max" else "moon", null) }
                                                    )
                                                )
                                            )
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
                                            // Crisp, tight iOS 27 Bottom Progressive Blur ONLY behind the bottom bar (Fix #2!)
                                            // (Top progressive blur is handled cleanly by GlasmioPageBody's own header band!)
                                            val edgeBase = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(78.dp)
                                                    .progressiveBlurBackdrop(
                                                        backdrop = navigationBackdrop,
                                                        active = !reduceTransparency,
                                                        alpha = { (1f - searchMorph).coerceIn(0f, 1f) },
                                                        maxRadius = 9.dp,
                                                        bottomEdge = true
                                                    )
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colorStops = arrayOf(
                                                                0f to Color.Transparent,
                                                                0.55f to edgeBase.copy(alpha = 0.24f),
                                                                1f to edgeBase.copy(alpha = 0.76f)
                                                            )
                                                        )
                                                    )
                                            )
                                            GlasmioBackdropProvider(bottomBackdrop) {
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .fillMaxWidth()
                                                        .navigationBarsPadding()
                                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                                        .glasmioNavigationScrollHint(navigationScrollState.scrollHintProgress)
                                                        .graphicsLayer {
                                                            alpha = (1f - searchMorph).coerceIn(0f, 1f)
                                                            val s = 1f - 0.06f * searchMorph
                                                            scaleX = s
                                                            scaleY = s
                                                            transformOrigin = TransformOrigin(
                                                                if (layoutDirection == LayoutDirection.Rtl) 0f else 1f,
                                                                1f
                                                            )
                                                        },
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    // Main Apple Mail Bottom Chrome
                                                    when {
                                                        currentRoute == ROUTE_MAILBOXES && mailboxesEditMode -> {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.End
                                                            ) {
                                                                GlasmioButton(
                                                                    onClick = { showNewMailbox = true },
                                                                    backdrop = bottomBackdrop,
                                                                    size = GlasmioButtonSize.Medium
                                                                ) { Text("New Mailbox", fontWeight = FontWeight.SemiBold) }
                                                            }
                                                        }

                                                        currentRoute == ROUTE_MAILBOXES -> {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.End
                                                            ) {
                                                                GlasmioIconButton(
                                                                    onClick = {
                                                                        composeInitialDraft = null
                                                                        composeVisible = true
                                                                    },
                                                                    backdrop = bottomBackdrop
                                                                ) { SfIcon("square.and.pencil", "Compose") }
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
                                                                        selectedIds.forEach(archiveMessage)
                                                                        selectMode = false
                                                                        selectedIds = emptySet()
                                                                    },
                                                                    modifier = Modifier.weight(1f),
                                                                    backdrop = bottomBackdrop,
                                                                    enabled = selectedIds.isNotEmpty()
                                                                ) { Text("Archive") }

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

                                                        // 2-STATE ORIGINAL APPLE MAIL BOTTOM BAR (`4330.jpg`, `4326.jpg`!)
                                                        // State A (Filtered): [Blue Filter] + [Filtered by ...] + [Search Circle] + [Compose Circle]
                                                        // State B (Normal):   [Filter] — [Search Pill] — [Compose]
                                                        currentRoute == ROUTE_INBOX && filterConfig.isActive -> {
                                                            GlasmioToolbarContactRow(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                backdrop = bottomBackdrop
                                                            ) {
                                                                GlasmioIconButton(
                                                                    onClick = { filterConfig = MailFilterConfig() },
                                                                    backdrop = bottomBackdrop,
                                                                    emphasis = GlassEmphasis.Prominent
                                                                ) {
                                                                    SfIcon("line.3.horizontal.decrease", "Clear Filters", tint = Color.White)
                                                                }
                                                                Column(
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .clip(ContinuousRoundedRectangle(14.dp))
                                                                        .clickable { showFiltersSheet = true }
                                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                                ) {
                                                                    Text("Filtered by", style = IosTypography.caption2, color = colors.secondaryContent)
                                                                    Text(
                                                                        text = filterConfig.summaryLabel,
                                                                        style = IosTypography.caption1,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = colors.accent,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                                GlasmioIconButton(
                                                                    onClick = { searchOpen = true },
                                                                    modifier = Modifier.onGloballyPositioned { searchSourceBounds = it.boundsInWindow() },
                                                                    backdrop = bottomBackdrop
                                                                ) { SfIcon("magnifyingglass", "Search") }

                                                                GlasmioIconButton(
                                                                    onClick = {
                                                                        composeInitialDraft = null
                                                                        composeVisible = true
                                                                    },
                                                                    backdrop = bottomBackdrop
                                                                ) { SfIcon("square.and.pencil", "Compose") }
                                                            }
                                                        }

                                                        currentRoute == ROUTE_INBOX -> {
                                                            GlasmioToolbarContactRow(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                backdrop = bottomBackdrop
                                                            ) {
                                                                GlasmioIconButton(
                                                                    onClick = { filterConfig = filterConfig.copy(unreadOnly = !filterConfig.unreadOnly) },
                                                                    onLongClick = { showFiltersSheet = true },
                                                                    backdrop = bottomBackdrop
                                                                ) { SfIcon("line.3.horizontal.decrease", "Filter") }

                                                                GlasmioButton(
                                                                    onClick = { searchOpen = true },
                                                                    modifier = Modifier
                                                                        .weight(1f)
                                                                        .onGloballyPositioned { searchSourceBounds = it.boundsInWindow() },
                                                                    backdrop = bottomBackdrop
                                                                ) {
                                                                    SfIcon("magnifyingglass", null, size = 16.dp, tint = colors.secondaryContent)
                                                                    Spacer(Modifier.width(8.dp))
                                                                    Text("Search", style = IosTypography.body, color = colors.secondaryContent)
                                                                }

                                                                GlasmioIconButton(
                                                                    onClick = {
                                                                        composeInitialDraft = null
                                                                        composeVisible = true
                                                                    },
                                                                    backdrop = bottomBackdrop
                                                                ) { SfIcon("square.and.pencil", "Compose") }
                                                            }
                                                        }

                                                        // Truly Compact iOS 27 Reader Utility Pill (~136dp tight fit, uniform 21.dp icons, native Glasmio SDF morph anchor!)
                                                        currentRoute == ROUTE_READER -> {
                                                            val msg = messages.firstOrNull { it.id == activeReaderMessageId }
                                                            if (msg != null) {
                                                                val pillHeight = GlasmioTheme.dimensions.iconButtonSize
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                                ) {
                                                                    GlassSurface(
                                                                        backdrop = bottomBackdrop,
                                                                        shape = Capsule(),
                                                                        nativeNavigationFlex = true,
                                                                        modifier = Modifier.height(pillHeight)
                                                                    ) {
                                                                        val adaptiveInk = LocalContentColor.current
                                                                        Row(
                                                                            modifier = Modifier.padding(horizontal = 6.dp),
                                                                            verticalAlignment = Alignment.CenterVertically,
                                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                                        ) {
                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .size(40.dp)
                                                                                    .clip(CircleShape)
                                                                                    .clickable(
                                                                                        interactionSource = remember { MutableInteractionSource() },
                                                                                        indication = null
                                                                                    ) { confirmTrashId = msg.id },
                                                                                contentAlignment = Alignment.Center
                                                                            ) { SfIcon("trash", "Trash", size = 21.dp, tint = colors.destructive) }

                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .size(40.dp)
                                                                                    .clip(CircleShape)
                                                                                    .clickable(
                                                                                        interactionSource = remember { MutableInteractionSource() },
                                                                                        indication = null
                                                                                    ) { archiveMessage(msg.id) },
                                                                                contentAlignment = Alignment.Center
                                                                            ) { SfIcon("archivebox", "Archive", size = 21.dp, tint = adaptiveInk) }

                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .size(40.dp)
                                                                                    .clip(CircleShape)
                                                                                    .glasmioMenuAnchor(readerReplyMenuAnchor, onOpenMenu = { readerReplyMenuOpen = true })
                                                                                    .clickable(
                                                                                        interactionSource = remember { MutableInteractionSource() },
                                                                                        indication = null
                                                                                    ) { readerReplyMenuOpen = true },
                                                                                contentAlignment = Alignment.Center
                                                                            ) { SfIcon("arrowshape.turn.up.left", "Reply", size = 21.dp, tint = colors.accent) }
                                                                        }
                                                                    }

                                                                    GlasmioIconButton(
                                                                        onClick = {
                                                                            composeInitialDraft = null
                                                                            composeVisible = true
                                                                        },
                                                                        size = pillHeight,
                                                                        backdrop = bottomBackdrop
                                                                    ) { SfIcon("square.and.pencil", "New Message") }
                                                                }
                                                            }
                                                        }
                                                    }

                                                    // Minimized Draft Dock Pill (`4332.jpg` / `4327.jpg` -> "New Message"!)
                                                    minimizedDraft?.let { draft ->
                                                        GlassSurface(
                                                            backdrop = bottomBackdrop,
                                                            material = NavigationGlassMaterial.RegularMedium,
                                                            shape = ContinuousRoundedRectangle(18.dp),
                                                            onClick = {
                                                                composeInitialDraft = draft
                                                                minimizedDraft = null
                                                                composeVisible = true
                                                            },
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.Center
                                                            ) {
                                                                Text(
                                                                    text = draft.subject.ifBlank { "New Message" },
                                                                    style = IosTypography.subheadline,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = LocalContentColor.current,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                ) { headerPadding ->
                                    liveHeaderPaddingState.value = headerPadding
                                    GlasmioNavDisplay(
                                        backStack = backStack,
                                        motion = headerMotion,
                                        modifier = Modifier.fillMaxSize(),
                                        swipeBackEnabled = !showWelcome && !searchOpen && !composeVisible,
                                        onBack = popRoute
                                    ) { entryKey ->
                                        NavEntry(key = entryKey, contentKey = entryKey) {
                                            val currentHeaderPadding = liveHeaderPaddingState.value
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .then(
                                                        if (currentRoute == entryKey) {
                                                            Modifier.nestedScroll(navigationScrollState.nestedScrollConnection)
                                                        } else Modifier
                                                    )
                                            ) {
                                                val extraDraftSpace = if (minimizedDraft != null) 56.dp else 0.dp
                                                when {
                                                    entryKey == ROUTE_MAILBOXES -> {
                                                        MailboxesScreen(
                                                            smartMailboxes = smartMailboxes,
                                                            onReorderSmartMailboxes = { smartMailboxes = it },
                                                            onToggleSmartMailbox = { k ->
                                                                smartMailboxes = smartMailboxes.map {
                                                                    if (it.key == k) it.copy(enabled = !it.enabled) else it
                                                                }
                                                            },
                                                            accounts = accounts,
                                                            messages = messages,
                                                            editMode = mailboxesEditMode,
                                                            headerPadding = currentHeaderPadding,
                                                            bottomPadding = 76.dp + extraDraftSpace,
                                                            onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                            onBindCollapseState = { collapseStateMap[entryKey] = it },
                                                            onSelectMailbox = { title, filterKey ->
                                                                activeMailboxTitle = title
                                                                activeMailboxFilter = filterKey
                                                                selectMode = false
                                                                selectedIds = emptySet()
                                                                filterConfig = MailFilterConfig()
                                                                pushRoute(ROUTE_INBOX)
                                                            },
                                                            onOpenVipList = { showVipList = true },
                                                            onOpenAddAccount = { showAddAccount = true }
                                                        )
                                                    }

                                                    entryKey == ROUTE_INBOX -> {
                                                        InboxScreen(
                                                            title = activeMailboxTitle,
                                                            messages = filteredMailboxMessages,
                                                            contactPhotos = contactPhotoMap,
                                                            supportsCategories = activeMailboxFilter == "all_inboxes" || activeMailboxFilter.endsWith(":Inbox", ignoreCase = true),
                                                            viewMode = inboxViewMode,
                                                            showContactPhotos = showContactPhotos,
                                                            activeCategory = activeCategory,
                                                            onSelectCategory = { activeCategory = it },
                                                            filterConfig = filterConfig,
                                                            undoSendSeconds = undoSendSeconds,
                                                            onUndoSend = performUndoSend,
                                                            selectMode = selectMode,
                                                            selectedIds = selectedIds,
                                                            onToggleSelectId = { id ->
                                                                selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                                                            },
                                                            isRefreshing = isRefreshing,
                                                            syncProgress = syncProgress,
                                                            onRefresh = triggerSync,
                                                            headerPadding = currentHeaderPadding,
                                                            bottomPadding = 86.dp + extraDraftSpace,
                                                            onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                            onBindCollapseState = { collapseStateMap[entryKey] = it },
                                                            onOpenMessage = openReader,
                                                            onAvatarClick = { contactPosterSender = it },
                                                            onReplyMessage = { openReplyCompose(it, "Re:") },
                                                            onToggleRead = toggleRead,
                                                            onToggleFlag = toggleFlag,
                                                            onArchive = archiveMessage,
                                                            onTrash = trashMessage,
                                                            onQuickRemind = { msg, whenLabel ->
                                                                messages = messages.map {
                                                                    if (it.id == msg.id) it.copy(reminderLabel = whenLabel) else it
                                                                }
                                                                toastHost.show(
                                                                    title = "Reminder Set",
                                                                    body = whenLabel,
                                                                    icon = { SfIcon("clock.fill", null, tint = Color(0xFF5856D6)) }
                                                                )
                                                            },
                                                            onOpenCustomRemind = { remindTarget = it },
                                                            onOpenCategorizeSender = { categorizeTarget = it },
                                                            onCopyOtp = { code ->
                                                                copyTextToClipboard("OTP", code)
                                                                toastHost.show(
                                                                    title = "Copied Code $code",
                                                                    icon = { SfIcon("doc.on.doc", null, tint = colors.accent) }
                                                                )
                                                            },
                                                            onPinLiveUpdate = { msg -> startSmartLiveUpdate(msg) }
                                                        )
                                                    }

                                                    entryKey == ROUTE_READER -> {
                                                        val msg = messages.firstOrNull { it.id == activeReaderMessageId }
                                                        if (msg != null) {
                                                            ThreadReaderScreen(
                                                                message = msg,
                                                                contactPhoto = contactPhotoMap[msg.senderEmail.lowercase()],
                                                                isLoadingFullBody = loadingFullReaderBody,
                                                                stepDirection = readerStepDirection,
                                                                headerPadding = currentHeaderPadding,
                                                                bottomPadding = 90.dp + extraDraftSpace,
                                                                onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                                onBindCollapseState = { collapseStateMap[entryKey] = it },
                                                                onAvatarClick = { contactPosterSender = it },
                                                                onUnsubscribe = {
                                                                    toastHost.show(
                                                                        title = "Unsubscribed",
                                                                        body = msg.senderName,
                                                                        icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
                                                                    )
                                                                },
                                                                onCopyOtp = { code ->
                                                                    copyTextToClipboard("OTP", code)
                                                                    toastHost.show(
                                                                        title = "Copied Code $code",
                                                                        icon = { SfIcon("doc.on.doc", null, tint = colors.accent) }
                                                                    )
                                                                },
                                                                onDismissFalseOtp = { mailId ->
                                                                    messages = messages.map { m ->
                                                                        if (m.id == mailId) {
                                                                            m.copy(
                                                                                otpCode = null,
                                                                                otpExpiresAtMillis = null,
                                                                                liveUpdateKind = null,
                                                                                liveUpdateBadgeText = null,
                                                                                contextualActionTitle = null,
                                                                                contextualActionSubtitle = null,
                                                                                prioritySummary = null
                                                                            )
                                                                        } else m
                                                                    }
                                                                    toastHost.show("OTP Tag Removed", icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) })
                                                                },
                                                                onPinLiveUpdate = { m -> startSmartLiveUpdate(m) },
                                                                onPreviewAttachment = { fileName, sz ->
                                                                    docPreviewRequest = DocumentPreviewRequest(fileName, sz, null, isOwnAttachment = false)
                                                                },
                                                                onDownloadRealAttachment = { targetMsg, attMeta ->
                                                                    val acc = accounts.firstOrNull { it.id == targetMsg.accountId && it.isLiveConnected }
                                                                    val pwd = acc?.let { MailLocalStore.getAccountPassword(context, it.id) }
                                                                    if (acc != null && !pwd.isNullOrBlank() && targetMsg.serverUid > 0L) {
                                                                        toastHost.show("Downloading ${attMeta.name}", icon = { SfIcon("arrow.down.circle", null, tint = colors.accent) })
                                                                        scope.launch {
                                                                            val res = ImapSmtpMailEngine.downloadAttachment(context, acc, pwd, targetMsg.serverUid, attMeta, targetMsg.serverFolderName)
                                                                            res.onSuccess { file ->
                                                                                docPreviewRequest = DocumentPreviewRequest(
                                                                                    name = attMeta.name,
                                                                                    sizeLabel = attMeta.sizeLabel,
                                                                                    uriString = Uri.fromFile(file).toString(),
                                                                                    isOwnAttachment = false
                                                                                )
                                                                            }.onFailure { err ->
                                                                                toastHost.show("Download Failed", err.message, icon = { SfIcon("nosign", null, tint = colors.destructive) })
                                                                            }
                                                                        }
                                                                    } else {
                                                                        docPreviewRequest = DocumentPreviewRequest(attMeta.name, attMeta.sizeLabel, null, isOwnAttachment = false)
                                                                    }
                                                                },
                                                                onBlockSender = {
                                                                    val nextBlock = !msg.isBlocked
                                                                    messages = messages.map {
                                                                        if (it.senderEmail == msg.senderEmail) it.copy(isBlocked = nextBlock) else it
                                                                    }
                                                                    toastHost.show(
                                                                        title = if (nextBlock) "Sender Blocked" else "Sender Unblocked",
                                                                        body = msg.senderName,
                                                                        icon = { SfIcon("nosign", null, tint = colors.destructive) }
                                                                    )
                                                                }
                                                            )
                                                        }
                                                    }

                                                    entryKey == ROUTE_SETTINGS -> {
                                                        SettingsScreen(
                                                            themeMode = themeMode,
                                                            onThemeModeChange = {
                                                                themeMode = it
                                                                MailLocalStore.setThemeMode(context, it)
                                                            },
                                                            dynamicTypeSize = dynamicTypeSize,
                                                            onDynamicTypeSizeChange = { dynamicTypeSize = it },
                                                            adaptiveGlass = adaptiveGlass,
                                                            onAdaptiveGlassChange = { adaptiveGlass = it },
                                                            glassDiffusion = glassDiffusion,
                                                            onGlassDiffusionChange = { glassDiffusion = it },
                                                            progressiveTopBarBlur = progressiveTopBarBlur,
                                                            onProgressiveTopBarBlurChange = { progressiveTopBarBlur = it },
                                                            reduceTransparency = reduceTransparency,
                                                            onReduceTransparencyChange = { reduceTransparency = it },
                                                            hdrEffects = hdrEffects,
                                                            onHdrEffectsChange = { hdrEffects = it },
                                                            accounts = accounts,
                                                            syncWindow = syncWindow,
                                                            onSyncWindowChange = { nextWin ->
                                                                syncWindow = nextWin
                                                                MailLocalStore.setSyncWindow(context, nextWin)
                                                                if (accounts.any { it.isLiveConnected }) {
                                                                    syncLiveAccounts(true, nextWin)
                                                                }
                                                            },
                                                            avatarPriority = avatarPriority,
                                                            onAvatarPriorityChange = { nextPreset ->
                                                                avatarPriority = nextPreset
                                                                SenderAvatarResolver.clearDiskCache(context)
                                                                contactPhotoMap = emptyMap()
                                                                avatarRefreshTick += 1
                                                                toastHost.show("Avatar Priority Updated", nextPreset.label, icon = { SfIcon("person.crop.circle", null, tint = colors.accent) })
                                                            },
                                                            onRefreshAvatars = {
                                                                SenderAvatarResolver.clearDiskCache(context)
                                                                contactPhotoMap = emptyMap()
                                                                avatarRefreshTick += 1
                                                                toastHost.show("Refreshing Sender Avatars…", icon = { SfIcon("arrow.clockwise", null, tint = colors.accent) })
                                                            },
                                                            showSampleMails = showSampleMails,
                                                            onShowSampleMailsChange = { enabled ->
                                                                showSampleMails = enabled
                                                                MailLocalStore.setShowSampleMails(context, enabled)
                                                                messages = if (enabled) {
                                                                    val existingIds = messages.map { it.id }.toSet()
                                                                    messages + SampleMailData.createInitialMessages().filter { it.id !in existingIds }
                                                                } else {
                                                                    messages.filterNot { it.isSample }
                                                                }
                                                            },
                                                            onSyncAllAccounts = { syncLiveAccounts(true, null) },
                                                            onRemoveAccount = { accId ->
                                                                MailLocalStore.removeAccountPassword(context, accId)
                                                                val remaining = accounts.filterNot { it.id == accId }
                                                                accounts = remaining.ifEmpty { SampleMailData.initialAccounts }
                                                                messages = messages.filterNot { it.accountId == accId }
                                                                toastHost.show("Account Removed", icon = { SfIcon("trash.fill", null, tint = colors.destructive) })
                                                            },
                                                            livePrefs = livePrefs,
                                                            onLivePrefsChange = {
                                                                livePrefs = it
                                                                MailLocalStore.saveLivePrefs(context, it)
                                                            },
                                                            onTestLiveUpdate = { kind ->
                                                                val match = messages.firstOrNull { it.liveUpdateKind == kind }
                                                                if (match != null) {
                                                                    startSmartLiveUpdate(match)
                                                                } else {
                                                                    startOtpLiveUpdate("GitHub Security", "G7@k9P")
                                                                }
                                                            },
                                                            onTestNewMailNotification = {
                                                                val sample = messages.firstOrNull() ?: SampleMailData.createInitialMessages().first()
                                                                runWithNotifPermission {
                                                                    MailLiveUpdateManager.showNewMailNotification(context, sample)
                                                                    toastHost.show("New Mail Notification Sent", sample.senderName, icon = { SfIcon("envelope.badge", null, tint = colors.accent) })
                                                                }
                                                            },
                                                            onTestOtpAutoTrash = {
                                                                val otpMsg = messages.firstOrNull { it.folderName == "Inbox" && !it.otpCode.isNullOrBlank() }
                                                                if (otpMsg != null) {
                                                                    // Expire it right now so the live Auto-Trash monitor sweeps it cleanly!
                                                                    messages = messages.map {
                                                                        if (it.id == otpMsg.id) it.copy(otpExpiresAtMillis = System.currentTimeMillis() - 1000L) else it
                                                                    }
                                                                } else {
                                                                    toastHost.show("No active OTP in Inbox", icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) })
                                                                }
                                                            },
                                                            headerPadding = currentHeaderPadding,
                                                            bottomPadding = 24.dp,
                                                            onBindPageScroll = { pageScrollMap[entryKey] = it },
                                                            onBindCollapseState = { collapseStateMap[entryKey] = it },
                                                            onOpenAddAccount = { showAddAccount = true },
                                                            onOpenGlassStudio = { pushRoute(ROUTE_GLASS_STUDIO) },
                                                            onReplayWelcome = {
                                                                revealingWelcome = false
                                                                showWelcome = true
                                                            }
                                                        )
                                                    }

                                                    entryKey == ROUTE_GLASS_STUDIO -> {
                                                        GlassMaterialStudioScreen(
                                                            headerPadding = currentHeaderPadding,
                                                            bottomPadding = 24.dp,
                                                            onBindCollapseState = { collapseStateMap[entryKey] = it }
                                                        )
                                                    }
                                                }
                                                GlasmioPageTitle(entryKey)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Inbox `•••` Cascading Menu (`4321.jpg`: Categories | List View + Show Contact Photos + About Categories + Filters + Settings!)
                    if (inboxMenuOpen) {
                        GlasmioCascadingMenu(
                            anchorBounds = inboxMenuAnchor.bounds,
                            menuAnchorState = inboxMenuAnchor,
                            expandFromAnchor = Alignment.End,
                            title = "Inbox Options",
                            expandedDescription = "Inbox view options",
                            collapsedDescription = "Close",
                            onDismiss = { inboxMenuOpen = false },
                            headerActions = listOf(
                                GlasmioCascadingMenuItem(
                                    title = "Categories",
                                    systemName = "tray.full",
                                    onClick = { inboxViewMode = InboxViewMode.CATEGORIES }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "List View",
                                    systemName = "list.bullet",
                                    onClick = { inboxViewMode = InboxViewMode.LIST }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Sync",
                                    systemName = "arrow.clockwise",
                                    onClick = triggerSync
                                )
                            ),
                            items = listOf(
                                GlasmioCascadingMenuItem(
                                    title = "About Categories",
                                    systemName = "info.circle",
                                    onClick = { showAboutCategories = true }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Show Contact Photos",
                                    systemName = "person.crop.circle",
                                    checked = showContactPhotos,
                                    onClick = { showContactPhotos = !showContactPhotos }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Filters…",
                                    systemName = "line.3.horizontal.decrease",
                                    separatorBefore = true,
                                    onClick = { showFiltersSheet = true }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Mark All as Read",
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
                                    title = "Pin OTP Live Update",
                                    systemName = "key.fill",
                                    separatorBefore = true,
                                    onClick = { startOtpLiveUpdate("Axis Bank Security", "849206") }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Add Account",
                                    systemName = "plus.circle.fill",
                                    onClick = { showAddAccount = true }
                                ),
                                GlasmioCascadingMenuItem(
                                    title = "Settings",
                                    systemName = "gearshape",
                                    onClick = { pushRoute(ROUTE_SETTINGS) }
                                )
                            )
                        )
                    }

                    // All Native 3D Glasmio Apple Mail Sheets!
                    // Compact Reply Quick Menu anchored directly to the Reader Reply icon (Flaw #7!)
                    val activeReaderMsg = messages.firstOrNull { it.id == activeReaderMessageId }
                    if (readerReplyMenuOpen && activeReaderMsg != null) {
                        GlasmioCascadingMenu(
                            anchorBounds = readerReplyMenuAnchor.bounds,
                            menuAnchorState = readerReplyMenuAnchor,
                            title = "Reply",
                            expandedDescription = "Reply options",
                            collapsedDescription = "Close",
                            onDismiss = { readerReplyMenuOpen = false },
                            items = listOf(
                                GlasmioCascadingMenuItem("Reply", systemName = "arrowshape.turn.up.left", onClick = { openReplyCompose(activeReaderMsg, "Re:") }),
                                GlasmioCascadingMenuItem("Reply All", systemName = "arrowshape.turn.up.left.2", onClick = { openReplyCompose(activeReaderMsg, "Re:") }),
                                GlasmioCascadingMenuItem("Forward", systemName = "arrowshape.turn.up.forward", onClick = { openReplyCompose(activeReaderMsg, "Fwd:") }),
                                GlasmioCascadingMenuItem(
                                    title = "More Actions…",
                                    systemName = "ellipsis",
                                    separatorBefore = true,
                                    onClick = { replyActionTarget = activeReaderMsg }
                                )
                            )
                        )
                    }

                    ComposeSheet(
                        visible = composeVisible,
                        accounts = accounts,
                        emailSuggestions = mergedEmailSuggestions,
                        initialDraft = composeInitialDraft,
                        externalAttachments = composeAttachments,
                        onRemoveAttachment = { id -> composeAttachments.removeAll { it.id == id } },
                        onRequestAttachmentAction = { action ->
                            when (action) {
                                ComposeAttachmentAction.PHOTOS -> showComposePhotoPicker = true
                                ComposeAttachmentAction.TAKE_PHOTO -> launchCameraCapture(isVideo = false)
                                ComposeAttachmentAction.VIDEO -> showComposeVideoPicker = true
                                ComposeAttachmentAction.RECORD_VIDEO -> launchCameraCapture(isVideo = true)
                                ComposeAttachmentAction.DOCUMENTS -> showComposeDocPicker = true
                            }
                        },
                        onPreviewAttachment = { req -> docPreviewRequest = req },
                        onRequestDiscard = { snap -> pendingDiscardSnapshot = snap },
                        onDismissEmpty = {
                            composeVisible = false
                            composeInitialDraft = null
                            composeAttachments.clear()
                        },
                        onMinimizeDraft = { snap ->
                            minimizedDraft = snap
                            composeVisible = false
                        },
                        onSend = { fromId, to, cc, bcc, subj, body, atts, scheduled ->
                            val id = "sent_${System.currentTimeMillis()}"
                            val allTo = listOf(to, cc, bcc).filter { it.isNotBlank() }.joinToString(", ")
                            val newItem = MailItem(
                                id = id,
                                accountId = fromId.ifBlank { accounts.first().id },
                                folderName = "Sent",
                                senderName = "Me",
                                senderEmail = accounts.firstOrNull { it.id == fromId }?.email ?: "me@mymail.app",
                                toEmails = allTo.ifBlank { "recipient@example.com" },
                                subject = subj,
                                snippet = body.ifBlank { "(No content)" },
                                body = body.ifBlank { "(No content)" },
                                timestampLabel = if (scheduled) "Scheduled" else "Just now",
                                isToday = true,
                                hasAttachments = atts.isNotEmpty(),
                                attachmentName = atts.firstOrNull()?.name,
                                attachmentSizeLabel = atts.firstOrNull()?.sizeLabel
                            )
                            val draftCopy = DraftSnapshot(id, fromId, to, cc, bcc, subj, body, atts)
                            messages = listOf(newItem) + messages
                            composeVisible = false
                            composeInitialDraft = null
                            composeAttachments.clear()
                            minimizedDraft = null

                            if (scheduled) {
                                toastHost.show(
                                    title = "Message Scheduled",
                                    body = subj,
                                    icon = { SfIcon("clock.fill", null, tint = colors.accent) }
                                )
                            } else {
                                pendingSendDraft = draftCopy
                                pendingSentMailId = id
                                undoSendJob?.cancel()
                                undoSendJob = scope.launch {
                                    val endTimeMs = System.currentTimeMillis() + 8_000L
                                    for (rem in 8 downTo 1) {
                                        if (!isActive) break
                                        undoSendSeconds = rem
                                        if (livePrefs.masterEnabled && MailLiveUpdateManager.hasNotificationPermission(context)) {
                                            MailLiveUpdateManager.showUndoSendLiveUpdate(context, subj, endTimeMs, rem, 8)
                                        }
                                        delay(1000L)
                                    }
                                    undoSendSeconds = 0
                                    pendingSendDraft = null
                                    pendingSentMailId = null
                                    MailLiveUpdateManager.cancel(context, MailLiveUpdateManager.NOTIF_ID_UNDO_SEND)

                                    // Real Phase 2 SMTP dispatch when sending from a live connected account!
                                    val liveAcc = accounts.firstOrNull { it.id == fromId && it.isLiveConnected }
                                    val pwd = liveAcc?.let { MailLocalStore.getAccountPassword(context, it.id) }
                                    if (liveAcc != null && !pwd.isNullOrBlank() && to.isNotBlank()) {
                                        val sendRes = ImapSmtpMailEngine.sendEmail(
                                            context = context,
                                            account = liveAcc,
                                            password = pwd,
                                            to = to,
                                            cc = cc,
                                            bcc = bcc,
                                            subject = subj,
                                            body = body,
                                            attachments = atts
                                        )
                                        if (sendRes.isSuccess) {
                                            toastHost.show(
                                                title = "Message Sent",
                                                body = "Delivered via ${liveAcc.smtpHost}",
                                                icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
                                            )
                                        } else {
                                            toastHost.show(
                                                title = "Send Failed",
                                                body = sendRes.exceptionOrNull()?.message ?: "SMTP error",
                                                icon = { SfIcon("nosign", null, tint = Color(0xFFFF3B30)) }
                                            )
                                        }
                                    }
                                }
                                toastHost.show(
                                    title = "Sending Message",
                                    body = subj,
                                    actionLabel = "Undo",
                                    onAction = performUndoSend,
                                    durationMillis = 4_500L,
                                    icon = { SfIcon("paperplane.fill", null, tint = colors.accent) }
                                )
                            }
                        }
                    )

                    // Hoisted Root-Level 3D Pickers & Discard Sheet over Compose:
                    // `emptyBackdrop()` prevents Inbox avatars from bleeding through sheets opened over Compose (`9392.jpg` fix!)
                    val neutralOverComposeBackdrop = remember { emptyBackdrop() }
                    Ios27PhotoPickerSheet(
                        visible = showComposePhotoPicker,
                        backdrop = neutralOverComposeBackdrop,
                        onDismiss = { showComposePhotoPicker = false },
                        onAttachPhotos = { picked -> composeAttachments.addAll(picked) }
                    )

                    Ios27VideoPickerSheet(
                        visible = showComposeVideoPicker,
                        backdrop = neutralOverComposeBackdrop,
                        onDismiss = { showComposeVideoPicker = false },
                        onAttachVideos = { picked -> composeAttachments.addAll(picked) }
                    )

                    Ios27DocumentPickerSheet(
                        visible = showComposeDocPicker,
                        backdrop = neutralOverComposeBackdrop,
                        onDismiss = { showComposeDocPicker = false },
                        onAttachDocument = { doc -> composeAttachments.add(doc) }
                    )

                    GlasmioBottomSheet(
                        visible = pendingDiscardSnapshot != null,
                        backdrop = neutralOverComposeBackdrop,
                        fitContent = true,
                        onDismissRequest = { pendingDiscardSnapshot = null },
                        title = "Draft"
                    ) {
                        val snap = pendingDiscardSnapshot
                        GlasmioActionSheetContent(
                            title = snap?.subject?.ifBlank { "New Message" } ?: "New Message",
                            message = "Save this draft to continue later or delete it."
                        ) {
                            GlasmioGroupedList {
                                GlasmioListRow(
                                    title = "Delete Draft",
                                    systemName = "trash",
                                    titleColor = colors.destructive,
                                    showTopSeparator = false,
                                    showDisclosure = false,
                                    onClick = {
                                        pendingDiscardSnapshot = null
                                        composeVisible = false
                                        composeInitialDraft = null
                                        composeAttachments.clear()
                                    }
                                )
                                GlasmioListRow(
                                    title = "Save Draft",
                                    systemName = "doc.text",
                                    showDisclosure = false,
                                    onClick = {
                                        if (snap != null) {
                                            val draftItem = MailItem(
                                                id = snap.id,
                                                accountId = snap.fromAccountId.ifBlank { accounts.first().id },
                                                folderName = "Drafts",
                                                senderName = snap.to.ifBlank { "No Recipient" },
                                                senderEmail = snap.to,
                                                subject = snap.subject.ifBlank { "(No Subject)" },
                                                snippet = snap.body.ifBlank { "(Draft)" },
                                                body = snap.body,
                                                timestampLabel = "Draft",
                                                isToday = true,
                                                hasAttachments = snap.attachments.isNotEmpty(),
                                                attachmentName = snap.attachments.firstOrNull()?.name
                                            )
                                            messages = listOf(draftItem) + messages.filterNot { it.id == snap.id }
                                            toastHost.show(
                                                title = "Saved to Drafts",
                                                body = draftItem.subject,
                                                icon = { SfIcon("doc.text", null, tint = colors.accent) }
                                            )
                                        }
                                        pendingDiscardSnapshot = null
                                        composeVisible = false
                                        composeInitialDraft = null
                                        composeAttachments.clear()
                                    }
                                )
                                GlasmioListRow(
                                    title = "Cancel",
                                    showDisclosure = false,
                                    onClick = { pendingDiscardSnapshot = null }
                                )
                            }
                        }
                    }

                    FiltersSheet(
                        visible = showFiltersSheet,
                        config = filterConfig,
                        onApply = { filterConfig = it },
                        onDismiss = { showFiltersSheet = false }
                    )

                    RemindMeSheet(
                        visible = remindTarget != null,
                        hasExistingReminder = !remindTarget?.reminderLabel.isNullOrBlank(),
                        onSaveReminder = { label ->
                            val target = remindTarget
                            if (target != null) {
                                messages = messages.map { if (it.id == target.id) it.copy(reminderLabel = label) else it }
                                toastHost.show(
                                    title = "Reminder Set",
                                    body = label,
                                    icon = { SfIcon("clock.fill", null, tint = Color(0xFF5856D6)) }
                                )
                            }
                        },
                        onRemoveReminder = {
                            val target = remindTarget
                            if (target != null) {
                                messages = messages.map { if (it.id == target.id) it.copy(reminderLabel = null) else it }
                            }
                        },
                        onDismiss = { remindTarget = null }
                    )

                    CategorizeSenderSheet(
                        visible = categorizeTarget != null,
                        senderName = categorizeTarget?.senderName.orEmpty(),
                        currentCategory = categorizeTarget?.category ?: MailCategory.PRIMARY,
                        onSelectCategory = { newCat ->
                            val target = categorizeTarget
                            if (target != null) {
                                messages = messages.map {
                                    if (it.senderEmail == target.senderEmail) it.copy(category = newCat) else it
                                }
                                toastHost.show(
                                    title = "Sender Recategorized",
                                    body = "${target.senderName} → ${newCat.label}",
                                    icon = { SfIcon(newCat.sfSymbol, null, tint = newCat.accentColor) }
                                )
                            }
                        },
                        onDismiss = { categorizeTarget = null }
                    )

                    AboutCategoriesSheet(
                        visible = showAboutCategories,
                        messages = messages,
                        onResetCategorization = {
                            messages = SampleMailData.createInitialMessages()
                            toastHost.show(
                                title = "Categorization Reset",
                                icon = { SfIcon("arrow.clockwise", null, tint = colors.accent) }
                            )
                        },
                        onDismiss = { showAboutCategories = false }
                    )

                    VipListSheet(
                        visible = showVipList,
                        vips = vips,
                        onAddVip = { name, email ->
                            vips = vips + (name to email)
                            messages = messages.map { if (it.senderEmail.equals(email, true)) it.copy(isVip = true) else it }
                        },
                        onRemoveVip = { email ->
                            vips = vips.filterNot { it.second.equals(email, true) }
                            messages = messages.map { if (it.senderEmail.equals(email, true)) it.copy(isVip = false) else it }
                        },
                        onDismiss = { showVipList = false }
                    )

                    NewMailboxSheet(
                        visible = showNewMailbox,
                        accounts = accounts,
                        onCreateMailbox = { accId, folderName ->
                            accounts = accounts.map { acc ->
                                if (acc.id == accId && folderName !in acc.folders) {
                                    acc.copy(folders = acc.folders + folderName)
                                } else acc
                            }
                            toastHost.show(
                                title = "Mailbox Created",
                                body = folderName,
                                icon = { SfIcon("folder.fill", null, tint = colors.accent) }
                            )
                        },
                        onDismiss = { showNewMailbox = false }
                    )

                    ReaderReplyActionSheet(
                        visible = replyActionTarget != null,
                        message = replyActionTarget,
                        onReply = { replyActionTarget?.let { openReplyCompose(it, "Re:") } },
                        onReplyAll = { replyActionTarget?.let { openReplyCompose(it, "Re:") } },
                        onForward = { replyActionTarget?.let { openReplyCompose(it, "Fwd:") } },
                        onArchive = { replyActionTarget?.let { archiveMessage(it.id) } },
                        onRemindMe = { remindTarget = replyActionTarget },
                        onToggleFlag = { replyActionTarget?.let { toggleFlag(it.id) } },
                        onToggleUnread = { replyActionTarget?.let { toggleRead(it.id) } },
                        onCategorizeSender = { categorizeTarget = replyActionTarget },
                        onTrash = { replyActionTarget?.let { trashMessage(it.id) } },
                        onBlockSender = {
                            replyActionTarget?.let { msg ->
                                messages = messages.map { if (it.senderEmail == msg.senderEmail) it.copy(isBlocked = !it.isBlocked) else it }
                            }
                        },
                        onPinOtpLiveUpdate = { code ->
                            replyActionTarget?.let { startOtpLiveUpdate(it.senderName, code) }
                        },
                        onDismiss = { replyActionTarget = null }
                    )

                    AddAccountFlowSheet(
                        visible = showAddAccount,
                        onAccountAdded = { newAcc, password, protectPrivacy ->
                            MailLocalStore.saveAccountPassword(context, newAcc.id, password)
                            val existingLive = accounts.filter { it.isLiveConnected && !it.email.equals(newAcc.email, ignoreCase = true) }
                            val updatedAccounts = existingLive + newAcc
                            // Persist SYNCHRONOUSLY before syncing so the connected account is NEVER lost!
                            MailLocalStore.saveAccounts(context, updatedAccounts)
                            accounts = updatedAccounts
                            showSampleMails = false
                            MailLocalStore.setShowSampleMails(context, false)
                            messages = messages.filterNot { it.isSample }
                            toastHost.show(
                                title = "Connected ${newAcc.email}",
                                body = "Syncing Inbox · Privacy ${if (protectPrivacy) "On" else "Standard"}",
                                icon = { SfIcon("checkmark.circle.fill", null, tint = Color(0xFF34C759)) }
                            )
                            MailSyncJobService.schedulePeriodicSync(context)
                            syncLiveAccounts(true, null)
                        },
                        onDismiss = { showAddAccount = false }
                    )

                    GlasmioAlertDialog(
                        visible = recordedCrashReport != null,
                        onDismissRequest = {
                            MailLocalStore.clearLastCrash(context)
                            recordedCrashReport = null
                        },
                        title = "Previous Crash Log",
                        message = recordedCrashReport?.take(600).orEmpty(),
                        buttons = listOf(
                            GlasmioAlertButtonSpec(
                                label = "Copy Log",
                                onClick = {
                                    recordedCrashReport?.let { copyTextToClipboard("CrashLog", it) }
                                    MailLocalStore.clearLastCrash(context)
                                    recordedCrashReport = null
                                    toastHost.show("Crash Log Copied", icon = { SfIcon("doc.on.doc", null, tint = colors.accent) })
                                }
                            ),
                            GlasmioAlertButtonSpec(
                                label = "Dismiss",
                                onClick = {
                                    MailLocalStore.clearLastCrash(context)
                                    recordedCrashReport = null
                                },
                                role = GlasmioAlertButtonRole.Cancel
                            )
                        )
                    )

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

                    // Native iOS Contact Poster Sheet (`4237.webp` — opens on ANY avatar click!)
                    ContactPosterSheet(
                        sender = contactPosterSender,
                        resolvedAvatar = contactPosterSender?.let { s -> contactPhotoMap[s.senderEmail.lowercase()] },
                        totalFromSender = contactPosterSender?.let { s -> messages.count { it.senderEmail == s.senderEmail } } ?: 0,
                        onContactsPermissionGranted = { contactsReloadTick += 1 },
                        onComposeTo = { email ->
                            composeInitialDraft = DraftSnapshot(
                                id = "to_${System.currentTimeMillis()}",
                                fromAccountId = accounts.first().id,
                                to = email,
                                subject = "",
                                body = ""
                            )
                            composeVisible = true
                        },
                        onToggleVip = { s ->
                            val nextVip = !s.isVip
                            messages = messages.map { if (it.senderEmail == s.senderEmail) it.copy(isVip = nextVip) else it }
                            if (nextVip && vips.none { it.second == s.senderEmail }) {
                                vips = vips + (s.senderName to s.senderEmail)
                            }
                            contactPosterSender = s.copy(isVip = nextVip)
                            toastHost.show(
                                title = if (nextVip) "Added to VIP" else "Removed from VIP",
                                body = s.senderName,
                                icon = { SfIcon("star.fill", null, tint = Color(0xFFFF9500)) }
                            )
                        },
                        onFilterBySender = { senderName ->
                            searchQuery = TextFieldValue(senderName)
                            searchOpen = true
                        },
                        onCategorizeSender = { s -> categorizeTarget = s },
                        onBlockSender = { s ->
                            val nextBlock = !s.isBlocked
                            messages = messages.map { if (it.senderEmail == s.senderEmail) it.copy(isBlocked = nextBlock) else it }
                            toastHost.show(
                                title = if (nextBlock) "Sender Blocked" else "Sender Unblocked",
                                body = s.senderName,
                                icon = { SfIcon("nosign", null, tint = colors.destructive) }
                            )
                        },
                        onCopyText = { lbl, value ->
                            copyTextToClipboard(lbl, value)
                            toastHost.show(
                                title = "$lbl Copied",
                                body = value,
                                icon = { SfIcon("doc.on.doc", null, tint = colors.accent) }
                            )
                        },
                        onDismiss = { contactPosterSender = null }
                    )

                    // Built-in 3D Native iOS 27 Quick Look Document Viewer (Own attachment -> Tick; Received -> Save Ring!)
                    DocumentViewerSheet(
                        request = docPreviewRequest,
                        onSaveToDevice = { fileName -> startDownloadLiveUpdate(fileName) },
                        onDismiss = { docPreviewRequest = null }
                    )

                    // True Optical Refractive Liquid Glass Toast Host (lens + vibrancy + specular rim!)
                    LiquidGlassToastHost(
                        state = toastHost,
                        backdrop = navigationBackdrop
                    )
                }
            }
        }
    }
}
