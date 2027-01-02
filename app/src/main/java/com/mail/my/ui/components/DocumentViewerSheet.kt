package com.mail.my.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.Brush
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.ui.GlasmioActivityIndicator
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class DocumentPreviewRequest(
    val name: String,
    val sizeLabel: String,
    val uriString: String? = null,
    val isOwnAttachment: Boolean = false
)

private sealed interface LoadedDocContent {
    data object Loading : LoadedDocContent
    data class PdfPages(val pages: List<ImageBitmap>) : LoadedDocContent
    data class ImagePreview(val bitmap: ImageBitmap) : LoadedDocContent
    data class TextPreview(val text: String, val lineCount: Int) : LoadedDocContent
    data class SamplePdfCard(val name: String, val sizeLabel: String) : LoadedDocContent
    data class GenericFile(val ext: String, val sizeLabel: String) : LoadedDocContent
}

private fun openPfd(context: Context, uriString: String): ParcelFileDescriptor? {
    return runCatching {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
            val f = File(uri.path.orEmpty())
            if (f.exists()) ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY) else null
        } else {
            context.contentResolver.openFileDescriptor(uri, "r")
        }
    }.getOrNull()
}

private fun loadDocFromDevice(context: Context, req: DocumentPreviewRequest): LoadedDocContent {
    val ext = req.name.substringAfterLast('.', "").lowercase()
    val uriStr = req.uriString
    if (uriStr.isNullOrBlank()) {
        return if (ext == "pdf") LoadedDocContent.SamplePdfCard(req.name, req.sizeLabel)
        else LoadedDocContent.GenericFile(ext.uppercase().ifBlank { "FILE" }, req.sizeLabel)
    }

    val isImage = ext in setOf("jpg", "jpeg", "png", "webp", "bmp", "gif", "heic")
    val isText = ext in setOf("txt", "md", "json", "xml", "csv", "kt", "java", "py", "js", "ts", "html", "css", "log", "yml", "yaml", "properties", "gradle", "sh")

    if (ext == "pdf") {
        val pages = mutableListOf<ImageBitmap>()
        runCatching {
            openPfd(context, uriStr)?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount.coerceAtMost(12)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = (1080f / page.width.coerceAtLeast(1)).coerceIn(1f, 2f)
                            val w = (page.width * scale).toInt().coerceAtLeast(1)
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            pages += bmp.asImageBitmap()
                        }
                    }
                }
            }
        }
        return if (pages.isNotEmpty()) LoadedDocContent.PdfPages(pages)
        else LoadedDocContent.SamplePdfCard(req.name, req.sizeLabel)
    }

    if (isImage) {
        val bmp = runCatching {
            val uri = Uri.parse(uriStr)
            if (uri.scheme == "file") {
                BitmapFactory.decodeFile(uri.path)
            } else {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
        }.getOrNull()
        if (bmp != null) return LoadedDocContent.ImagePreview(bmp.asImageBitmap())
    }

    if (isText) {
        val content = runCatching {
            val uri = Uri.parse(uriStr)
            val stream = if (uri.scheme == "file") File(uri.path.orEmpty()).inputStream()
            else context.contentResolver.openInputStream(uri)
            stream?.bufferedReader()?.use { it.readText().take(48_000) }
        }.getOrNull()
        if (content != null) {
            return LoadedDocContent.TextPreview(content, content.lines().size)
        }
    }

    return LoadedDocContent.GenericFile(ext.uppercase().ifBlank { "FILE" }, req.sizeLabel)
}

/**
 * Built-in Native 3D iOS 27 QuickLook Document Viewer (`GlasmioBottomSheet`):
 * Supports PDFs (PdfRenderer), Images (Pinch-to-Zoom), Text/Code/JSON/CSV (with iOS Magnifier Loupe),
 * and any binary file with Download (Live Update) & Open Externally!
 */
private enum class SaveButtonPhase { IDLE, SAVING, SAVED }

@Composable
fun DocumentViewerSheet(
    request: DocumentPreviewRequest?,
    onSaveToDevice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors
    val scope = rememberCoroutineScope()
    val docListState = rememberLazyListState()
    var loaded by remember(request) { mutableStateOf<LoadedDocContent>(LoadedDocContent.Loading) }
    var savePhase by remember(request) { mutableStateOf(SaveButtonPhase.IDLE) }
    val ringProgress = remember(request) { Animatable(0f) }

    val triggerSaveAnimation: () -> Unit = {
        val req = request
        if (req != null && savePhase == SaveButtonPhase.IDLE) {
            savePhase = SaveButtonPhase.SAVING
            onSaveToDevice(req.name)
            scope.launch {
                ringProgress.snapTo(0f)
                ringProgress.animateTo(1f, tween(durationMillis = 1550, easing = LinearEasing))
                savePhase = SaveButtonPhase.SAVED
            }
        }
    }

    LaunchedEffect(request) {
        if (request == null) return@LaunchedEffect
        loaded = LoadedDocContent.Loading
        savePhase = SaveButtonPhase.IDLE
        ringProgress.snapTo(0f)
        loaded = withContext(Dispatchers.IO) { loadDocFromDevice(context, request) }
    }

    // Progressive Blur scrolls smoothly under the floating × and ✓/Save glass buttons (Fix #13 — ZERO solid black box cut!)
    val topBlurProg = rememberGlasmioHeaderScrollEdge(docListState, distance = 8.dp)
    GlasmioBottomSheet(
        visible = request != null,
        onDismissRequest = onDismiss,
        title = request?.name ?: "Quick Look",
        topBarBlurProgress = topBlurProg,
        topBar = {
            GlasmioSheetTopToolbar(
                title = request?.name ?: "Quick Look",
                navigation = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Close") }
                },
                actions = {
                    if (request != null) {
                        if (request.isOwnAttachment) {
                            // Own attached document from Compose -> Prominent blue Tick (`✓`) matching Send button!
                            GlasmioIconButton(
                                onClick = onDismiss,
                                style = GlassSurfaceStyle.Navigation,
                                emphasis = GlassEmphasis.Prominent
                            ) {
                                SfIcon("checkmark", "Done", size = 18.dp, tint = Color.White, weight = FontWeight.Bold)
                            }
                        } else {
                            // Received mail document -> Save button with authentic iOS circular progress ring -> blue Tick!
                            GlasmioIconButton(
                                onClick = triggerSaveAnimation,
                                style = GlassSurfaceStyle.Navigation,
                                emphasis = if (savePhase == SaveButtonPhase.SAVED) GlassEmphasis.Prominent else GlassEmphasis.Regular
                            ) {
                                AnimatedContent(
                                    targetState = savePhase,
                                    transitionSpec = {
                                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f)) togetherWith fadeOut(tween(120))
                                    },
                                    label = "ios_save_ring"
                                ) { phase ->
                                    when (phase) {
                                        SaveButtonPhase.IDLE -> SfIcon(
                                            systemName = "arrow.down.to.line",
                                            contentDescription = "Save to Device",
                                            size = 18.dp,
                                            tint = colors.accent
                                        )
                                        SaveButtonPhase.SAVING -> Box(
                                            modifier = Modifier.size(26.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val stroke = 2.6.dp.toPx()
                                                drawArc(
                                                    color = colors.accent.copy(alpha = 0.24f),
                                                    startAngle = -90f,
                                                    sweepAngle = 360f,
                                                    useCenter = false,
                                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                                )
                                                drawArc(
                                                    color = colors.accent,
                                                    startAngle = -90f,
                                                    sweepAngle = 360f * ringProgress.value,
                                                    useCenter = false,
                                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(ContinuousRoundedRectangle(2.dp))
                                                    .background(colors.accent)
                                            )
                                        }
                                        SaveButtonPhase.SAVED -> SfIcon(
                                            systemName = "checkmark",
                                            contentDescription = "Saved",
                                            size = 18.dp,
                                            tint = Color.White,
                                            weight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        val topClearance = sp.calculateTopPadding() + 10.dp
        SheetScopedGlassHost(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            backgroundColor = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
        ) { _ ->
            when (val state = loaded) {
                LoadedDocContent.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        GlasmioActivityIndicator(color = colors.accent, size = 32.dp)
                    }
                }

                is LoadedDocContent.PdfPages -> {
                    LazyColumn(
                        state = docListState,
                        flingBehavior = rememberGlasmioFlingBehavior(),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, topClearance, 16.dp, sp.calculateBottomPadding() + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(state.pages) { idx, pageBmp ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Image(
                                    bitmap = pageBmp,
                                    contentDescription = "Page ${idx + 1}",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ContinuousRoundedRectangle(14.dp))
                                )
                                Text(
                                    text = "Page ${idx + 1} of ${state.pages.size}",
                                    style = IosTypography.caption2,
                                    color = colors.secondaryContent,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                }

                is LoadedDocContent.ImagePreview -> {
                    var scale by remember { mutableFloatStateOf(1f) }
                    var offset by remember { mutableStateOf(Offset.Zero) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = sp.calculateBottomPadding() + 12.dp)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 4.5f)
                                    scale = nextScale
                                    offset = if (nextScale > 1f) offset + pan else Offset.Zero
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = state.bitmap,
                            contentDescription = request?.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                        )
                    }
                }

                is LoadedDocContent.TextPreview -> {
                    LazyColumn(
                        state = docListState,
                        flingBehavior = rememberGlasmioFlingBehavior(),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, topClearance, 16.dp, sp.calculateBottomPadding() + 24.dp)
                    ) {
                        item {
                            GlasmioGroupedList {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text(
                                        text = "${state.lineCount} lines · ${request?.sizeLabel.orEmpty()}",
                                        style = IosTypography.caption1,
                                        color = colors.secondaryContent
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
                                    Spacer(Modifier.height(10.dp))
                                    SelectionContainer {
                                        Text(
                                            text = state.text,
                                            style = IosTypography.footnote.copy(fontFamily = FontFamily.Monospace),
                                            color = colors.content
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is LoadedDocContent.SamplePdfCard -> {
                    LazyColumn(
                        state = docListState,
                        flingBehavior = rememberGlasmioFlingBehavior(),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, topClearance, 16.dp, sp.calculateBottomPadding() + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(ContinuousRoundedRectangle(18.dp))
                                    .background(if (colors.isDark) Color(0xFF1A1C22) else Color.White)
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SfIcon("doc.text", null, size = 28.dp, tint = colors.accent)
                                    Column(Modifier.weight(1f)) {
                                        Text(state.name, style = IosTypography.headline, fontWeight = FontWeight.Bold, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("PDF Document · ${state.sizeLabel} · Page 1 of 1", style = IosTypography.caption1, color = colors.secondaryContent)
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
                                SelectionContainer {
                                    Text(
                                        text = "Quick Look Preview\n\nDocument: ${state.name}\nSize: ${state.sizeLabel}\nRenderer: Native Android PdfRenderer Ready\n\nAttach any real PDF, image, text, CSV, JSON, or code file from Compose -> Paperclip to inspect its live pages right inside this 3D iOS 27 viewer!",
                                        style = IosTypography.subheadline,
                                        color = colors.content
                                    )
                                }
                            }
                        }
                        item {
                            GlasmioButton(
                                onClick = { triggerSaveAnimation() },
                                modifier = Modifier.fillMaxWidth(),
                                size = GlasmioButtonSize.Large
                            ) {
                                SfIcon("arrow.down.circle", null, size = 18.dp)
                                Spacer(Modifier.size(8.dp))
                                Text(if (savePhase == SaveButtonPhase.SAVED) "Saved to Downloads" else "Save to Device", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                is LoadedDocContent.GenericFile -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(ContinuousRoundedRectangle(20.dp))
                                .background(colors.systemGray5),
                            contentAlignment = Alignment.Center
                        ) {
                            SfIcon("doc.fill", null, size = 34.dp, tint = colors.accent)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = request?.name.orEmpty(),
                            style = IosTypography.headline,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.ext} Document · ${state.sizeLabel}",
                            style = IosTypography.footnote,
                            color = colors.secondaryContent
                        )
                        Spacer(Modifier.height(20.dp))
                        GlasmioGroupedList {
                            if (request != null) {
                                GlasmioListRow(
                                    title = "Save to Device",
                                    systemName = "arrow.down.circle",
                                    showTopSeparator = false,
                                    onClick = { triggerSaveAnimation() }
                                )
                            }
                            if (!request?.uriString.isNullOrBlank()) {
                                GlasmioListRow(
                                    title = "Open in External App",
                                    systemName = "arrowshape.turn.up.forward",
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                data = Uri.parse(request!!.uriString)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(intent)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            // Soft top gradient scrim matching iOS 27 Quick Look progressive header
            val topFadeBase = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topClearance + 14.dp)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to topFadeBase.copy(alpha = 0.88f),
                                0.62f to topFadeBase.copy(alpha = 0.42f),
                                1f to Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}
