package cz.jonas.bakaplus.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CropPreset(
    val aspectRatio: Float,
    val outputWidth: Int,
    val outputHeight: Int,
    val cornerFraction: Float,
    val title: String
) {
    AVATAR(
        aspectRatio = 1f,
        outputWidth = 512,
        outputHeight = 512,
        cornerFraction = 0.30f,
        title = "Oříznout profilovku"
    ),
    CHAT_ICON(
        aspectRatio = 1f,
        outputWidth = 512,
        outputHeight = 512,
        cornerFraction = 0.24f,
        title = "Oříznout ikonu kanálu"
    ),
    BANNER(
        aspectRatio = 3f,
        outputWidth = 1200,
        outputHeight = 400,
        cornerFraction = 0.14f,
        title = "Oříznout banner"
    )
}

private const val CROP_MAX_DECODE_PX = 2048
private const val CROP_MIN_SCALE = 1f
private const val CROP_MAX_SCALE = 5f

private fun clampOffset(
    offsetX: Float,
    offsetY: Float,
    bmpWidth: Int,
    bmpHeight: Int,
    totalScale: Float,
    cropWidthPx: Float,
    cropHeightPx: Float
): Offset {
    val maxX = ((bmpWidth * totalScale - cropWidthPx) / 2f).coerceAtLeast(0f)
    val maxY = ((bmpHeight * totalScale - cropHeightPx) / 2f).coerceAtLeast(0f)
    return Offset(
        x = offsetX.coerceIn(-maxX, maxX),
        y = offsetY.coerceIn(-maxY, maxY)
    )
}

private fun decodeUriForCrop(context: android.content.Context, uri: Uri): Bitmap? {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val srcW = info.size.width
        val srcH = info.size.height
        val longest = maxOf(srcW, srcH)
        if (longest > CROP_MAX_DECODE_PX && srcW > 0 && srcH > 0) {
            val scale = CROP_MAX_DECODE_PX.toFloat() / longest.toFloat()
            val targetW = (srcW * scale).roundToInt().coerceAtLeast(1)
            val targetH = (srcH * scale).roundToInt().coerceAtLeast(1)
            decoder.setTargetSize(targetW, targetH)
        }
    }
}

private fun exportCroppedJpeg(
    bitmap: Bitmap,
    preset: CropPreset,
    totalScale: Float,
    offsetX: Float,
    offsetY: Float,
    cropWidthPx: Float,
    cropHeightPx: Float
): ByteArray {
    val safeScale = totalScale.coerceAtLeast(0.0001f)
    val srcCenterX = bitmap.width / 2f - offsetX / safeScale
    val srcCenterY = bitmap.height / 2f - offsetY / safeScale
    val srcW = cropWidthPx / safeScale
    val srcH = cropHeightPx / safeScale

    var left = (srcCenterX - srcW / 2f).roundToInt()
    var top = (srcCenterY - srcH / 2f).roundToInt()
    var right = (srcCenterX + srcW / 2f).roundToInt()
    var bottom = (srcCenterY + srcH / 2f).roundToInt()

    left = left.coerceIn(0, (bitmap.width - 1).coerceAtLeast(0))
    top = top.coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
    right = right.coerceIn((left + 1).coerceAtMost(bitmap.width), bitmap.width)
    bottom = bottom.coerceIn((top + 1).coerceAtMost(bitmap.height), bitmap.height)

    val out = Bitmap.createBitmap(preset.outputWidth, preset.outputHeight, Bitmap.Config.ARGB_8888)
    try {
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val srcRect = Rect(left, top, right, bottom)
        val dstRect = Rect(0, 0, preset.outputWidth, preset.outputHeight)
        canvas.drawBitmap(bitmap, srcRect, dstRect, paint)
        val baos = ByteArrayOutputStream()
        out.compress(Bitmap.CompressFormat.JPEG, 90, baos)
        return baos.toByteArray()
    } finally {
        out.recycle()
    }
}

@Composable
fun ImageCropDialog(
    uri: Uri,
    preset: CropPreset,
    onDismiss: () -> Unit,
    onCropped: (ByteArray) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(uri) { mutableStateOf(true) }
    var exporting by remember(uri) { mutableStateOf(false) }
    var rotating by remember(uri) { mutableStateOf(false) }

    var userScale by remember(uri) { mutableFloatStateOf(1f) }
    var offsetX by remember(uri) { mutableFloatStateOf(0f) }
    var offsetY by remember(uri) { mutableFloatStateOf(0f) }

    LaunchedEffect(uri) {
        loading = true
        val decoded = withContext(Dispatchers.IO) {
            runCatching { decodeUriForCrop(context, uri) }.getOrNull()
        }
        if (decoded == null) {
            loading = false
            onError("Nepodařilo se načíst obrázek.")
            onDismiss()
        } else {
            sourceBitmap = decoded
            userScale = 1f
            offsetX = 0f
            offsetY = 0f
            loading = false
        }
    }

    var latestCropWidthPx by remember { mutableFloatStateOf(0f) }
    var latestCropHeightPx by remember { mutableFloatStateOf(0f) }
    var latestBaseScale by remember { mutableFloatStateOf(1f) }

    Dialog(
        onDismissRequest = { if (!exporting) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06070A))
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !exporting) { onDismiss() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Zrušit",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = if (exporting) 0.45f else 0.9f)
                    )
                }

                Text(
                    text = preset.title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val canConfirm = !loading && !exporting && !rotating && sourceBitmap != null && latestCropWidthPx > 0f
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (canConfirm) Color(0xFF3B82F6) else Color(0xFF3B82F6).copy(alpha = 0.35f))
                        .clickable(enabled = canConfirm) {
                            val bmp = sourceBitmap ?: return@clickable
                            val totalScale = latestBaseScale * userScale
                            val cropW = latestCropWidthPx
                            val cropH = latestCropHeightPx
                            val curX = offsetX
                            val curY = offsetY
                            exporting = true
                            scope.launch {
                                val result = withContext(Dispatchers.Default) {
                                    runCatching {
                                        exportCroppedJpeg(
                                            bitmap = bmp,
                                            preset = preset,
                                            totalScale = totalScale,
                                            offsetX = curX,
                                            offsetY = curY,
                                            cropWidthPx = cropW,
                                            cropHeightPx = cropH
                                        )
                                    }
                                }
                                exporting = false
                                result.onSuccess { bytes ->
                                    onCropped(bytes)
                                }.onFailure {
                                    onError("Nepodařilo se oříznout obrázek.")
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (exporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = "Použít",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = if (canConfirm) 1f else 0.55f)
                        )
                    }
                }
            }

            // Interactive crop viewport
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                val bmp = sourceBitmap
                if (loading || bmp == null) {
                    CircularProgressIndicator(color = Color(0xFF3B82F6))
                } else {
                    val horizontalMarginPx = with(density) { 24.dp.toPx() }
                    val viewportWPx = constraints.maxWidth.toFloat()
                    val viewportHPx = constraints.maxHeight.toFloat()
                    val maxCropW = (viewportWPx - horizontalMarginPx * 2f).coerceAtLeast(100f)
                    val maxCropH = (viewportHPx * 0.68f).coerceAtLeast(100f)

                    val cropWidthPx: Float
                    val cropHeightPx: Float
                    if (maxCropW / maxCropH > preset.aspectRatio) {
                        cropHeightPx = maxCropH
                        cropWidthPx = maxCropH * preset.aspectRatio
                    } else {
                        cropWidthPx = maxCropW
                        cropHeightPx = maxCropW / preset.aspectRatio
                    }

                    val baseScale = max(
                        cropWidthPx / bmp.width.toFloat(),
                        cropHeightPx / bmp.height.toFloat()
                    )

                    latestCropWidthPx = cropWidthPx
                    latestCropHeightPx = cropHeightPx
                    latestBaseScale = baseScale

                    val totalScale = baseScale * userScale
                    val imgBitmap = remember(bmp) { bmp.asImageBitmap() }
                    val bmpWidthDp = with(density) { bmp.width.toDp() }
                    val bmpHeightDp = with(density) { bmp.height.toDp() }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(bmp, cropWidthPx, cropHeightPx, baseScale) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    if (exporting || rotating) return@detectTransformGestures
                                    val newScale = (userScale * zoom).coerceIn(CROP_MIN_SCALE, CROP_MAX_SCALE)
                                    val newTotalScale = baseScale * newScale
                                    val clamped = clampOffset(
                                        offsetX = offsetX + pan.x,
                                        offsetY = offsetY + pan.y,
                                        bmpWidth = bmp.width,
                                        bmpHeight = bmp.height,
                                        totalScale = newTotalScale,
                                        cropWidthPx = cropWidthPx,
                                        cropHeightPx = cropHeightPx
                                    )
                                    userScale = newScale
                                    offsetX = clamped.x
                                    offsetY = clamped.y
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = imgBitmap,
                            contentDescription = preset.title,
                            contentScale = ContentScale.FillBounds,
                            filterQuality = FilterQuality.Medium,
                            modifier = Modifier
                                .size(width = bmpWidthDp, height = bmpHeightDp)
                                .graphicsLayer {
                                    scaleX = totalScale
                                    scaleY = totalScale
                                    translationX = offsetX
                                    translationY = offsetY
                                }
                        )

                        // Dark scrim with rounded cutout + border + rule-of-thirds grid
                        val borderPx = with(density) { 1.5.dp.toPx() }
                        val gridPx = with(density) { 1.dp.toPx() }
                        ComposeCanvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        ) {
                            drawRect(color = Color.Black.copy(alpha = 0.68f))

                            val left = (size.width - cropWidthPx) / 2f
                            val top = (size.height - cropHeightPx) / 2f
                            val radiusPx = min(cropWidthPx, cropHeightPx) * preset.cornerFraction
                            val topLeft = Offset(left, top)
                            val frameSize = Size(cropWidthPx, cropHeightPx)
                            val cornerRadius = CornerRadius(radiusPx, radiusPx)

                            drawRoundRect(
                                color = Color.Transparent,
                                topLeft = topLeft,
                                size = frameSize,
                                cornerRadius = cornerRadius,
                                blendMode = BlendMode.Clear
                            )

                            // Subtle 3x3 rule-of-thirds grid inside frame
                            val gridColor = Color.White.copy(alpha = 0.25f)
                            for (i in 1..2) {
                                val vx = left + cropWidthPx * (i / 3f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(vx, top + radiusPx * 0.25f),
                                    end = Offset(vx, top + cropHeightPx - radiusPx * 0.25f),
                                    strokeWidth = gridPx
                                )
                                val hy = top + cropHeightPx * (i / 3f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(left + radiusPx * 0.25f, hy),
                                    end = Offset(left + cropWidthPx - radiusPx * 0.25f, hy),
                                    strokeWidth = gridPx
                                )
                            }

                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.92f),
                                topLeft = topLeft,
                                size = frameSize,
                                cornerRadius = cornerRadius,
                                style = Stroke(width = borderPx)
                            )
                        }

                        if (rotating) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White)
                            }
                        }
                    }
                }
            }

            // Bottom controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Posouvej a přibližuj prsty pro přesné umístění",
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.58f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Oddálit",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(enabled = !loading && !exporting && !rotating && sourceBitmap != null) {
                                val bmp = sourceBitmap ?: return@clickable
                                val newScale = (userScale - 0.35f).coerceIn(CROP_MIN_SCALE, CROP_MAX_SCALE)
                                val clamped = clampOffset(
                                    offsetX, offsetY, bmp.width, bmp.height,
                                    latestBaseScale * newScale, latestCropWidthPx, latestCropHeightPx
                                )
                                userScale = newScale
                                offsetX = clamped.x
                                offsetY = clamped.y
                            }
                    )
                    Slider(
                        value = userScale,
                        onValueChange = { next ->
                            val bmp = sourceBitmap ?: return@Slider
                            val newScale = next.coerceIn(CROP_MIN_SCALE, CROP_MAX_SCALE)
                            val clamped = clampOffset(
                                offsetX, offsetY, bmp.width, bmp.height,
                                latestBaseScale * newScale, latestCropWidthPx, latestCropHeightPx
                            )
                            userScale = newScale
                            offsetX = clamped.x
                            offsetY = clamped.y
                        },
                        valueRange = CROP_MIN_SCALE..CROP_MAX_SCALE,
                        enabled = !loading && !exporting && !rotating && sourceBitmap != null,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF3B82F6),
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Přiblížit",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(enabled = !loading && !exporting && !rotating && sourceBitmap != null) {
                                val bmp = sourceBitmap ?: return@clickable
                                val newScale = (userScale + 0.35f).coerceIn(CROP_MIN_SCALE, CROP_MAX_SCALE)
                                val clamped = clampOffset(
                                    offsetX, offsetY, bmp.width, bmp.height,
                                    latestBaseScale * newScale, latestCropWidthPx, latestCropHeightPx
                                )
                                userScale = newScale
                                offsetX = clamped.x
                                offsetY = clamped.y
                            }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .clickable(enabled = !loading && !exporting && !rotating && sourceBitmap != null) {
                                val oldBmp = sourceBitmap ?: return@clickable
                                rotating = true
                                scope.launch {
                                    val rotated = withContext(Dispatchers.Default) {
                                        runCatching {
                                            val matrix = Matrix().apply { postRotate(90f) }
                                            Bitmap.createBitmap(oldBmp, 0, 0, oldBmp.width, oldBmp.height, matrix, true)
                                        }.getOrNull()
                                    }
                                    if (rotated != null && rotated !== oldBmp) {
                                        sourceBitmap = rotated
                                        userScale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else if (rotated == null) {
                                        onError("Nepodařilo se otočit obrázek.")
                                    }
                                    rotating = false
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Otočit 90°",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                            .clickable(enabled = !loading && !exporting && !rotating && sourceBitmap != null) {
                                userScale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Reset",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
