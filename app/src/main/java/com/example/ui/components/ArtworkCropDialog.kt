package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ArtworkCropDialog(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onCroppedSaved: (savedFilePath: String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var userScale by remember { mutableFloatStateOf(1.0f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var measuredViewportPx by remember { mutableFloatStateOf(800f) }

    val primaryAccent = MaterialTheme.colorScheme.primary
    val accentContentColor = remember(primaryAccent) {
        if (ColorUtils.calculateLuminance(primaryAccent.toArgb()) > 0.52) Color(0xFF111318) else Color.White
    }

    // Load source bitmap
    LaunchedEffect(imageUri) {
        isLoading = true
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(imageUri)?.use { stream ->
                    val options = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    val bytes = stream.readBytes()
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

                    val maxDimension = 2048
                    var sampleSize = 1
                    while (options.outWidth / sampleSize > maxDimension || options.outHeight / sampleSize > maxDimension) {
                        sampleSize *= 2
                    }

                    val decodeOptions = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
                    sourceBitmap = decoded
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0B10))
                .testTag("artwork_crop_dialog"),
            color = Color(0xFF0A0B10)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel",
                            tint = Color.White
                        )
                    }

                    Text(
                        text = "Crop Album Artwork",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    IconButton(
                        onClick = {
                            userScale = 1.0f
                            panOffsetX = 0f
                            panOffsetY = 0f
                            rotationAngle = 0f
                        },
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset Crop",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Center Square Crop Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = primaryAccent,
                            modifier = Modifier.size(48.dp)
                        )
                    } else if (sourceBitmap != null) {
                        val bmp = sourceBitmap!!
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 440.dp)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            val viewportSizePx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                            LaunchedEffect(viewportSizePx) {
                                measuredViewportPx = viewportSizePx
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(22.dp))
                                    .border(1.5.dp, primaryAccent.copy(alpha = 0.80f), RoundedCornerShape(22.dp))
                                    .pointerInput(Unit) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            userScale = (userScale * zoom).coerceIn(0.8f, 4.0f)
                                            panOffsetX += pan.x
                                            panOffsetY += pan.y
                                        }
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val canvasW = size.width
                                    val canvasH = size.height

                                    drawRect(Color(0xFF000000))

                                    val matrix = Matrix()
                                    val srcW = bmp.width.toFloat()
                                    val srcH = bmp.height.toFloat()

                                    matrix.postTranslate(-srcW / 2f, -srcH / 2f)
                                    val baseScale = max(canvasW / srcW, canvasH / srcH)
                                    val currentScale = baseScale * userScale
                                    matrix.postScale(currentScale, currentScale)
                                    matrix.postRotate(rotationAngle)
                                    matrix.postTranslate(canvasW / 2f + panOffsetX, canvasH / 2f + panOffsetY)

                                    drawContext.canvas.nativeCanvas.drawBitmap(
                                        bmp,
                                        matrix,
                                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                                    )

                                    val strokeColor = Color.White.copy(alpha = 0.30f)
                                    val strokeWidth = 1.dp.toPx()
                                    drawLine(strokeColor, Offset(canvasW / 3f, 0f), Offset(canvasW / 3f, canvasH), strokeWidth)
                                    drawLine(strokeColor, Offset(canvasW * 2f / 3f, 0f), Offset(canvasW * 2f / 3f, canvasH), strokeWidth)
                                    drawLine(strokeColor, Offset(0f, canvasH / 3f), Offset(canvasW, canvasH / 3f), strokeWidth)
                                    drawLine(strokeColor, Offset(0f, canvasH * 2f / 3f), Offset(canvasW, canvasH * 2f / 3f), strokeWidth)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Could not load image",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )
                    }
                }

                // Elevated Modern Minimal Frosted Control Dock + Action Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF151822).copy(alpha = 0.92f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "ZOOM",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.4.sp,
                                    color = Color.White.copy(alpha = 0.60f)
                                )

                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(primaryAccent.copy(alpha = 0.18f))
                                        .clickable(role = Role.Button) { userScale = 1.0f }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${(userScale * 100).roundToInt()}%",
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                    .clickable(enabled = !isSaving, role = Role.Button) {
                                        rotationAngle = (rotationAngle + 90f) % 360f
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("artwork_crop_rotate_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.RotateRight,
                                        contentDescription = "Rotate 90 degrees",
                                        tint = Color.White.copy(alpha = 0.90f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Rotate 90\u00b0",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.90f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { userScale = (userScale - 0.15f).coerceAtLeast(0.8f) },
                                enabled = !isSaving
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Zoom Out",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            MinimalArtworkZoomSlider(
                                value = userScale,
                                valueRange = 0.8f..4.0f,
                                defaultDetentValue = 1.0f,
                                onValueChange = { userScale = it },
                                accentStart = primaryAccent,
                                accentEnd = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("artwork_crop_zoom_slider")
                            )

                            IconButton(
                                onClick = { userScale = (userScale + 0.15f).coerceAtMost(4.0f) },
                                enabled = !isSaving
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Zoom In",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bottom Action Buttons: Cancel & Apply Crop
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Cancel", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                val bmp = sourceBitmap ?: return@Button
                                isSaving = true
                                coroutineScope.launch {
                                    val savedPath = withContext(Dispatchers.IO) {
                                        cropAndSaveArtwork(
                                            context = context,
                                            source = bmp,
                                            userScale = userScale,
                                            panX = panOffsetX,
                                            panY = panOffsetY,
                                            rotationAngle = rotationAngle,
                                            viewportSizePx = measuredViewportPx
                                        )
                                    }
                                    isSaving = false
                                    if (savedPath != null) {
                                        onCroppedSaved(savedPath)
                                    }
                                }
                            },
                            enabled = sourceBitmap != null && !isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("artwork_crop_apply_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryAccent,
                                contentColor = accentContentColor
                            )
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = accentContentColor,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Apply Crop", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Elevate controls comfortably above bottom system navigation / gesture pill
                    Spacer(modifier = Modifier.height(22.dp))
                }
            }
        }
    }
}

@Composable
private fun MinimalArtworkZoomSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    defaultDetentValue: Float,
    onValueChange: (Float) -> Unit,
    accentStart: Color,
    accentEnd: Color,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var isDragging by remember { mutableStateOf(false) }

    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 18.dp else 14.dp,
        animationSpec = tween(durationMillis = 120),
        label = "minimalArtworkZoomThumbSize"
    )

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val detentFraction = ((defaultDetentValue - valueRange.start) / span).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier.height(48.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val trackHeight = 3.dp
        val maxThumbDp = 18.dp
        val maxThumbPx = with(density) { maxThumbDp.toPx() }
        val usableWidthPx = (constraints.maxWidth.toFloat() - maxThumbPx).coerceAtLeast(1f)
        val thumbOffsetPx = (maxThumbPx * 0.5f) + fraction * usableWidthPx
        val detentOffsetPx = (maxThumbPx * 0.5f) + detentFraction * usableWidthPx

        fun updateFromX(xPx: Float) {
            val rawFrac = ((xPx - maxThumbPx * 0.5f) / usableWidthPx).coerceIn(0f, 1f)
            val rawVal = valueRange.start + rawFrac * span
            val snapped = if (abs(rawVal - defaultDetentValue) < 0.03f) {
                defaultDetentValue
            } else {
                rawVal.coerceIn(valueRange.start, valueRange.endInclusive)
            }
            currentOnValueChange(snapped)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(usableWidthPx, valueRange) {
                    detectTapGestures { offset ->
                        updateFromX(offset.x)
                    }
                }
                .pointerInput(usableWidthPx, valueRange) {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            isDragging = true
                            updateFromX(startOffset.x)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            updateFromX(change.position.x)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Slim frosted rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = maxThumbDp * 0.5f)
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            // Active fill anchored symmetrically between 100% detent and current zoom
            val startPx = min(detentOffsetPx, thumbOffsetPx)
            val widthPx = abs(thumbOffsetPx - detentOffsetPx).coerceAtLeast(with(density) { 2.dp.toPx() })
            Box(
                modifier = Modifier
                    .offset { IntOffset(startPx.roundToInt(), 0) }
                    .width(with(density) { widthPx.toDp() })
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(accentStart, accentEnd)))
            )

            // Minimal 100% detent tick
            val isAtDefault = abs(value - defaultDetentValue) < 0.015f
            Box(
                modifier = Modifier
                    .offset { IntOffset((detentOffsetPx - with(density) { 1.dp.toPx() }).roundToInt(), 0) }
                    .size(width = 2.dp, height = if (isAtDefault) 11.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (isAtDefault) accentStart else Color.White.copy(alpha = 0.40f))
            )

            // Minimal floating pill thumb
            val currentThumbPx = with(density) { thumbSize.toPx() }
            Box(
                modifier = Modifier
                    .offset { IntOffset((thumbOffsetPx - currentThumbPx * 0.5f).roundToInt(), 0) }
                    .size(thumbSize)
                    .shadow(elevation = if (isDragging) 8.dp else 4.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(
                        width = if (isDragging) 2.dp else 1.5.dp,
                        color = accentStart,
                        shape = CircleShape
                    )
            )
        }
    }
}

private fun cropAndSaveArtwork(
    context: Context,
    source: Bitmap,
    userScale: Float,
    panX: Float,
    panY: Float,
    rotationAngle: Float,
    viewportSizePx: Float,
    outputDimension: Int = 800
): String? {
    return try {
        val outputBitmap = Bitmap.createBitmap(outputDimension, outputDimension, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(outputBitmap)

        val matrix = Matrix()
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()

        matrix.postTranslate(-srcW / 2f, -srcH / 2f)

        val baseScale = max(outputDimension / srcW, outputDimension / srcH)
        val finalScale = baseScale * userScale
        matrix.postScale(finalScale, finalScale)
        matrix.postRotate(rotationAngle)

        val panScale = outputDimension / viewportSizePx.coerceAtLeast(1f)
        matrix.postTranslate(
            outputDimension / 2f + panX * panScale,
            outputDimension / 2f + panY * panScale
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)

        val artDir = File(context.filesDir, "custom_artwork").apply {
            if (!exists()) mkdirs()
        }
        val targetFile = File(artDir, "art_${System.currentTimeMillis()}.jpg")
        FileOutputStream(targetFile).use { out ->
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        outputBitmap.recycle()
        targetFile.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
