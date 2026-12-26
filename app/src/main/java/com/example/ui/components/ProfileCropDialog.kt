package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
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
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Shared transformation matrix used identically by BOTH the interactive circular preview Canvas
 * and [cropAndSaveAvatar] so every pixel inside the on-screen preview circle maps 1:1 to the
 * saved circular profile avatar with zero shift or scale discrepancy.
 */
internal fun buildAvatarCropMatrix(
    srcWidth: Float,
    srcHeight: Float,
    circleDiameterPx: Float,
    outputSizePx: Float,
    targetCenterX: Float,
    targetCenterY: Float,
    scale: Float,
    panOffsetX: Float,
    panOffsetY: Float,
    rotationAngle: Float
): Matrix {
    val safeW = srcWidth.coerceAtLeast(1f)
    val safeH = srcHeight.coerceAtLeast(1f)
    val safeCircle = circleDiameterPx.coerceAtLeast(1f)
    val baseScale = safeCircle / min(safeW, safeH)
    val outputToPreviewRatio = outputSizePx / safeCircle
    val totalScale = baseScale * scale * outputToPreviewRatio

    return Matrix().apply {
        postTranslate(-safeW / 2f, -safeH / 2f)
        postScale(totalScale, totalScale)
        postRotate(rotationAngle)
        postTranslate(
            targetCenterX + panOffsetX * outputToPreviewRatio,
            targetCenterY + panOffsetY * outputToPreviewRatio
        )
    }
}

@Composable
fun ProfileCropDialog(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onCroppedSaved: (savedPath: String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var activeCircleDiameterPx by remember { mutableFloatStateOf(with(density) { 276.dp.toPx() }) }

    LaunchedEffect(imageUri) {
        withContext(Dispatchers.IO) {
            try {
                val bmp = loadFullResolutionBitmap(context, imageUri)
                withContext(Dispatchers.Main) {
                    sourceBitmap = bmp
                    isLoading = false
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    isLoading = false
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0F0F14)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .testTag("profile_crop_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel",
                            tint = Color.White
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Profile Avatar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Pinch or slide to zoom & adjust",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }

                    IconButton(
                        onClick = {
                            val bmp = sourceBitmap ?: return@IconButton
                            val capturedDiameterPx = activeCircleDiameterPx.coerceAtLeast(1f)
                            isSaving = true
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    val savedPath = cropAndSaveAvatar(
                                        context = context,
                                        sourceBitmap = bmp,
                                        scale = scale,
                                        panOffset = panOffset,
                                        rotationAngle = rotationAngle,
                                        viewportSizePx = capturedDiameterPx
                                    )
                                    withContext(Dispatchers.Main) {
                                        isSaving = false
                                        onCroppedSaved(savedPath)
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    withContext(Dispatchers.Main) {
                                        isSaving = false
                                    }
                                }
                            }
                        },
                        enabled = !isSaving && sourceBitmap != null,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFEF5350), Color(0xFFDC2626))
                                )
                            )
                            .testTag("profile_crop_apply_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Apply Crop",
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Interactive Cropping Viewport — uses exact same crop matrix as cropAndSaveAvatar
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val boxWidth = maxWidth
                    val boxHeight = maxHeight
                    val cropSize = min(min(boxWidth.value, boxHeight.value) * 0.84f, 286f).dp
                    val cropSizePx = with(density) { cropSize.toPx() }
                    val cutoutInsetPx = with(density) { 4.dp.toPx() }
                    val exactCutoutDiameterPx = (cropSizePx - cutoutInsetPx).coerceAtLeast(1f)

                    SideEffect {
                        activeCircleDiameterPx = exactCutoutDiameterPx
                    }

                    if (isLoading) {
                        CircularProgressIndicator(color = Color(0xFFEF5350))
                    } else if (sourceBitmap != null) {
                        val bmp = sourceBitmap!!
                        val drawPaint = remember {
                            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                        }
                        val maskPath = remember { Path().apply { fillType = PathFillType.EvenOdd } }
                        val ringBrush = remember {
                            Brush.sweepGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.95f),
                                    Color(0xFFFF8A80).copy(alpha = 0.72f),
                                    Color.White.copy(alpha = 0.30f),
                                    Color(0xFFFF5252).copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.95f)
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(cropSize)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFF14161E))
                                .pointerInput(cropSizePx) {
                                    detectTransformGestures { centroid, pan, zoom, _ ->
                                        val oldScale = scale
                                        val newScale = (oldScale * zoom).coerceIn(0.5f, 4.0f)
                                        val zoomFactor = newScale / oldScale
                                        val viewportCenter = Offset(cropSizePx / 2f, cropSizePx / 2f)
                                        scale = newScale
                                        panOffset = (centroid - viewportCenter) * (1f - zoomFactor) +
                                            panOffset * zoomFactor +
                                            pan
                                    }
                                }
                                .testTag("profile_crop_viewport"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val circleDiameter = (min(size.width, size.height) - cutoutInsetPx).coerceAtLeast(1f)
                                val circleRadius = circleDiameter * 0.5f

                                // 1. Pixel-accurate image render matching cropAndSaveAvatar 1:1
                                val previewMatrix = buildAvatarCropMatrix(
                                    srcWidth = bmp.width.toFloat(),
                                    srcHeight = bmp.height.toFloat(),
                                    circleDiameterPx = circleDiameter,
                                    outputSizePx = circleDiameter,
                                    targetCenterX = cx,
                                    targetCenterY = cy,
                                    scale = scale,
                                    panOffsetX = panOffset.x,
                                    panOffsetY = panOffset.y,
                                    rotationAngle = rotationAngle
                                )
                                drawContext.canvas.nativeCanvas.drawBitmap(bmp, previewMatrix, drawPaint)

                                // 2. Dark frosted mask outside the exact circular output region
                                maskPath.reset()
                                maskPath.addRect(ComposeRect(0f, 0f, size.width, size.height))
                                maskPath.addOval(
                                    ComposeRect(
                                        center = Offset(cx, cy),
                                        radius = circleRadius
                                    )
                                )
                                drawPath(
                                    path = maskPath,
                                    color = Color.Black.copy(alpha = 0.72f)
                                )

                                // 3. Thin luminous ring aligned right on the cutout perimeter
                                drawCircle(
                                    brush = ringBrush,
                                    radius = circleRadius,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Could not load selected photo",
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Elevated Fine-tuning Controls Dock: Minimal Modern Zoom Slider + Percentages + Rotate + Reset
                val minZoom = 0.5f
                val maxZoom = 4.0f
                val zoomPercent = (scale * 100f).roundToInt()
                val deltaFromDefault = zoomPercent - 100
                val deltaText = when {
                    deltaFromDefault > 0 -> "+$deltaFromDefault%"
                    deltaFromDefault < 0 -> "$deltaFromDefault%"
                    else -> "Default"
                }
                val accentSky = Color(0xFFEF5350)
                val accentDeep = Color(0xFFDC2626)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("profile_crop_controls_dock")
                ) {
                    // Minimal Zoom Header: Label + Exact Zoom Percentage & Offset From Default
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Zoom",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp,
                            color = Color.White.copy(alpha = 0.62f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.11f), CircleShape)
                                .testTag("profile_crop_zoom_readout")
                                .clickable(role = Role.Button) {
                                    scale = 1.0f
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$zoomPercent%",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 1.dp, height = 10.dp)
                                    .background(Color.White.copy(alpha = 0.18f))
                            )
                            Text(
                                text = deltaText,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (deltaFromDefault == 0) {
                                    Color.White.copy(alpha = 0.58f)
                                } else {
                                    accentSky
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Minimal Modern Custom Zoom Slider Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .testTag("profile_crop_zoom_out_button")
                                .clickable(role = Role.Button) {
                                    scale = (scale - 0.10f).coerceIn(minZoom, maxZoom)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Zoom Out",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        MinimalZoomSlider(
                            value = scale,
                            valueRange = minZoom..maxZoom,
                            defaultDetentValue = 1.0f,
                            onValueChange = { scale = it },
                            accentStart = accentSky,
                            accentEnd = accentDeep,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp)
                                .testTag("profile_crop_zoom_slider")
                        )

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .testTag("profile_crop_zoom_in_button")
                                .clickable(role = Role.Button) {
                                    scale = (scale + 0.10f).coerceIn(minZoom, maxZoom)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Zoom In",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Subtle Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .height(0.75.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Secondary Tools: Rotate 90 & Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .testTag("profile_crop_rotate_button")
                                .clickable(role = Role.Button) {
                                    rotationAngle = (rotationAngle + 90f) % 360f
                                }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.RotateRight,
                                    contentDescription = "Rotate 90°",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Rotate",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .testTag("profile_crop_reset_button")
                                .clickable(role = Role.Button) {
                                    scale = 1f
                                    panOffset = Offset.Zero
                                    rotationAngle = 0f
                                }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reset",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reset",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Elevate the zoom/crop control bar comfortably above the bottom navigation area
                Spacer(modifier = Modifier.height(34.dp))
            }
        }
    }
}

@Composable
private fun MinimalZoomSlider(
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
        label = "minimalZoomThumbSize"
    )

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val detentFraction = ((defaultDetentValue - valueRange.start) / span).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .height(44.dp),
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
            // Gentle magnetic snap right onto 100% default
            val snapped = if (abs(rawVal - defaultDetentValue) < 0.025f) {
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
            // Subtle slim background rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = maxThumbDp * 0.5f)
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            // Active highlight bar anchored symmetrically between Default (100%) and current Zoom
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

            // Minimal Default (100%) Tick Marker
            val isAtDefault = abs(value - defaultDetentValue) < 0.015f
            Box(
                modifier = Modifier
                    .offset { IntOffset((detentOffsetPx - with(density) { 1.dp.toPx() }).roundToInt(), 0) }
                    .size(width = 2.dp, height = if (isAtDefault) 11.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (isAtDefault) accentStart else Color.White.copy(alpha = 0.40f)
                    )
            )

            // Minimal Floating Glass Pill Thumb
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

private fun loadFullResolutionBitmap(context: Context, uri: Uri): Bitmap? {
    var inputStream: InputStream? = null
    try {
        inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(inputStream, null, boundsOpts)
        inputStream.close()

        val maxDim = 2048
        var sampleSize = 1
        while (boundsOpts.outWidth / (sampleSize * 2) >= maxDim || boundsOpts.outHeight / (sampleSize * 2) >= maxDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val raw = BitmapFactory.decodeStream(inputStream, null, decodeOpts) ?: return null
        inputStream.close()

        // Check EXIF rotation
        val exifStream = context.contentResolver.openInputStream(uri)
        var orientation = ExifInterface.ORIENTATION_NORMAL
        if (exifStream != null) {
            try {
                val exif = ExifInterface(exifStream)
                orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } finally {
                exifStream.close()
            }
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        }

        return if (!matrix.isIdentity) {
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated != raw) raw.recycle()
            rotated
        } else {
            raw
        }
    } catch (e: Exception) {
        e.printStackTrace()
        return null
    } finally {
        try {
            inputStream?.close()
        } catch (_: Exception) {}
    }
}

private fun cropAndSaveAvatar(
    context: Context,
    sourceBitmap: Bitmap,
    scale: Float,
    panOffset: Offset,
    rotationAngle: Float,
    viewportSizePx: Float
): String {
    val targetResolution = 720
    val output = Bitmap.createBitmap(targetResolution, targetResolution, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val radius = targetResolution / 2f
    canvas.drawCircle(radius, radius, radius, paint)
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

    val matrix = buildAvatarCropMatrix(
        srcWidth = sourceBitmap.width.toFloat(),
        srcHeight = sourceBitmap.height.toFloat(),
        circleDiameterPx = viewportSizePx,
        outputSizePx = targetResolution.toFloat(),
        targetCenterX = radius,
        targetCenterY = radius,
        scale = scale,
        panOffsetX = panOffset.x,
        panOffsetY = panOffset.y,
        rotationAngle = rotationAngle
    )

    canvas.drawBitmap(sourceBitmap, matrix, paint)

    // Save with zero compression artifacts (Lossless PNG)
    val avatarDir = File(context.filesDir, "avatar").apply { if (!exists()) mkdirs() }
    avatarDir.listFiles()?.forEach { it.delete() } // Clean prior avatar files

    val targetFile = File(avatarDir, "profile_avatar_${System.currentTimeMillis()}.png")
    FileOutputStream(targetFile).use { out ->
        output.compress(Bitmap.CompressFormat.PNG, 100, out)
    }

    output.recycle()
    return targetFile.absolutePath
}
