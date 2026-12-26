package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.TrackEntity
import com.example.ui.glass.LiquidGlassAlertDialog
import com.example.ui.glass.LiquidGlassModalOverlay
import com.example.ui.glass.LiquidGlassMorphAnchor
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Floating elastic Liquid Glass Playing Queue sheet featuring:
 * - True AGSL refraction via root [LiquidGlassModalOverlay]
 * - Swipe right on a queued track to bump it to Play Next
 * - Swipe left on a queued track to remove it (with inline Undo pill)
 * - Smooth drag-handle reordering with haptic ticks and stale-state-safe closures
 * - Non-stacking "Save Queue as Playlist" dialog swap
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<TrackEntity>,
    currentTrack: TrackEntity,
    palette: ExtractedPalette,
    onClose: () -> Unit,
    onPlayTrack: (TrackEntity) -> Unit = {},
    onReorderQueue: ((Int, Int) -> Unit)? = null,
    onRemoveFromQueue: ((String) -> Pair<Int, TrackEntity>?)? = null,
    onRestoreQueueTrack: ((Int, TrackEntity) -> Unit)? = null,
    onMoveQueueTrackToNext: ((String) -> Boolean)? = null,
    onSaveQueueAsPlaylist: ((String, List<String>) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val darkBase = palette.getDarkerPaletteColor()
    val bgGradient = remember(palette, darkBase) {
        Brush.verticalGradient(
            colors = listOf(
                palette.surfaceColor.copy(alpha = 0.96f),
                darkBase.copy(alpha = 0.98f),
                Color(0xFF0C0E14),
                Color(0xFF050608)
            )
        )
    }

    var localQueue by remember { mutableStateOf(queue) }
    var draggingTrackId by remember { mutableStateOf<String?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragCurrentIndex by remember { mutableIntStateOf(-1) }
    var showSavePlaylistDialog by remember { mutableStateOf(false) }
    var playlistNameInput by remember { mutableStateOf("") }
    var recentlyRemoved by remember { mutableStateOf<Pair<Int, TrackEntity>?>(null) }

    LaunchedEffect(queue, draggingTrackId) {
        if (draggingTrackId == null) {
            localQueue = queue
        }
    }

    LaunchedEffect(recentlyRemoved) {
        if (recentlyRemoved != null) {
            delay(4200L)
            recentlyRemoved = null
        }
    }

    val currentQueueRef = rememberUpdatedState(localQueue)
    val latestOnReorder = rememberUpdatedState(onReorderQueue)
    val latestOnRemove = rememberUpdatedState(onRemoveFromQueue)
    val latestOnMoveNext = rememberUpdatedState(onMoveQueueTrackToNext)

    val initialIndex = remember(currentTrack.id) {
        val idx = localQueue.indexOfFirst { it.id == currentTrack.id }
        if (idx >= 0) idx else 0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

    LaunchedEffect(currentTrack.id) {
        val targetIdx = currentQueueRef.value.indexOfFirst { it.id == currentTrack.id }
        if (targetIdx >= 0 && draggingTrackId == null) {
            listState.scrollToItem(targetIdx)
        }
    }

    val density = LocalDensity.current
    val edgeZonePx = with(density) { 76.dp.toPx() }
    val minScrollPxPerFrame = with(density) { 4.dp.toPx() }
    val maxScrollPxPerFrame = with(density) { 18.dp.toPx() }

    val currentQueueIdx = remember(localQueue, currentTrack.id) {
        localQueue.indexOfFirst { it.id == currentTrack.id }
    }

    fun trySwapDraggedItem() {
        val activeId = draggingTrackId ?: return
        val liveList = currentQueueRef.value
        val curIdx = liveList.indexOfFirst { it.id == activeId }
        if (curIdx < 0) return

        val visibleItems = listState.layoutInfo.visibleItemsInfo
        val itemInfo = visibleItems.firstOrNull { it.key == activeId } ?: return
        val dragCenterY = itemInfo.offset + draggingOffsetY + itemInfo.size * 0.5f

        val nextInfo = visibleItems.firstOrNull { it.index == curIdx + 1 }
        if (nextInfo != null && dragCenterY > nextInfo.offset + nextInfo.size * 0.55f) {
            val mutable = liveList.toMutableList()
            val moved = mutable.removeAt(curIdx)
            mutable.add(curIdx + 1, moved)
            localQueue = mutable
            dragCurrentIndex = curIdx + 1
            draggingOffsetY -= (nextInfo.offset - itemInfo.offset).toFloat()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            return
        }

        val prevInfo = visibleItems.firstOrNull { it.index == curIdx - 1 }
        if (prevInfo != null && dragCenterY < prevInfo.offset + prevInfo.size * 0.45f) {
            val mutable = liveList.toMutableList()
            val moved = mutable.removeAt(curIdx)
            mutable.add(curIdx - 1, moved)
            localQueue = mutable
            dragCurrentIndex = curIdx - 1
            draggingOffsetY -= (prevInfo.offset - itemInfo.offset).toFloat()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Continuous smooth viewport-edge auto-scroll while dragging above/below list boundaries
    LaunchedEffect(draggingTrackId) {
        val activeId = draggingTrackId ?: return@LaunchedEffect
        while (isActive && draggingTrackId == activeId) {
            withFrameMillis {
                // Frame pacing only; actual scroll runs immediately after
            }
            val layoutInfo = listState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeId } ?: continue
            val viewportStart = layoutInfo.viewportStartOffset.toFloat()
            val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
            val visualTop = itemInfo.offset + draggingOffsetY
            val visualBottom = visualTop + itemInfo.size

            val scrollDelta = when {
                visualTop < viewportStart + edgeZonePx && listState.canScrollBackward -> {
                    val depth = ((viewportStart + edgeZonePx - visualTop) / edgeZonePx).coerceIn(0f, 1.6f)
                    -(minScrollPxPerFrame + depth * (maxScrollPxPerFrame - minScrollPxPerFrame))
                }
                visualBottom > viewportEnd - edgeZonePx && listState.canScrollForward -> {
                    val depth = ((visualBottom - (viewportEnd - edgeZonePx)) / edgeZonePx).coerceIn(0f, 1.6f)
                    minScrollPxPerFrame + depth * (maxScrollPxPerFrame - minScrollPxPerFrame)
                }
                else -> 0f
            }

            if (scrollDelta != 0f) {
                val consumed = listState.scrollBy(scrollDelta)
                if (consumed != 0f) {
                    draggingOffsetY += consumed
                    trySwapDraggedItem()
                }
            }
        }
    }

    // Mutually exclusive secondary dialog (never stacks on top of the Queue overlay)
    if (showSavePlaylistDialog) {
        LiquidGlassAlertDialog(
            onDismissRequest = { showSavePlaylistDialog = false },
            accentColor = palette.primaryColor,
            fallbackContainerColor = Color(0xFF1A1D26),
            title = {
                Text(
                    text = "Save Queue as Playlist",
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppFontFamily,
                    color = Color.White
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Save all ${localQueue.size} tracks in their current order.",
                        fontSize = 13.5.sp,
                        fontFamily = AppFontFamily,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    OutlinedTextField(
                        value = playlistNameInput,
                        onValueChange = { playlistNameInput = it },
                        label = { Text("Playlist Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primaryColor,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = palette.primaryColor,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("queue_playlist_name_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = playlistNameInput.trim()
                        if (trimmed.isNotEmpty() && localQueue.isNotEmpty()) {
                            onSaveQueueAsPlaylist?.invoke(trimmed, localQueue.map { it.id })
                            Toast.makeText(
                                context,
                                "Saved \"$trimmed\" (${localQueue.size} tracks)",
                                Toast.LENGTH_SHORT
                            ).show()
                            showSavePlaylistDialog = false
                        }
                    },
                    enabled = playlistNameInput.isNotBlank(),
                    modifier = Modifier.testTag("queue_save_playlist_confirm")
                ) {
                    Text(
                        "Save",
                        fontWeight = FontWeight.Bold,
                        color = if (playlistNameInput.isNotBlank()) palette.primaryColor else Color.White.copy(alpha = 0.4f)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePlaylistDialog = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.8f))
                }
            }
        )
        return
    }

    LiquidGlassModalOverlay(
        onDismissRequest = onClose,
        anchor = LiquidGlassMorphAnchor.Bottom,
        cornerRadius = 28.dp,
        tintColor = darkBase,
        accentColor = palette.primaryColor,
        fallbackBrush = bgGradient,
        enableSwipeDismiss = draggingTrackId == null,
        scrimAlpha = 0.44f,
        cardModifier = Modifier
            .fillMaxWidth(0.96f)
            .widthIn(max = 520.dp)
            .fillMaxHeight(0.76f)
            .padding(bottom = 4.dp)
    ) { requestDismiss ->
        val c = LocalLiquidGlassPopupContrast.current
        val resolvedAccent = c.readableAccent(palette.lightAccent)
        val resolvedPrimary = c.readableAccent(palette.primaryColor)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Drag indicator pill
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(c.handleBar)
                        .align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(resolvedPrimary.copy(alpha = 0.18f))
                            .border(0.7.dp, resolvedAccent.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = resolvedAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Playing Queue",
                            fontSize = 18.sp,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = c.primaryText,
                            maxLines = 1
                        )
                        val countWord = if (localQueue.size == 1) "song" else "songs"
                        Text(
                            text = "${localQueue.size} $countWord",
                            fontSize = 12.sp,
                            fontFamily = AppFontFamily,
                            color = c.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (onSaveQueueAsPlaylist != null && localQueue.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                playlistNameInput = "Queue Mix"
                                showSavePlaylistDialog = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("queue_save_playlist_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c.iconButtonBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = "Save queue as playlist",
                                    tint = resolvedAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = requestDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("queue_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(c.iconButtonBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close queue",
                                tint = c.closeIconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 64.dp)
                ) {
                    itemsIndexed(
                        items = localQueue,
                        key = { _, t -> t.id },
                        contentType = { _, _ -> "queue_track" }
                    ) { index, t ->
                        val isCur = t.id == currentTrack.id
                        val isUpNext = currentQueueIdx >= 0 && index == currentQueueIdx + 1
                        val isDragging = draggingTrackId == t.id
                        val canSwipeNext = onMoveQueueTrackToNext != null && !isCur && !isUpNext && localQueue.size > 1 && draggingTrackId == null
                        val canSwipeRemove = onRemoveFromQueue != null && localQueue.size > 1 && draggingTrackId == null

                        QueueTrackRow(
                            track = t,
                            index = index,
                            isCurrent = isCur,
                            isUpNext = isUpNext,
                            isDragging = isDragging,
                            dragOffsetY = if (isDragging) draggingOffsetY else 0f,
                            palette = palette,
                            canSwipeNext = canSwipeNext,
                            canSwipeRemove = canSwipeRemove,
                            onClick = { onPlayTrack(t) },
                            onSwipePlayNext = {
                                val moved = latestOnMoveNext.value?.invoke(t.id) ?: false
                                if (moved) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val mutable = currentQueueRef.value.toMutableList()
                                    val fromIdx = mutable.indexOfFirst { it.id == t.id }
                                    val curIdx = mutable.indexOfFirst { it.id == currentTrack.id }.coerceAtLeast(0)
                                    if (fromIdx >= 0) {
                                        val targetIdx = if (fromIdx < curIdx) curIdx else (curIdx + 1).coerceIn(0, mutable.lastIndex)
                                        val item = mutable.removeAt(fromIdx)
                                        mutable.add(targetIdx, item)
                                        localQueue = mutable
                                    }
                                    Toast.makeText(context, "Playing next: ${t.title}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onSwipeRemove = {
                                val removedPair = latestOnRemove.value?.invoke(t.id)
                                if (removedPair != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    localQueue = currentQueueRef.value.filterNot { it.id == t.id }
                                    recentlyRemoved = removedPair
                                }
                            },
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val liveIdx = currentQueueRef.value.indexOfFirst { it.id == t.id }
                                if (liveIdx >= 0) {
                                    draggingTrackId = t.id
                                    dragStartIndex = liveIdx
                                    dragCurrentIndex = liveIdx
                                    draggingOffsetY = 0f
                                }
                            },
                            onDragDelta = { dragAmountY ->
                                if (draggingTrackId == t.id) {
                                    val layoutInfo = listState.layoutInfo
                                    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == t.id }
                                    draggingOffsetY += dragAmountY
                                    if (itemInfo != null) {
                                        val viewportStart = layoutInfo.viewportStartOffset.toFloat()
                                        val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
                                        // Clamp cleanly at absolute list boundaries so the dragged card stays visible
                                        if (!listState.canScrollBackward && itemInfo.index == 0) {
                                            val minOffset = viewportStart - itemInfo.offset
                                            if (draggingOffsetY < minOffset) draggingOffsetY = minOffset
                                        }
                                        if (!listState.canScrollForward && itemInfo.index == currentQueueRef.value.lastIndex) {
                                            val maxOffset = viewportEnd - (itemInfo.offset + itemInfo.size)
                                            if (draggingOffsetY > maxOffset) draggingOffsetY = maxOffset
                                        }
                                    }
                                    trySwapDraggedItem()
                                }
                            },
                            onDragEnd = {
                                val from = dragStartIndex
                                val to = dragCurrentIndex
                                draggingTrackId = null
                                draggingOffsetY = 0f
                                dragStartIndex = -1
                                dragCurrentIndex = -1
                                if (from >= 0 && to >= 0 && from != to) {
                                    latestOnReorder.value?.invoke(from, to)
                                }
                            },
                            onDragCancel = {
                                draggingTrackId = null
                                draggingOffsetY = 0f
                                dragStartIndex = -1
                                dragCurrentIndex = -1
                                localQueue = queue
                            },
                            modifier = if (isDragging) {
                                Modifier
                            } else {
                                Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // Inline floating Undo pill after swipe-to-remove
            AnimatedVisibility(
                visible = recentlyRemoved != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                val removed = recentlyRemoved
                if (removed != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF1E222E).copy(alpha = 0.94f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Removed \"${removed.second.title}\"",
                            fontSize = 13.sp,
                            fontFamily = AppFontFamily,
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (onRestoreQueueTrack != null) {
                            TextButton(
                                onClick = {
                                    onRestoreQueueTrack(removed.first, removed.second)
                                    val mutable = localQueue.toMutableList()
                                    if (mutable.none { it.id == removed.second.id }) {
                                        mutable.add(removed.first.coerceIn(0, mutable.size), removed.second)
                                        localQueue = mutable
                                    }
                                    recentlyRemoved = null
                                },
                                modifier = Modifier.testTag("queue_undo_remove_button")
                            ) {
                                Text(
                                    text = "Undo",
                                    fontFamily = AppFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.lightAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueTrackRow(
    track: TrackEntity,
    index: Int,
    isCurrent: Boolean,
    isUpNext: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    palette: ExtractedPalette,
    canSwipeNext: Boolean,
    canSwipeRemove: Boolean,
    onClick: () -> Unit,
    onSwipePlayNext: () -> Unit,
    onSwipeRemove: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestSwipeNext = rememberUpdatedState(onSwipePlayNext)
    val latestSwipeRemove = rememberUpdatedState(onSwipeRemove)
    val latestCanNext = rememberUpdatedState(canSwipeNext)
    val latestCanRemove = rememberUpdatedState(canSwipeRemove)

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (latestCanNext.value) {
                        latestSwipeNext.value()
                    }
                    false // Snap row back cleanly while list animates move
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (latestCanRemove.value) {
                        latestSwipeRemove.value()
                    }
                    false
                }
                SwipeToDismissBoxValue.Settled -> true
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.28f }
    )

    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "queueDragScale"
    )

    val latestOnDragStart = rememberUpdatedState(onDragStart)
    val latestOnDragDelta = rememberUpdatedState(onDragDelta)
    val latestOnDragEnd = rememberUpdatedState(onDragEnd)
    val latestOnDragCancel = rememberUpdatedState(onDragCancel)

    val rowCardContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when {
                        isDragging -> palette.primaryColor.copy(alpha = 0.30f)
                        isCurrent -> palette.primaryColor.copy(alpha = 0.22f)
                        else -> Color.White.copy(alpha = 0.06f)
                    }
                )
                .border(
                    border = BorderStroke(
                        width = if (isDragging) 1.2.dp else 0.6.dp,
                        color = when {
                            isDragging -> palette.lightAccent.copy(alpha = 0.70f)
                            isCurrent -> palette.primaryColor.copy(alpha = 0.48f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
                .testTag("queue_item_$index"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri,
                size = 46.dp,
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                val c = LocalLiquidGlassPopupContrast.current
                val resolvedAccent = c.readableAccent(palette.lightAccent)
                val resolvedPrimary = c.readableAccent(palette.primaryColor)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        fontSize = 14.5.sp,
                        fontFamily = AppFontFamily,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isCurrent) resolvedAccent else c.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isUpNext && !isCurrent) {
                        Text(
                            text = "NEXT",
                            fontSize = 9.5.sp,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = resolvedAccent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(resolvedPrimary.copy(alpha = 0.22f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = track.artist.ifBlank { "Unknown Artist" },
                    fontSize = 12.sp,
                    fontFamily = AppFontFamily,
                    color = c.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isCurrent) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Now playing",
                    tint = LocalLiquidGlassPopupContrast.current.readableAccent(palette.lightAccent),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(track.id) {
                        detectDragGestures(
                            onDragStart = { latestOnDragStart.value() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                latestOnDragDelta.value(dragAmount.y)
                            },
                            onDragEnd = { latestOnDragEnd.value() },
                            onDragCancel = { latestOnDragCancel.value() }
                        )
                    }
                    .testTag("queue_drag_handle_$index"),
                contentAlignment = Alignment.Center
            ) {
                val c = LocalLiquidGlassPopupContrast.current
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Reorder ${track.title}",
                    tint = if (isDragging) c.readableAccent(palette.lightAccent) else c.mutedText,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 12f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = dragScale
                scaleY = dragScale
            }
    ) {
        // Keep SwipeToDismissBox unconditionally mounted so toggling drag state never destroys pointerInput mid-drag
        SwipeToDismissBox(
            state = swipeState,
            enableDismissFromStartToEnd = canSwipeNext,
            enableDismissFromEndToStart = canSwipeRemove,
            backgroundContent = {
                val direction = swipeState.dismissDirection
                val bgColor = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> palette.primaryColor.copy(alpha = 0.34f)
                    SwipeToDismissBoxValue.EndToStart -> Color(0xFFFF453A).copy(alpha = 0.34f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                }
                val alignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .padding(horizontal = 18.dp),
                    contentAlignment = alignment
                ) {
                    if (direction == SwipeToDismissBoxValue.StartToEnd) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Play next",
                                tint = palette.lightAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Play Next",
                                fontSize = 13.sp,
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Remove",
                                fontSize = 13.sp,
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD1CE)
                            )
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove from queue",
                                tint = Color(0xFFFF6B63),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        ) {
            rowCardContent()
        }
    }
}
