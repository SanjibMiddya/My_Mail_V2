package com.mail.my.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kyant.capsule.ContinuousRoundedRectangle
import com.mail.my.data.model.AttachmentDraft
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.systemGray5
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableConfiguration
import io.github.neoruaa.glasmio.scaffold.GlasmioContentUnavailableView
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioFlingBehavior
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetButton
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import io.github.neoruaa.glasmio.ui.rememberGlasmioSheetState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

private data class LocalPhotoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val album: String,
    val sizeBytes: Long
)

private data class LocalDocEntry(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val sizeLabel: String,
    val subtitle: String
)

private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}

private fun hasPhotoReadPermission(context: Context): Boolean {
    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
}

private suspend fun queryDevicePhotos(context: Context): List<LocalPhotoItem> = withContext(Dispatchers.IO) {
    val out = mutableListOf<LocalPhotoItem>()
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        MediaStore.Images.Media.SIZE
    )
    runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            while (c.moveToNext() && out.size < 90) {
                val id = c.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                out += LocalPhotoItem(
                    id = id,
                    uri = uri,
                    name = c.getString(nameCol) ?: "IMG_$id.jpg",
                    album = c.getString(bucketCol) ?: "Recents",
                    sizeBytes = max(c.getLong(sizeCol), 1024L)
                )
            }
        }
    }
    out
}

/**
 * 100% Native 3D iOS 27 Photo Picker Sheet inside `GlasmioBottomSheet` (ZERO Android System Picker!).
 */
@Composable
fun Ios27PhotoPickerSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onAttachPhotos: (List<AttachmentDraft>) -> Unit,
    backdrop: Backdrop = LocalBlurBackdrop.current
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors
    var hasPerm by remember { mutableStateOf(hasPhotoReadPermission(context)) }
    var tab by remember { mutableIntStateOf(0) } // 0 = Photos, 1 = Albums
    var activeAlbum by remember { mutableStateOf<String?>(null) }
    var photos by remember { mutableStateOf<List<LocalPhotoItem>>(emptyList()) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted || hasPhotoReadPermission(context)
    }

    LaunchedEffect(visible, hasPerm) {
        if (visible) {
            selectedIds = emptySet()
            activeAlbum = null
            hasPerm = hasPhotoReadPermission(context)
            if (hasPerm) {
                photos = queryDevicePhotos(context)
            }
        }
    }

    val albums = remember(photos) {
        photos.groupBy { it.album }.entries.sortedByDescending { it.value.size }
    }
    val visiblePhotos = remember(photos, activeAlbum) {
        if (activeAlbum == null) photos else photos.filter { it.album == activeAlbum }
    }

    val photoSheetState = rememberGlasmioSheetState(skipPartiallyExpanded = false, mediumHeight = 470.dp)
    GlasmioBottomSheet(
        visible = visible,
        skipPartiallyExpanded = false,
        backdrop = backdrop,
        sheetState = photoSheetState,
        onDismissRequest = onDismiss,
        title = activeAlbum ?: "Photos",
        topBar = {
            GlasmioSheetTopToolbar(
                title = activeAlbum ?: "Photos",
                navigation = {
                    if (activeAlbum != null) {
                        GlasmioSheetToolbarButton(onClick = { activeAlbum = null }) {
                            SfIcon("chevron.left", "Albums")
                        }
                    } else {
                        GlasmioSheetToolbarButton(onClick = onDismiss) {
                            SfIcon("xmark", "Cancel")
                        }
                    }
                },
                actions = {
                    if (selectedIds.isNotEmpty()) {
                        GlasmioSheetButton(
                            onClick = {
                                val picked = photos.filter { it.id in selectedIds }.map {
                                    AttachmentDraft(
                                        id = "photo_${it.id}",
                                        name = it.name,
                                        sizeLabel = formatFileSize(it.sizeBytes),
                                        isImage = true,
                                        uriString = it.uri.toString()
                                    )
                                }
                                onAttachPhotos(picked)
                                onDismiss()
                            }
                        ) {
                            Text("Add (${selectedIds.size})", color = colors.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = sheetPadding.calculateTopPadding() + 6.dp)
        ) {
            if (activeAlbum == null) {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    GlasmioSegmentedControl(
                        items = listOf(0 to "Photos", 1 to "Albums"),
                        selected = tab,
                        onSelected = { tab = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!hasPerm) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SfIcon("photo.on.rectangle", null, size = 44.dp, tint = colors.accent)
                        Text(
                            text = "Allow Photo Library Access",
                            style = IosTypography.headline,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.content
                        )
                        Text(
                            text = "Browse your photos natively inside the 3D iOS 27 Liquid Glass sheet.",
                            style = IosTypography.footnote,
                            color = colors.secondaryContent
                        )
                        GlasmioButton(
                            onClick = {
                                val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Manifest.permission.READ_MEDIA_IMAGES
                                } else {
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                }
                                permLauncher.launch(perm)
                            },
                            size = GlasmioButtonSize.Medium
                        ) {
                            Text("Grant Photos Access", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else if (tab == 1 && activeAlbum == null) {
                LazyColumn(
                    flingBehavior = rememberGlasmioFlingBehavior(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = sheetPadding.calculateBottomPadding() + 24.dp
                    )
                ) {
                    item {
                        GlasmioGroupedList {
                            albums.forEachIndexed { idx, (albumName, itemsInAlbum) ->
                                GlasmioListRow(
                                    title = albumName,
                                    detail = itemsInAlbum.size.toString(),
                                    systemName = "photo.on.rectangle",
                                    showTopSeparator = idx > 0,
                                    onClick = { activeAlbum = albumName }
                                )
                            }
                        }
                    }
                }
            } else if (visiblePhotos.isEmpty()) {
                GlasmioContentUnavailableView(
                    GlasmioContentUnavailableConfiguration.empty(
                        text = "No Photos Found",
                        secondaryText = "Photos stored on your device will appear here.",
                        systemName = "photo"
                    )
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 4.dp,
                        end = 4.dp,
                        top = 6.dp,
                        bottom = sheetPadding.calculateBottomPadding() + 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(visiblePhotos, key = { it.id }) { photo ->
                        val selected = photo.id in selectedIds
                        PhotoThumbnailTile(
                            uri = photo.uri,
                            selected = selected,
                            onClick = {
                                selectedIds = if (selected) selectedIds - photo.id else selectedIds + photo.id
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoThumbnailTile(
    uri: Uri,
    selected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors
    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bmp: Bitmap = context.contentResolver.loadThumbnail(uri, Size(280, 280), null)
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(ContinuousRoundedRectangle(6.dp))
            .background(colors.systemGray5)
            .clickable(onClick = onClick)
    ) {
        val img = thumb
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SfIcon("photo", null, size = 20.dp, tint = colors.tertiaryContent)
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.accent.copy(alpha = 0.22f))
                    .border(2.dp, colors.accent, ContinuousRoundedRectangle(6.dp))
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) Color.White else Color.Black.copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            SfIcon(
                systemName = if (selected) "checkmark.circle.fill" else "circle",
                contentDescription = null,
                size = 22.dp,
                tint = if (selected) colors.accent else Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * 100% Native 3D iOS 27 Documents / Files Picker Sheet inside `GlasmioBottomSheet`
 * (matches `4332.jpg` iCloud Drive sheet — Recents & Browse folders directly with ZERO Android picker!).
 */
@Composable
fun Ios27DocumentPickerSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onAttachDocument: (AttachmentDraft) -> Unit,
    backdrop: Backdrop = LocalBlurBackdrop.current
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors
    val rootDir = remember { Environment.getExternalStorageDirectory() }
    val defaultDownloads = remember {
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    }

    var hasAllFiles by remember { mutableStateOf(Environment.isExternalStorageManager()) }
    var tab by remember { mutableIntStateOf(0) } // 0 = Recents, 1 = Browse
    var query by remember { mutableStateOf("") }
    val folderStack = remember { mutableStateListOf<File>() }
    var entries by remember { mutableStateOf<List<LocalDocEntry>>(emptyList()) }

    LaunchedEffect(visible) {
        if (visible) {
            hasAllFiles = Environment.isExternalStorageManager()
            query = ""
            folderStack.clear()
            folderStack.add(if (defaultDownloads.exists()) defaultDownloads else rootDir)
        }
    }

    val currentDir = folderStack.lastOrNull() ?: rootDir

    LaunchedEffect(visible, hasAllFiles, tab, currentDir) {
        if (!visible) return@LaunchedEffect
        hasAllFiles = Environment.isExternalStorageManager()
        entries = withContext(Dispatchers.IO) {
            if (!hasAllFiles) {
                emptyList()
            } else if (tab == 0) {
                // Recents across Downloads & Documents
                val dirs = listOfNotNull(
                    defaultDownloads.takeIf { it.exists() },
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).takeIf { it.exists() }
                )
                dirs.flatMap { d ->
                    d.listFiles().orEmpty().filter { it.isFile && !it.name.startsWith(".") }
                }.sortedByDescending { it.lastModified() }.take(50).map { f ->
                    LocalDocEntry(
                        file = f,
                        name = f.name,
                        isDirectory = false,
                        sizeLabel = formatFileSize(f.length()),
                        subtitle = "${f.parentFile?.name ?: "Files"} · ${formatFileSize(f.length())}"
                    )
                }
            } else {
                currentDir.listFiles().orEmpty()
                    .filter { !it.name.startsWith(".") }
                    .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                    .take(120)
                    .map { f ->
                        val count = if (f.isDirectory) f.listFiles()?.size ?: 0 else 0
                        LocalDocEntry(
                            file = f,
                            name = f.name,
                            isDirectory = f.isDirectory,
                            sizeLabel = if (f.isDirectory) "$count items" else formatFileSize(f.length()),
                            subtitle = if (f.isDirectory) "$count items" else formatFileSize(f.length())
                        )
                    }
            }
        }
    }

    val filtered = remember(entries, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) entries else entries.filter { it.name.lowercase().contains(q) }
    }

    val sheetTitle = if (tab == 0) "Documents" else currentDir.name.ifBlank { "Device Storage" }

    val docSheetState = rememberGlasmioSheetState(skipPartiallyExpanded = false, mediumHeight = 480.dp)
    GlasmioBottomSheet(
        visible = visible,
        skipPartiallyExpanded = false,
        backdrop = backdrop,
        sheetState = docSheetState,
        onDismissRequest = onDismiss,
        title = sheetTitle,
        topBar = {
            GlasmioSheetTopToolbar(
                title = sheetTitle,
                navigation = {
                    if (tab == 1 && folderStack.size > 1) {
                        GlasmioSheetToolbarButton(onClick = { folderStack.removeLastOrNull() }) {
                            SfIcon("chevron.left", "Back")
                        }
                    } else {
                        GlasmioSheetToolbarButton(onClick = onDismiss) {
                            SfIcon("xmark", "Close")
                        }
                    }
                },
                actions = {
                    if (tab == 1 && currentDir != rootDir) {
                        GlasmioSheetToolbarButton(
                            onClick = {
                                folderStack.clear()
                                folderStack.add(rootDir)
                            }
                        ) {
                            SfIcon("externaldrive", "Storage Root")
                        }
                    }
                }
            )
        }
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        SheetScopedGlassHost(modifier = Modifier.fillMaxWidth().weight(1f)) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = sheetPadding.calculateTopPadding() + 6.dp)
        ) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                GlasmioSegmentedControl(
                    items = listOf(0 to "Recents", 1 to "Browse"),
                    selected = tab,
                    onSelected = { tab = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                GlasmioGroupedList {
                    GlasmioTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "Search Documents",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }

            if (!hasAllFiles) {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = sheetPadding.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        GlasmioGroupedList {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SfIcon("folder.fill", null, size = 36.dp, tint = colors.accent)
                                Text(
                                    text = "Enable Native Files Browser",
                                    style = IosTypography.headline,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.content
                                )
                                Text(
                                    text = "Grant All Files Access once to browse PDFs, Downloads, and Documents directly inside this 3D iOS 27 sheet.",
                                    style = IosTypography.footnote,
                                    color = colors.secondaryContent
                                )
                                GlasmioButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(
                                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                            context.startActivity(intent)
                                        }.onFailure {
                                            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                        }
                                    },
                                    size = GlasmioButtonSize.Medium
                                ) {
                                    Text("Grant All Files Access", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Sample quick attachments so you can test immediately even before granting permission
                    item {
                        GlasmioGroupedList {
                            listOf(
                                Triple("EV_Sanction_DO_2027.pdf", "2.4 MB", "doc.text"),
                                Triple("Kashmir_Itinerary_May2027.pdf", "840 KB", "doc.text"),
                                Triple("NACH_Mandate_Signed.pdf", "1.1 MB", "doc.text")
                            ).forEachIndexed { idx, (name, sz, sym) ->
                                GlasmioListRow(
                                    title = name,
                                    subtitle = "Quick Preview · $sz",
                                    systemName = sym,
                                    showTopSeparator = idx > 0,
                                    onClick = {
                                        onAttachDocument(
                                            AttachmentDraft(
                                                id = "sample_doc_$idx",
                                                name = name,
                                                sizeLabel = sz,
                                                isImage = false
                                            )
                                        )
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                GlasmioContentUnavailableView(
                    GlasmioContentUnavailableConfiguration.empty(
                        text = "No Files Found",
                        secondaryText = "Try another folder or search keyword.",
                        systemName = "folder"
                    )
                )
            } else {
                LazyColumn(
                    state = rememberLazyListState(),
                    flingBehavior = rememberGlasmioFlingBehavior(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = sheetPadding.calculateBottomPadding() + 24.dp
                    )
                ) {
                    item {
                        GlasmioGroupedList {
                            filtered.forEachIndexed { idx, entry ->
                                val iconName = when {
                                    entry.isDirectory -> "folder.fill"
                                    entry.name.endsWith(".jpg", true) || entry.name.endsWith(".png", true) || entry.name.endsWith(".webp", true) -> "photo"
                                    entry.name.endsWith(".pdf", true) -> "doc.text"
                                    else -> "doc.fill"
                                }
                                GlasmioListRow(
                                    title = entry.name,
                                    subtitle = entry.subtitle,
                                    systemName = iconName,
                                    showTopSeparator = idx > 0,
                                    showDisclosure = entry.isDirectory,
                                    onClick = {
                                        if (entry.isDirectory) {
                                            folderStack.add(entry.file)
                                        } else {
                                            onAttachDocument(
                                                AttachmentDraft(
                                                    id = "doc_${entry.file.absolutePath.hashCode()}",
                                                    name = entry.name,
                                                    sizeLabel = entry.sizeLabel,
                                                    isImage = iconName == "photo",
                                                    uriString = Uri.fromFile(entry.file).toString()
                                                )
                                            )
                                            onDismiss()
                                        }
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


private data class LocalVideoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val sizeBytes: Long
)

private fun hasVideoReadPermission(context: Context): Boolean {
    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
}

private suspend fun queryDeviceVideos(context: Context): List<LocalVideoItem> = withContext(Dispatchers.IO) {
    val out = mutableListOf<LocalVideoItem>()
    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.SIZE
    )
    runCatching {
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            while (c.moveToNext() && out.size < 60) {
                val id = c.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                out += LocalVideoItem(
                    id = id,
                    uri = uri,
                    name = c.getString(nameCol) ?: "VID_$id.mp4",
                    durationMs = max(c.getLong(durCol), 0L),
                    sizeBytes = max(c.getLong(sizeCol), 1024L)
                )
            }
        }
    }
    out
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%d:%02d", min, sec)
}

/**
 * Native 3D iOS 27 Video Library Picker Sheet inside `GlasmioBottomSheet` (ZERO Android System Picker!).
 */
@Composable
fun Ios27VideoPickerSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onAttachVideos: (List<AttachmentDraft>) -> Unit,
    backdrop: Backdrop = LocalBlurBackdrop.current
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors
    var hasPerm by remember { mutableStateOf(hasVideoReadPermission(context)) }
    var videos by remember { mutableStateOf<List<LocalVideoItem>>(emptyList()) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted || hasVideoReadPermission(context)
    }

    LaunchedEffect(visible, hasPerm) {
        if (visible) {
            selectedIds = emptySet()
            hasPerm = hasVideoReadPermission(context)
            if (hasPerm) videos = queryDeviceVideos(context)
        }
    }

    val vidSheetState = rememberGlasmioSheetState(skipPartiallyExpanded = false, mediumHeight = 470.dp)
    GlasmioBottomSheet(
        visible = visible,
        skipPartiallyExpanded = false,
        backdrop = backdrop,
        sheetState = vidSheetState,
        onDismissRequest = onDismiss,
        title = "Videos",
        topBar = {
            GlasmioSheetTopToolbar(
                title = "Videos",
                navigation = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) { SfIcon("xmark", "Cancel") }
                },
                actions = {
                    if (selectedIds.isNotEmpty()) {
                        GlasmioSheetButton(
                            onClick = {
                                val picked = videos.filter { it.id in selectedIds }.map {
                                    AttachmentDraft(
                                        id = "vid_${it.id}",
                                        name = it.name,
                                        sizeLabel = formatFileSize(it.sizeBytes),
                                        isImage = false,
                                        uriString = it.uri.toString()
                                    )
                                }
                                onAttachVideos(picked)
                                onDismiss()
                            }
                        ) {
                            Text("Add (${selectedIds.size})", color = colors.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            )
        }
    ) {
        val sp = LocalGlasmioSheetContentPadding.current
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = sp.calculateTopPadding() + 6.dp)) {
            if (!hasPerm) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SfIcon("video.fill", null, size = 44.dp, tint = colors.accent)
                        Text("Allow Video Library Access", style = IosTypography.headline, fontWeight = FontWeight.SemiBold, color = colors.content)
                        Text("Browse your device videos natively inside the 3D iOS 27 sheet.", style = IosTypography.footnote, color = colors.secondaryContent)
                        GlasmioButton(
                            onClick = {
                                val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Manifest.permission.READ_MEDIA_VIDEO
                                } else Manifest.permission.READ_EXTERNAL_STORAGE
                                permLauncher.launch(perm)
                            },
                            size = GlasmioButtonSize.Medium
                        ) { Text("Grant Video Access", fontWeight = FontWeight.SemiBold) }
                    }
                }
            } else if (videos.isEmpty()) {
                GlasmioContentUnavailableView(
                    GlasmioContentUnavailableConfiguration.empty("No Videos Found", "Videos on your device will appear here.", "video")
                )
            } else {
                LazyColumn(
                    flingBehavior = rememberGlasmioFlingBehavior(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, sp.calculateBottomPadding() + 24.dp)
                ) {
                    item {
                        GlasmioGroupedList {
                            videos.forEachIndexed { idx, vid ->
                                val selected = vid.id in selectedIds
                                GlasmioListRow(
                                    title = vid.name,
                                    subtitle = "${formatDuration(vid.durationMs)} · ${formatFileSize(vid.sizeBytes)}",
                                    systemName = "video.fill",
                                    showTopSeparator = idx > 0,
                                    showDisclosure = false,
                                    trailing = {
                                        SfIcon(
                                            systemName = if (selected) "checkmark.circle.fill" else "circle",
                                            contentDescription = null,
                                            size = 22.dp,
                                            tint = if (selected) colors.accent else colors.tertiaryContent
                                        )
                                    },
                                    onClick = {
                                        selectedIds = if (selected) selectedIds - vid.id else selectedIds + vid.id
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
