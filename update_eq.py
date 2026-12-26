import sys

with open('app/src/main/java/com/example/soundstudio/SoundStudioEqualizer.kt', 'r') as f:
    content = f.read()

t1_old_start = '                                    // Interactive Visual Frequency Curve Canvas across all 10 bands'
t1_old_end = '                                    // Acoustic Registers Header Banner'

t1_idx1 = content.find(t1_old_start)
t1_idx2 = content.find(t1_old_end)

if t1_idx1 == -1 or t1_idx2 == -1:
    print('Failed finding target 1')
    sys.exit(1)

new_preview = '''                                    // Interactive Visual Frequency Curve Canvas across all 10 bands with Live Touch & Drag
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .padding(horizontal = 14.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isDarkTheme) Color(0xFF0D0D0E) else Color(0xFFEBEBEF))
                                            .border(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                            .pointerInput(isEqEnabled) {
                                                if (!isEqEnabled) return@pointerInput
                                                detectTapGestures(
                                                    onDoubleTap = { offset ->
                                                        val sideMarginPx = with(density) { 18.dp.toPx() }
                                                        val usableWidth = (size.width - 2f * sideMarginPx).coerceAtLeast(1f)
                                                        val bandIdx = (((offset.x - sideMarginPx) / usableWidth) * 9f).roundToInt().coerceIn(0, 9)
                                                        try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (e: Exception) {}
                                                        viewModel.setEqBandGain(bandIdx, 0f)
                                                        activeCurveBand = null
                                                    },
                                                    onTap = { offset ->
                                                        val sideMarginPx = with(density) { 18.dp.toPx() }
                                                        val vPadPx = with(density) { 16.dp.toPx() }
                                                        val usableWidth = (size.width - 2f * sideMarginPx).coerceAtLeast(1f)
                                                        val usableHeight = (size.height - 2f * vPadPx).coerceAtLeast(1f)
                                                        val bandIdx = (((offset.x - sideMarginPx) / usableWidth) * 9f).roundToInt().coerceIn(0, 9)
                                                        val fraction = (1f - ((offset.y - vPadPx) / usableHeight)).coerceIn(0f, 1f)
                                                        val newGain = ((-12f + fraction * 24f).roundToInt()).toFloat().coerceIn(-12f, 12f)
                                                        try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (e: Exception) {}
                                                        viewModel.setEqBandGain(bandIdx, newGain)
                                                        activeCurveBand = bandIdx
                                                    }
                                                )
                                            }
                                            .pointerInput(isEqEnabled) {
                                                if (!isEqEnabled) return@pointerInput
                                                detectDragGestures(
                                                    onDragStart = { offset ->
                                                        val sideMarginPx = with(density) { 18.dp.toPx() }
                                                        val vPadPx = with(density) { 16.dp.toPx() }
                                                        val usableWidth = (size.width - 2f * sideMarginPx).coerceAtLeast(1f)
                                                        val usableHeight = (size.height - 2f * vPadPx).coerceAtLeast(1f)
                                                        val bandIdx = (((offset.x - sideMarginPx) / usableWidth) * 9f).roundToInt().coerceIn(0, 9)
                                                        activeCurveBand = bandIdx
                                                        val fraction = (1f - ((offset.y - vPadPx) / usableHeight)).coerceIn(0f, 1f)
                                                        val newGain = ((-12f + fraction * 24f).roundToInt()).toFloat().coerceIn(-12f, 12f)
                                                        try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (e: Exception) {}
                                                        viewModel.setEqBandGain(bandIdx, newGain)
                                                    },
                                                    onDrag = { change, _ ->
                                                        change.consume()
                                                        val sideMarginPx = with(density) { 18.dp.toPx() }
                                                        val vPadPx = with(density) { 16.dp.toPx() }
                                                        val usableWidth = (size.width - 2f * sideMarginPx).coerceAtLeast(1f)
                                                        val usableHeight = (size.height - 2f * vPadPx).coerceAtLeast(1f)
                                                        val bandIdx = (((change.position.x - sideMarginPx) / usableWidth) * 9f).roundToInt().coerceIn(0, 9)
                                                        activeCurveBand = bandIdx
                                                        val fraction = (1f - ((change.position.y - vPadPx) / usableHeight)).coerceIn(0f, 1f)
                                                        val newGain = ((-12f + fraction * 24f).roundToInt()).toFloat().coerceIn(-12f, 12f)
                                                        viewModel.setEqBandGain(bandIdx, newGain)
                                                    },
                                                    onDragEnd = { activeCurveBand = null },
                                                    onDragCancel = { activeCurveBand = null }
                                                )
                                            }
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val w = size.width
                                            val h = size.height
                                            val gridColor = if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f)
                                            val centerLineColor = if (isDarkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.16f)
                                            val sideMarginPx = 18.dp.toPx()
                                            val vPadPx = 16.dp.toPx()
                                            val usableWidth = (w - 2f * sideMarginPx).coerceAtLeast(1f)
                                            val usableHeight = (h - 2f * vPadPx).coerceAtLeast(1f)

                                            // Grid Lines: +12dB, +6dB, 0dB, -6dB, -12dB
                                            drawLine(gridColor, Offset(0f, vPadPx), Offset(w, vPadPx), 1f)
                                            drawLine(gridColor, Offset(0f, vPadPx + usableHeight * 0.25f), Offset(w, vPadPx + usableHeight * 0.25f), 1f)
                                            drawLine(centerLineColor, Offset(0f, vPadPx + usableHeight * 0.5f), Offset(w, vPadPx + usableHeight * 0.5f), 1.5f)
                                            drawLine(gridColor, Offset(0f, vPadPx + usableHeight * 0.75f), Offset(w, vPadPx + usableHeight * 0.75f), 1f)
                                            drawLine(gridColor, Offset(0f, vPadPx + usableHeight), Offset(w, vPadPx + usableHeight), 1f)

                                            // 10 Frequency Node Points
                                            val points = mutableListOf<Offset>()
                                            val bandCount = 10
                                            for (i in 0 until bandCount) {
                                                val x = sideMarginPx + (usableWidth / 9f) * i
                                                val gain = if (isEqEnabled) eqGains[i] else 0f
                                                val fraction = ((gain - (-12f)) / 24f).coerceIn(0f, 1f)
                                                val y = vPadPx + usableHeight * (1f - fraction)
                                                points.add(Offset(x, y))

                                                // Vertical grid guidelines
                                                val isGuideActive = activeCurveBand == i
                                                val vLineColor = if (isGuideActive) SoundStudioRed.copy(alpha = 0.45f) else gridColor
                                                drawLine(vLineColor, Offset(x, 0f), Offset(x, h), if (isGuideActive) 1.5f else 1f)
                                            }

                                            val splinePath = Path()
                                            val fillPath = Path()
                                            if (points.isNotEmpty()) {
                                                splinePath.moveTo(points[0].x, points[0].y)
                                                fillPath.moveTo(points[0].x, h)
                                                fillPath.lineTo(points[0].x, points[0].y)

                                                for (i in 0 until points.size - 1) {
                                                    val p0 = if (i > 0) points[i - 1] else points[i]
                                                    val p1 = points[i]
                                                    val p2 = points[i + 1]
                                                    val p3 = if (i + 2 < points.size) points[i + 2] else p2

                                                    val cp1X = p1.x + (p2.x - p0.x) / 6f
                                                    val cp1Y = p1.y + (p2.y - p0.y) / 6f
                                                    val cp2X = p2.x - (p3.x - p1.x) / 6f
                                                    val cp2Y = p2.y - (p3.y - p1.y) / 6f

                                                    splinePath.cubicTo(cp1X, cp1Y, cp2X, cp2Y, p2.x, p2.y)
                                                    fillPath.cubicTo(cp1X, cp1Y, cp2X, cp2Y, p2.x, p2.y)
                                                }
                                                fillPath.lineTo(points.last().x, h)
                                                fillPath.close()

                                                drawPath(
                                                    fillPath,
                                                    brush = Brush.verticalGradient(
                                                        listOf(
                                                            if (isEqEnabled) SoundStudioRed.copy(alpha = 0.35f) else Color.Gray.copy(alpha = 0.1f),
                                                            Color.Transparent
                                                        )
                                                    )
                                                )

                                                drawPath(
                                                    splinePath,
                                                    color = if (isEqEnabled) SoundStudioRed else Color.Gray,
                                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                                )

                                                // Node dots
                                                points.forEachIndexed { i, pt ->
                                                    val isSelected = activeCurveBand == i
                                                    if (isSelected) {
                                                        drawCircle(
                                                            color = SoundStudioRed.copy(alpha = 0.25f),
                                                            radius = 12.dp.toPx(),
                                                            center = pt
                                                        )
                                                        drawCircle(
                                                            color = SoundStudioRed,
                                                            radius = 6.dp.toPx(),
                                                            center = pt
                                                        )
                                                        drawCircle(
                                                            color = Color.White,
                                                            radius = 2.5.dp.toPx(),
                                                            center = pt
                                                        )
                                                    } else {
                                                        drawCircle(
                                                            color = if (isEqEnabled) SoundStudioRed else Color.Gray,
                                                            radius = 3.8.dp.toPx(),
                                                            center = pt
                                                        )
                                                        drawCircle(
                                                            color = Color.White,
                                                            radius = 1.8.dp.toPx(),
                                                            center = pt
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Top status readout inside preview window
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .align(Alignment.TopCenter)
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "±12dB Live Parametric Curve",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isDarkTheme) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.4f)
                                            )

                                            if (activeCurveBand != null && isEqEnabled) {
                                                val curBand = JET_AUDIO_PARAMETRIC_BANDS[activeCurveBand!!]
                                                val curGain = eqGains[activeCurveBand!!]
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(SoundStudioRed)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "${curBand.frequencyLabel} : ${if (curGain > 0) "+" else ""}${curGain.toInt()} dB",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = "Drag curve to shape • Double-tap node to reset",
                                                    fontSize = 9.sp,
                                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.35f)
                                                )
                                            }
                                        }

                                        // Frequency scale numbers along the bottom of the preview grid
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .align(Alignment.BottomCenter)
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            val freqMarks = listOf("60", "100", "240", "500", "1k", "1.8k", "3.4k", "5.7k", "9k", "13k")
                                            freqMarks.forEachIndexed { idx, mark ->
                                                val isCur = activeCurveBand == idx
                                                Text(
                                                    text = mark,
                                                    fontSize = 8.sp,
                                                    fontWeight = if (isCur) FontWeight.ExtraBold else FontWeight.Normal,
                                                    color = if (isCur) SoundStudioRed else if (isDarkTheme) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.4f)
                                                )
                                            }
                                        }
                                    }

'''

content = content[:t1_idx1] + new_preview + content[t1_idx2:]

# Target 2: 10 Vertical Faders Rack
t2_old_start = '                                    // 10 Vertical Faders Rack (JetAudio 10-Band Parametric Equalizer)'
t2_old_end = '                                    // JetAudio Preamp & Filter Bandwidth (Q-Factor) Sliders'

t2_idx1 = content.find(t2_old_start)
t2_idx2 = content.find(t2_old_end)

if t2_idx1 == -1 or t2_idx2 == -1:
    print('Failed finding target 2')
    sys.exit(1)

new_faders = '''                                    // 10 Vertical Faders Rack (JetAudio 10-Band Parametric Equalizer)
                                    // Spacing between bands is normal, fixed, and equal with HZ labels removed beneath faders
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(235.dp)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        JET_AUDIO_PARAMETRIC_BANDS.forEach { band ->
                                            val i = band.index
                                            val gain = eqGains[i]
                                            val isBandHighlighted = activeCurveBand == i

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .padding(horizontal = 2.dp)
                                            ) {
                                                // Register Tag
                                                Text(
                                                    text = band.shortRangeTag,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isBandHighlighted) SoundStudioRed else if (isEqEnabled) SoundStudioRed.copy(alpha = 0.8f) else Color.Gray.copy(alpha = 0.5f)
                                                )

                                                // dB readout (Tap to reset this band to 0dB!)
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isBandHighlighted) SoundStudioRed.copy(alpha = 0.2f) else Color.Transparent)
                                                        .clickable(enabled = isEqEnabled) {
                                                            viewModel.setEqBandGain(i, 0f)
                                                        }
                                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = if (isEqEnabled) "${if (gain > 0) "+" else ""}${gain.toInt()}dB" else "0dB",
                                                        fontSize = 10.sp,
                                                        fontWeight = if (gain != 0f && isEqEnabled) FontWeight.ExtraBold else FontWeight.Medium,
                                                        color = if (isBandHighlighted) SoundStudioRed else if (isEqEnabled) {
                                                            if (gain != 0f) SoundStudioRed else Color.White.copy(alpha = 0.75f)
                                                        } else Color.Gray
                                                    )
                                                }

                                                // Vertical Fader with Double Tap to 0dB
                                                SoundStudioVerticalFader(
                                                    value = gain,
                                                    onValueChange = { viewModel.setEqBandGain(i, it) },
                                                    valueRange = -12f..12f,
                                                    enabled = isEqEnabled,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth()
                                                )
                                            }
                                        }
                                    }

'''

content = content[:t2_idx1] + new_faders + content[t2_idx2:]

with open('app/src/main/java/com/example/soundstudio/SoundStudioEqualizer.kt', 'w') as f:
    f.write(content)

print('Updated successfully!')
