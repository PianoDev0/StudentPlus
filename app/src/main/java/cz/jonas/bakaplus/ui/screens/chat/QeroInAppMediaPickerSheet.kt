package cz.jonas.bakaplus.ui.screens.chat

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import cz.jonas.bakaplus.data.qero.QeroAttachmentCompressor
import cz.jonas.bakaplus.system.LocalHaptic
import cz.jonas.bakaplus.ui.theme.LocalStudentColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

private data class LocalMediaItem(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val dateModifiedSec: Long,
    val durationMs: Long = 0L
)

private fun requiredMediaPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun checkMediaAccess(context: Context): Pair<Boolean, Boolean> {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            val img = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
            val vid = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            val partial = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
            (img || vid || partial) to (!img && !vid && partial)
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val img = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
            val vid = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            (img || vid) to false
        }
        else -> {
            val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            read to false
        }
    }
}

private fun queryRecentMedia(context: Context, maxItems: Int = 90): List<LocalMediaItem> {
    val resolver = context.contentResolver
    val items = ArrayList<LocalMediaItem>(maxItems)

    // Recent images
    runCatching {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_MODIFIED
        )
        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
            var count = 0
            while (c.moveToNext() && count < maxItems) {
                val id = c.getLong(idCol)
                val date = c.getLong(dateCol)
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                items.add(LocalMediaItem(id = id, uri = uri, isVideo = false, dateModifiedSec = date))
                count++
            }
        }
    }

    // Recent videos
    runCatching {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DURATION
        )
        resolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            var count = 0
            while (c.moveToNext() && count < maxItems / 2) {
                val id = c.getLong(idCol)
                val date = c.getLong(dateCol)
                val dur = if (!c.isNull(durCol)) c.getLong(durCol) else 0L
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                items.add(LocalMediaItem(id = id, uri = uri, isVideo = true, dateModifiedSec = date, durationMs = dur))
                count++
            }
        }
    }

    return items.sortedByDescending { it.dateModifiedSec }.take(maxItems)
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

/**
 * In-app Qero attachment sheet:
 * - "Odeslat soubor" button + original quality toggle above the grid.
 * - 3-column recent media grid with a "Vyfotit" camera tile as the first cell.
 * - Native system picker fallback ("Galerie" / denied permission card).
 */
@Composable
fun QeroInAppMediaPickerSheet(
    show: Boolean,
    maxSelectable: Int,
    originalQuality: Boolean,
    onOriginalQualityChange: (Boolean) -> Unit,
    onPickMediaUris: (List<Uri>) -> Unit,
    onTakePhoto: () -> Unit,
    onOpenGifPicker: () -> Unit = {},
    onOpenNativeGallery: () -> Unit,
    onOpenNativeFilePicker: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalStudentColors.current
    val haptic = LocalHaptic.current
    val cardBorder = if (sem.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
    val fg = MiuixTheme.colorScheme.onSurface
    val subtleFill = if (sem.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)

    var accessState by remember { mutableStateOf(checkMediaAccess(context)) }
    var mediaItems by remember { mutableStateOf<List<LocalMediaItem>>(emptyList()) }
    var loadingMedia by remember { mutableStateOf(false) }
    val selectedUris = remember { mutableStateListOf<Uri>() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        accessState = checkMediaAccess(context)
    }

    LaunchedEffect(show, accessState.first, accessState.second) {
        if (!show) {
            selectedUris.clear()
            return@LaunchedEffect
        }
        accessState = checkMediaAccess(context)
        if (accessState.first) {
            loadingMedia = true
            mediaItems = withContext(Dispatchers.IO) { queryRecentMedia(context, maxItems = 90) }
            loadingMedia = false
        } else {
            mediaItems = emptyList()
        }
    }

    OverlayBottomSheet(
        show = show,
        backgroundColor = sem.sheetBackground,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row + native gallery fallback shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Přiložit do chatu", fontSize = 16.sp, fontWeight = FontWeight.Black)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, cardBorder, RoundedCornerShape(999.dp))
                        .clickable {
                            haptic("tick")
                            onDismiss()
                            onOpenNativeGallery()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Systémová galerie",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fg
                    )
                }
            }

            // Prominent file picker + GIF button row above the media grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            haptic("tick")
                            onDismiss()
                            onOpenNativeFilePicker()
                        }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(subtleFill)
                            .border(1.dp, cardBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Odeslat soubor",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "PDF, dokumenty, média (max 15 MB)",
                            fontSize = 10.5.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            haptic("tick")
                            onDismiss()
                            onOpenGifPicker()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GifBox,
                        contentDescription = "GIF",
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "GIF",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = fg
                    )
                }
            }

            // HD quality toggle row (for images up to 15 MB)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOriginalQualityChange(!originalQuality) }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (originalQuality) sem.accentBlue
                                    else MiuixTheme.colorScheme.surfaceContainerHighest
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "HD",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (originalQuality) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        Text(
                            text = "Fotky ve vysoké kvalitě (do 15 MB)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (originalQuality) {
                            "Odešle fotky do 15 MB bez zmenšení včetně EXIF."
                        } else {
                            "Zmenší fotky i videa, ale zachová EXIF metadata."
                        },
                        fontSize = 10.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(if (originalQuality) sem.accentBlue else MiuixTheme.colorScheme.surfaceContainerHighest)
                        .padding(2.dp),
                    contentAlignment = if (originalQuality) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            }

            HorizontalDivider(color = cardBorder)

            if (accessState.second) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(sem.accentBlue.copy(alpha = 0.12f))
                        .clickable { permissionLauncher.launch(requiredMediaPermissions()) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Zobrazeny jen vybrané fotky",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Vybrat další",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = sem.accentBlue
                    )
                }
            }

            // 3-column media grid: tile 0 = Camera ("Vyfotit")
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 330.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "camera_tile") {
                    Column(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                haptic("tick")
                                onDismiss()
                                onTakePhoto()
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Vyfotit",
                            tint = fg,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "Vyfotit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = fg
                        )
                    }
                }

                if (accessState.first) {
                    items(mediaItems, key = { "${if (it.isVideo) "v" else "i"}_${it.id}" }) { item ->
                        val selIndex = selectedUris.indexOf(item.uri)
                        val isSelected = selIndex >= 0
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) fg else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    haptic("tick")
                                    if (isSelected) {
                                        selectedUris.remove(item.uri)
                                    } else if (selectedUris.size < maxSelectable) {
                                        selectedUris.add(item.uri)
                                    }
                                }
                        ) {
                            MediaStoreThumbnail(
                                item = item,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.26f))
                                )
                            }
                            if (item.isVideo) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.68f))
                                        .padding(horizontal = 4.dp, vertical = 1.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    if (item.durationMs > 0L) {
                                        Text(
                                            text = formatDurationMs(item.durationMs),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) fg else Color.Black.copy(alpha = 0.42f)
                                    )
                                    .border(1.5.dp, Color.White.copy(alpha = 0.90f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Text(
                                        text = (selIndex + 1).toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (sem.isDark) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!accessState.first) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pro rychlý náhled fotek a videí povol přístup ke galerii, nebo použij systémový výběr.",
                        fontSize = 11.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(sem.accentBlue)
                                .clickable { permissionLauncher.launch(requiredMediaPermissions()) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Povolit galerii", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, cardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    onDismiss()
                                    onOpenNativeGallery()
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Systémový výběr", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (!loadingMedia && mediaItems.isEmpty()) {
                Text(
                    text = "V galerii se nenašla žádná média.",
                    fontSize = 11.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }

            if (selectedUris.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(sem.accentBlue)
                        .clickable {
                            haptic("light")
                            val picked = selectedUris.toList()
                            selectedUris.clear()
                            onDismiss()
                            onPickMediaUris(picked)
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedUris.size == 1) "Přiložit 1 položku" else "Přiložit (${selectedUris.size})",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaStoreThumbnail(
    item: LocalMediaItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.uri) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.loadThumbnail(item.uri, Size(280, 280), null)
            }.getOrNull() ?: run {
                if (item.isVideo) {
                    QeroAttachmentCompressor.decodeLocalVideoPreview(context, item.uri, 280)
                } else {
                    QeroAttachmentCompressor.decodeLocalPreview(context, item.uri, 280)
                }
            }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(MiuixTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (item.isVideo) Icons.Rounded.PlayArrow else Icons.Rounded.Image,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
