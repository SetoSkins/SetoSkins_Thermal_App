package com.setoskins.thermal.ui.component

import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.setoskins.thermal.data.ModuleDetector
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun parseTimeSeconds(time: String): Long = ModuleDetector.fastParseTimeSeconds(time)

fun DrawScope.drawLogPathZone(values: List<Float>, sp: Float, zoneH: Float, baseY: Float, color: Color, path: Path = Path()) {
    path.reset()
    values.forEachIndexed { i, v ->
        val x = i * sp; val y = baseY + zoneH - (v * zoneH)
        if (i == 0) path.moveTo(x, y)
        else { val px = (i - 1) * sp; val py = baseY + zoneH - (values[i - 1] * zoneH); path.cubicTo((px + x) / 2, py, (px + x) / 2, y, x, y) }
    }
    drawPath(path = path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.drawLogFillZone(values: List<Float>, sp: Float, zoneH: Float, baseY: Float, color: Color, path: Path = Path()) {
    path.reset()
    values.forEachIndexed { i, v ->
        val x = i * sp; val y = baseY + zoneH - (v * zoneH)
        if (i == 0) path.moveTo(x, y)
        else { val px = (i - 1) * sp; val py = baseY + zoneH - (values[i - 1] * zoneH); path.cubicTo((px + x) / 2, py, (px + x) / 2, y, x, y) }
    }
    val lastX = (values.size - 1) * sp
    path.lineTo(lastX, baseY + zoneH)
    path.lineTo(0f, baseY + zoneH)
    path.close()
    drawPath(path = path, color = color)
}

private data class ChartData(
    val timeSeconds: List<Long>,
    val wattNorm: List<Float>,
    val levelNorm: List<Float>,
    val tempNorm: List<Float>
)

@Composable
private fun rememberChartData(points: List<ModuleDetector.LogDataPoint>, maxWatt: Float, maxTemp: Float, minTemp: Float): ChartData = remember(points, maxWatt, maxTemp, minTemp) {
    val timeSeconds = points.map { if (it.timeSeconds != 0L) it.timeSeconds else parseTimeSeconds(it.time) }
    val wattNorm = points.map { (it.watt / maxWatt).coerceIn(0f, 1f) }
    val levelNorm = points.map { it.level / 100f }
    val tempNorm = points.map { ((it.temp - minTemp) / (maxTemp - minTemp)).coerceIn(0f, 1f) }
    ChartData(timeSeconds = timeSeconds, wattNorm = wattNorm, levelNorm = levelNorm, tempNorm = tempNorm)
}

private fun formatDuration(minutes: Long): String {
    if (minutes < 60) return "${minutes}m"
    val h = minutes / 60
    val m = minutes % 60
    return if (m == 0L) "${h}h" else "${h}h${m}m"
}

@Composable
fun LogLineChart(points: List<ModuleDetector.LogDataPoint>, isZh: Boolean, showWatt: Boolean, showLevel: Boolean, showTemp: Boolean, isCharging: Boolean = false, singleCurveMode: String? = null, showSegmentControl: Boolean = false, onSingleCurveModeChange: (String?) -> Unit = {}) {
    val wattColor = ColorWatt
    val levelColor = ColorLevel
    val tempColor = ColorTemp
    val primaryColor = MiuixTheme.colorScheme.primary
    val gridLineColor = MiuixTheme.colorScheme.onSurfaceSecondary.copy(alpha = 0.15f)
    val yAxisTextColor = MiuixTheme.colorScheme.onSurfaceSecondary
    val yAxisWidth = 32.dp
    val yAxisLeftPadding = 8.dp

    val maxWattPoint = remember(points) { points.maxOfOrNull { it.watt } ?: 0f }
    val maxWatt = remember(singleCurveMode, maxWattPoint) { if (singleCurveMode != null) 100f else maxOf(60f, kotlin.math.ceil(maxWattPoint / 20f).toInt() * 20f) }
    val maxTempPoint = remember(points) { points.maxOfOrNull { it.temp } ?: 0f }
    val minTemp = if (singleCurveMode == "temp") 20f else 0f
    val maxTemp = remember(singleCurveMode, maxTempPoint) {
        if (singleCurveMode == "temp") {
            val n = maxOf(2, kotlin.math.ceil((maxTempPoint - 20f) / 20f).toInt())
            20f + n * 20f
        } else 100f
    }

    val chartData = rememberChartData(points, maxWatt, maxTemp, minTemp)

    val curvePath = remember { Path() }
    val fillPath = remember { Path() }
    val wattLabels = remember(points) { points.map { "%.1fW".format(it.watt) } }
    val tempLabels = remember(points) { points.map { "${it.temp.toInt()}°" } }
    val levelLabels = remember(points) { points.map { "${it.level.toInt()}%" } }

    var touchIndex by remember { mutableStateOf(-1) }
    val animatedTouchIndex = remember { Animatable(-1f) }
    val animatedAlpha = remember { Animatable(0f) }
    LaunchedEffect(touchIndex) {
        if (touchIndex == -1) {
            animatedAlpha.animateTo(0f, animationSpec = tween(150))
            animatedTouchIndex.snapTo(-1f)
        } else {
            val wasHidden = animatedTouchIndex.value < 0f
            if (wasHidden) {
                animatedTouchIndex.snapTo(0f)
                animatedAlpha.animateTo(1f, animationSpec = tween(200))
                animatedTouchIndex.animateTo(
                    targetValue = touchIndex.toFloat(),
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                )
            } else {
                animatedTouchIndex.snapTo(touchIndex.toFloat())
                animatedAlpha.snapTo(1f)
            }
        }
    }

    val baseTimeSeconds = chartData.timeSeconds.firstOrNull() ?: 0L
    val endTimeSeconds = chartData.timeSeconds.lastOrNull() ?: 0L
    val totalDurationMinutes = ((endTimeSeconds - baseTimeSeconds) / 60).coerceAtLeast(0L)
    val markerStepMinutes = if (totalDurationMinutes <= 30L) 5L else 10L
    val averageWatt = remember(points) { points.map { it.watt }.average().toFloat() }
    val averageTemp = remember(points) { points.map { it.temp }.average().toFloat() }
    val minLevel = remember(points) { points.minOfOrNull { it.level.toInt() } ?: 0 }
    val maxLevel = remember(points) { points.maxOfOrNull { it.level.toInt() } ?: 0 }
    val isTouching = touchIndex in points.indices

    val markerData = remember(points, chartData.timeSeconds, baseTimeSeconds, isCharging, markerStepMinutes) {
        val data = mutableListOf<Pair<Int, String>>()
        if (points.isEmpty()) return@remember data
        val timeSeconds = chartData.timeSeconds
        val charge80Index = points.indexOfFirst { it.level >= 80f }
        if (charge80Index == -1) {
            var lastM = -1L
            val lastIdx = points.lastIndex
            var lastIdxAdded = false
            points.indices.forEach { index ->
                val m = (timeSeconds[index] - baseTimeSeconds) / 60
                if (lastM == -1L || m - lastM >= markerStepMinutes) {
                    data.add(index to formatDuration(m))
                    lastM = m
                    if (index == lastIdx) lastIdxAdded = true
                }
            }

            if (!lastIdxAdded) {
                val m = (timeSeconds[lastIdx] - baseTimeSeconds) / 60
                val lastMark = data.lastOrNull()

                if (lastMark != null && m - lastM < 5) {
                    data[data.lastIndex] = lastIdx to formatDuration(m)
                } else {
                    data.add(lastIdx to formatDuration(m))
                }
            }
        } else {
            var lastM = -1L

            points.indices.forEach { index ->
                if (index < charge80Index) {
                    val m = (timeSeconds[index] - baseTimeSeconds) / 60
                    if (lastM == -1L || m - lastM >= markerStepMinutes) {
                        data.add(index to formatDuration(m))
                        lastM = m
                    }
                }
            }

            val m80 = (timeSeconds[charge80Index] - baseTimeSeconds) / 60
            if (data.isNotEmpty()) {
                val lastMarkM = (timeSeconds[data.last().first] - baseTimeSeconds) / 60
                if (m80 - lastMarkM < 5) {
                    data[data.lastIndex] = charge80Index to formatDuration(m80)
                } else {
                    data.add(charge80Index to formatDuration(m80))
                }
            } else {
                data.add(charge80Index to formatDuration(m80))
            }
            val lastIdx = points.lastIndex
            val fullIdx = points.indexOfLast { it.level >= 100f }
            val hasFull = fullIdx > charge80Index

            if (hasFull) {
                val m = (timeSeconds[fullIdx] - baseTimeSeconds) / 60
                data.add(fullIdx to formatDuration(m))
            }

            if (data.none { it.first == lastIdx }) {
                val m = (timeSeconds[lastIdx] - baseTimeSeconds) / 60
                val lastMark = data.lastOrNull()
                if (lastMark != null) {
                    val isLastFull = hasFull && lastMark.first == fullIdx
                    if (!isLastFull) {
                        val lastMarkM = (timeSeconds[lastMark.first] - baseTimeSeconds) / 60
                        if (m - lastMarkM < 5) {
                            data[data.lastIndex] = lastIdx to formatDuration(m)
                        } else {
                            data.add(lastIdx to formatDuration(m))
                        }
                    } else {
                        data.add(lastIdx to formatDuration(m))
                    }
                } else {
                    data.add(lastIdx to formatDuration(m))
                }
            }
        }
        data
    }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        run {
            val animatedIndexValue = animatedTouchIndex.value
            val isAnimatingTouch = animatedIndexValue >= 0f
            val activeIndex = if (isAnimatingTouch) animatedIndexValue.toInt().coerceIn(points.indices) else points.lastIndex
            val durationValue = if (isAnimatingTouch) {
                formatDuration(((chartData.timeSeconds[activeIndex] - baseTimeSeconds) / 60).coerceAtLeast(0L))
            } else {
                formatDuration(totalDurationMinutes)
            }
            val wattValue = if (isAnimatingTouch) "%.1f W".format(points[activeIndex].watt) else "%.1f W".format(averageWatt)
            val levelValue = "${minLevel}%→${maxLevel}%"
            val tempValue = if (isAnimatingTouch) "${points[activeIndex].temp.toInt()}°C" else "${averageTemp.toInt()}°C"
            val shouldCollapse = isTouching || isCharging || singleCurveMode != null
            val isSingleCurveMode = singleCurveMode != null
            val outerDurationWeight by animateFloatAsState(
                targetValue = if (isSingleCurveMode && !isTouching) 3f else 1f,
                animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
                label = "outer_duration_weight"
            )
            val centerSpacerWeight by animateFloatAsState(
                targetValue = if (isTouching && singleCurveMode != null) 1.5f else 0f,
                animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
                label = "center_spacer_weight"
            )
            val rightWeight by animateFloatAsState(
                targetValue = if (isTouching && singleCurveMode != null) 1.5f else 3f,
                animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
                label = "right_weight"
            )
            val summaryTransition = updateTransition(targetState = shouldCollapse, label = "log_summary_transition")
            val wattWeight by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)) },
                label = "watt_weight"
            ) { state -> if (state && singleCurveMode == "watt" && !isTouching) 1f else if (state && singleCurveMode != null) 0.001f else 0.9f }
            val wattAlpha by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 320, easing = FastOutSlowInEasing) },
                label = "watt_alpha"
            ) { state -> if (state && singleCurveMode == "watt" && !isTouching) 1f else if (state && singleCurveMode != null) 0f else 1f }
            val wattScale by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)) },
                label = "watt_scale"
            ) { state -> if (state && singleCurveMode == "watt" && !isTouching) 1f else if (state && singleCurveMode != null) 0.82f else 1f }
            val levelWeight by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)) },
                label = "level_weight"
            ) { state -> if (state && singleCurveMode == "level" && !isTouching) 1f else if (state && singleCurveMode != null) 0.001f else 1.2f }
            val levelAlpha by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 320, easing = FastOutSlowInEasing) },
                label = "level_alpha"
            ) { state -> if (state && singleCurveMode == "level" && !isTouching) 1f else if (state && singleCurveMode != null) 0f else 1f }
            val levelScale by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)) },
                label = "level_scale"
            ) { state -> if (state && singleCurveMode == "level" && !isTouching) 1f else if (state && singleCurveMode != null) 0.82f else 1f }
            val tempWeight by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)) },
                label = "temp_weight"
            ) { state -> if (state && singleCurveMode == "temp" && !isTouching) 1f else if (state && singleCurveMode != null) 0.001f else 0.9f }
            val tempAlpha by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 320, easing = FastOutSlowInEasing) },
                label = "temp_alpha"
            ) { state -> if (state && singleCurveMode == "temp" && !isTouching) 1f else if (state && singleCurveMode != null) 0f else 1f }
            val tempScale by summaryTransition.animateFloat(
                transitionSpec = { tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)) },
                label = "temp_scale"
            ) { state -> if (state && singleCurveMode == "temp" && !isTouching) 1f else if (state && singleCurveMode != null) 0.82f else 1f }
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 8.dp), colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                Column {
                    if (showSegmentControl) {
                        SingleCurveSegmentControl(
                            singleCurveMode = singleCurveMode,
                            onModeChange = onSingleCurveModeChange,
                            isZh = isZh,
                            useMonet = true,
                            modifier = Modifier
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (centerSpacerWeight > 0.01f) {
                        Spacer(modifier = Modifier.weight(centerSpacerWeight))
                    }
                    Box(modifier = Modifier.weight(outerDurationWeight), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(durationValue, fontSize = 14.sp, color = primaryColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                            Text(if (isZh) "时长" else "Duration", fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary, textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                    Row(modifier = Modifier.weight(rightWeight), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(wattWeight).graphicsLayer { alpha = wattAlpha; scaleX = wattScale; scaleY = wattScale }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(wattValue, fontSize = 14.sp, color = wattColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                            Text(if (isZh) "平均功率" else "Avg power", fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary, textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                    Box(modifier = Modifier.weight(levelWeight).graphicsLayer { alpha = levelAlpha; scaleX = levelScale; scaleY = levelScale }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(levelValue, fontSize = 14.sp, color = levelColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                            Text(if (isZh) "电量" else "Battery", fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary, textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                    Box(modifier = Modifier.weight(tempWeight).graphicsLayer { alpha = tempAlpha; scaleX = tempScale; scaleY = tempScale }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(tempValue, fontSize = 14.sp, color = tempColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                            Text(if (isZh) "平均温度" else "Avg Temp", fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary, textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                    }
                }
                }
            }
        }

        val wattExpansion by animateFloatAsState(
            targetValue = if (singleCurveMode == "watt") 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
            label = "watt_expansion"
        )
        val levelExpansion by animateFloatAsState(
            targetValue = if (singleCurveMode == "level") 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
            label = "level_expansion"
        )
        val tempExpansion by animateFloatAsState(
            targetValue = if (singleCurveMode == "temp") 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
            label = "temp_expansion"
        )
        val wattCurveAlpha by animateFloatAsState(
            targetValue = if (singleCurveMode == null || singleCurveMode == "watt") 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
            label = "watt_curve_alpha"
        )
        val levelCurveAlpha by animateFloatAsState(
            targetValue = if (singleCurveMode == null || singleCurveMode == "level") 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
            label = "level_curve_alpha"
        )
        val tempCurveAlpha by animateFloatAsState(
            targetValue = if (singleCurveMode == null || singleCurveMode == "temp") 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
            label = "temp_curve_alpha"
        )
        val yAxisAlpha by animateFloatAsState(
            targetValue = if (singleCurveMode != null) 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)),
            label = "yaxis_alpha"
        )

        Row(modifier = Modifier.fillMaxWidth().height(220.dp).padding(start = yAxisLeftPadding, end = 28.dp)) {
            val yAxisPaint = remember { Paint().apply { textSize = 24f; textAlign = Paint.Align.RIGHT } }
            Canvas(modifier = Modifier.width(yAxisWidth).fillMaxSize()) {
                val h = size.height
                val rightEdge = size.width - 8.dp.toPx()
                yAxisPaint.color = yAxisTextColor.copy(alpha = yAxisAlpha).toArgb()
                val (labelMin, labelMax, labelSuffix) = when (singleCurveMode) {
                    "level" -> Triple(0f, 100f, "%")
                    "temp" -> Triple(minTemp, maxTemp, "°C")
                    else -> Triple(0f, 100f, "W")
                }
                for (i in 0..4) {
                    val value = (labelMin + i * (labelMax - labelMin) / 4).toInt()
                    val y = h - (i.toFloat() / 4 * h)
                    drawContext.canvas.nativeCanvas.drawText("${value}$labelSuffix", rightEdge, y + 4.dp.toPx(), yAxisPaint)
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize().pointerInput(points) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        val sp = size.width / (points.size.coerceAtLeast(2) - 1)
                        touchIndex = (offset.x / sp).toInt().coerceIn(points.indices)
                    },
                    onDrag = { change, _ ->
                        val sp = size.width / (points.size.coerceAtLeast(2) - 1)
                        touchIndex = (change.position.x / sp).toInt().coerceIn(points.indices)
                        change.consume()
                    },
                    onDragEnd = { touchIndex = -1 },
                    onDragCancel = { touchIndex = -1 }
                )
            }) {
                val markerPaint = remember { Paint().apply { textSize = 32f; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER } }
                val touchPaint = remember { Paint().apply { textSize = 34f; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.LEFT } }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    if (points.size < 2) return@Canvas
                    val sp = w / (points.size - 1)

                    for (i in 0..4) { drawLine(gridLineColor, Offset(0f, h - (i.toFloat() / 4 * h)), Offset(w, h - (i.toFloat() / 4 * h)), strokeWidth = 0.5.dp.toPx()) }

                    val zoneH = h * 0.25f
                    val gap = h * 0.125f
                    val levelBase = 0f
                    val wattBaseNormal = zoneH + gap
                    val tempBase = 2f * (zoneH + gap)

                    val wattT = wattExpansion
                    val wattBaseY = wattBaseNormal + (0f - wattBaseNormal) * wattT
                    val wattZoneH = zoneH + (h - zoneH) * wattT

                    val levelT = levelExpansion
                    val levelBaseY = levelBase + (0f - levelBase) * levelT
                    val levelZoneH = zoneH + (h - zoneH) * levelT

                    val tempT = tempExpansion
                    val tempBaseY = tempBase + (0f - tempBase) * tempT
                    val tempZoneH = zoneH + (h - zoneH) * tempT

                    if (wattExpansion > 0.001f) {
                        drawLogFillZone(chartData.wattNorm, sp, wattZoneH, wattBaseY, wattColor.copy(alpha = 0.08f * wattExpansion), fillPath)
                    }
                    if (levelExpansion > 0.001f) {
                        drawLogFillZone(chartData.levelNorm, sp, levelZoneH, levelBaseY, levelColor.copy(alpha = 0.08f * levelExpansion), fillPath)
                    }
                    if (tempExpansion > 0.001f) {
                        drawLogFillZone(chartData.tempNorm, sp, tempZoneH, tempBaseY, tempColor.copy(alpha = 0.08f * tempExpansion), fillPath)
                    }

                    if (showWatt) drawLogPathZone(chartData.wattNorm, sp, wattZoneH, wattBaseY, wattColor.copy(alpha = wattCurveAlpha), curvePath)
                    if (showLevel && levelCurveAlpha > 0.001f) {
                        drawLogPathZone(chartData.levelNorm, sp, levelZoneH, levelBaseY, levelColor.copy(alpha = levelCurveAlpha), curvePath)
                    }
                    if (showTemp && tempCurveAlpha > 0.001f) {
                        drawLogPathZone(chartData.tempNorm, sp, tempZoneH, tempBaseY, tempColor.copy(alpha = tempCurveAlpha), curvePath)
                    }

                    val animatedIndex = animatedTouchIndex.value

                    if (singleCurveMode == null) {
                        val firstMarkerIndex = markerData.firstOrNull()?.first ?: -1
                        markerData.forEach { (index, _) ->
                            val x = index * sp
                            drawLine(gridLineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.8.dp.toPx())

                            val isFirstMarker = (index == firstMarkerIndex)

                            val isLabelBelow = totalDurationMinutes > 30L || isFirstMarker

                            if (showWatt) {
                                val y = wattBaseY + (1f - chartData.wattNorm[index]) * wattZoneH
                                val markerAlpha = wattCurveAlpha
                                drawCircle(wattColor.copy(alpha = markerAlpha), radius = 4.5.dp.toPx(), center = Offset(x, y))
                                if (animatedIndex < 0f && markerAlpha > 0.001f) {
                                    markerPaint.color = wattColor.copy(alpha = markerAlpha).toArgb()
                                    val markLabelY = if (isLabelBelow) y + 22.dp.toPx() else y - 10.dp.toPx()
                                    drawContext.canvas.nativeCanvas.drawText(wattLabels[index], x, markLabelY, markerPaint)
                                }
                            }

                            if (showTemp) {
                                val y = tempBaseY + (1f - chartData.tempNorm[index]) * tempZoneH
                                val markerAlpha = tempCurveAlpha
                                drawCircle(tempColor.copy(alpha = markerAlpha), radius = 4.5.dp.toPx(), center = Offset(x, y))
                                if (animatedIndex < 0f && markerAlpha > 0.001f) {
                                    markerPaint.color = tempColor.copy(alpha = markerAlpha).toArgb()
                                    val markLabelY = if (isLabelBelow) y + 22.dp.toPx() else y - 10.dp.toPx()
                                    drawContext.canvas.nativeCanvas.drawText(tempLabels[index], x, markLabelY, markerPaint)
                                }
                            }

                            if (showLevel) {
                                val y = levelBaseY + (1f - chartData.levelNorm[index]) * levelZoneH
                                val markerAlpha = levelCurveAlpha
                                drawCircle(levelColor.copy(alpha = markerAlpha), radius = 4.5.dp.toPx(), center = Offset(x, y))
                                if (animatedIndex < 0f && markerAlpha > 0.001f) {
                                    markerPaint.color = levelColor.copy(alpha = markerAlpha).toArgb()
                                    val markLabelY = if (isLabelBelow) y + 22.dp.toPx() else y - 10.dp.toPx()
                                    drawContext.canvas.nativeCanvas.drawText(levelLabels[index], x, markLabelY, markerPaint)
                                }
                            }
                        }
                    }

                    val alpha = animatedAlpha.value
                    if (animatedIndex >= 0f && animatedIndex <= points.lastIndex) {
                        val x = animatedIndex * sp
                        val idx = animatedIndex.toInt().coerceIn(points.indices)
                        val touchLineColor = when (singleCurveMode) {
                            "watt" -> wattColor
                            "level" -> levelColor
                            "temp" -> tempColor
                            else -> primaryColor
                        }
                        drawLine(touchLineColor.copy(alpha = alpha), Offset(x, 0f), Offset(x, h), strokeWidth = 1.5.dp.toPx())
                        val textOffsetX = 12.dp.toPx()
                        val rightLimit = w - 8.dp.toPx()

                        val touchIsFirst = (idx == (markerData.firstOrNull()?.first ?: 0))
                        val touchLabelBelow = totalDurationMinutes > 30L || touchIsFirst

                        if (showWatt && wattCurveAlpha > 0.001f) {
                            val value = wattLabels[idx]
                            val y = wattBaseY + (1f - chartData.wattNorm[idx]) * wattZoneH
                            val touchAlpha = alpha * wattCurveAlpha
                            drawCircle(wattColor.copy(alpha = touchAlpha), radius = 5.dp.toPx(), center = Offset(x, y))
                            touchPaint.color = wattColor.copy(alpha = touchAlpha).toArgb()
                            val desiredX = x + textOffsetX
                            val textWidth = touchPaint.measureText(value)
                            val tx = if (desiredX + textWidth <= rightLimit) desiredX else (x - textOffsetX - textWidth).coerceAtLeast(8.dp.toPx())
                            val touchLabelY = if (touchLabelBelow) y + 22.dp.toPx() else y - 12.dp.toPx()
                            drawContext.canvas.nativeCanvas.drawText(value, tx, touchLabelY, touchPaint)
                        }

                        if (showTemp && tempCurveAlpha > 0.001f) {
                            val value = tempLabels[idx]
                            val y = tempBaseY + (1f - chartData.tempNorm[idx]) * tempZoneH
                            val touchAlpha = alpha * tempCurveAlpha
                            drawCircle(tempColor.copy(alpha = touchAlpha), radius = 5.dp.toPx(), center = Offset(x, y))
                            touchPaint.color = tempColor.copy(alpha = touchAlpha).toArgb()
                            val desiredX = x + textOffsetX
                            val textWidth = touchPaint.measureText(value)
                            val tx = if (desiredX + textWidth <= rightLimit) desiredX else (x - textOffsetX - textWidth).coerceAtLeast(8.dp.toPx())
                            val touchLabelY = if (touchLabelBelow) y + 22.dp.toPx() else y - 12.dp.toPx()
                            drawContext.canvas.nativeCanvas.drawText(value, tx, touchLabelY, touchPaint)
                        }

                        if (showLevel && levelCurveAlpha > 0.001f) {
                            val value = levelLabels[idx]
                            val y = levelBaseY + (1f - chartData.levelNorm[idx]) * levelZoneH
                            val touchAlpha = alpha * levelCurveAlpha
                            drawCircle(levelColor.copy(alpha = touchAlpha), radius = 5.dp.toPx(), center = Offset(x, y))
                            touchPaint.color = levelColor.copy(alpha = touchAlpha).toArgb()
                            val touchLabelY = if (touchLabelBelow) y + 22.dp.toPx() else y - 12.dp.toPx()
                            val desiredX = x + textOffsetX
                            val textWidth = touchPaint.measureText(value)
                            val tx = if (desiredX + textWidth <= rightLimit) desiredX else (x - textOffsetX - textWidth).coerceAtLeast(8.dp.toPx())
                            drawContext.canvas.nativeCanvas.drawText(value, tx, touchLabelY, touchPaint)
                        }
                    }
                }
            }
        }

        val timeLabelPaint = remember { Paint().apply { textSize = 26f } }
        val timeTextColor = MiuixTheme.colorScheme.onSurfaceSecondary
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisLeftPadding + yAxisWidth, end = 28.dp)
                .height(20.dp)
        ) {
            if (points.size < 2) return@Canvas
            val w = size.width
            val sp = w / (points.size - 1)
            val textY = size.height - 4.dp.toPx()

            timeLabelPaint.textAlign = Paint.Align.LEFT
            timeLabelPaint.color = timeTextColor.toArgb()
            drawContext.canvas.nativeCanvas.drawText("0m", -6.dp.toPx(), textY, timeLabelPaint)

            timeLabelPaint.textAlign = Paint.Align.RIGHT
            drawContext.canvas.nativeCanvas.drawText(formatDuration(totalDurationMinutes), w, textY, timeLabelPaint)

            timeLabelPaint.textAlign = Paint.Align.CENTER
            timeLabelPaint.color = timeTextColor.toArgb()
            val leftThreshold = 24.dp.toPx()
            val rightThreshold = w - 28.dp.toPx()
            val minCenterGap = 28.dp.toPx()
            var lastDrawnX: Float? = null

            markerData.forEach { (index, label) ->
                val x = index * sp
                if (x < leftThreshold || x > rightThreshold) return@forEach
                if (lastDrawnX != null && (x - lastDrawnX) < minCenterGap) return@forEach
                drawContext.canvas.nativeCanvas.drawText(label, x, textY, timeLabelPaint)
                lastDrawnX = x
            }
        }
    }
}

@Composable
fun SingleCurveSegmentControl(
    singleCurveMode: String?,
    onModeChange: (String?) -> Unit,
    isZh: Boolean,
    useMonet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Triple("watt", if (isZh) "功率" else "Power", ColorWatt),
        Triple("level", if (isZh) "电量" else "Battery", ColorLevel),
        Triple("temp", if (isZh) "温度" else "Temp", ColorTemp)
    )
    val monetActive = useMonet || MiuixTheme.isDynamicColor
    if (monetActive) {
        LegacySingleCurveSegmentControl(options, singleCurveMode, onModeChange, modifier)
    } else {
        TabStyleSingleCurveSegmentControl(options, singleCurveMode, onModeChange, modifier)
    }
}

@Composable
private fun LegacySingleCurveSegmentControl(
    options: List<Triple<String, String, Color>>,
    singleCurveMode: String?,
    onModeChange: (String?) -> Unit,
    modifier: Modifier
) {
    val selectedIndex = options.indexOfFirst { it.first == singleCurveMode }
    val hasSelection = selectedIndex >= 0

    val colors = MiuixTheme.colorScheme
    val surfaceColor = colors.surfaceVariant
    val indicatorColor = colors.primary
    val onIndicatorColor = colors.onPrimary
    val textColor = colors.onSurface

    var segmentWidthPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val indicatorAnimatable = remember { Animatable(if (hasSelection) selectedIndex.toFloat() * segmentWidthPx else 0f) }

    LaunchedEffect(if (hasSelection) selectedIndex.toFloat() * segmentWidthPx else 0f) {
        indicatorAnimatable.animateTo(
            targetValue = if (hasSelection) selectedIndex.toFloat() * segmentWidthPx else 0f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        )
    }

    val effectiveIndicatorOffset = indicatorAnimatable.value

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(surfaceColor)
            .onSizeChanged { size -> segmentWidthPx = size.width.toFloat() / 3f }
    ) {
        if (hasSelection) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(effectiveIndicatorOffset.roundToInt(), 0) }
                    .size(
                        width = with(density) { segmentWidthPx.toDp() },
                        height = 32.dp
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(indicatorColor)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().height(32.dp)) {
            options.forEachIndexed { index, (key, label, color) ->
                val isSelected = selectedIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                            onModeChange(if (isSelected) null else key)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            label,
                            fontSize = 13.sp,
                            color = if (isSelected) onIndicatorColor else textColor,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabStyleSingleCurveSegmentControl(
    options: List<Triple<String, String, Color>>,
    singleCurveMode: String?,
    onModeChange: (String?) -> Unit,
    modifier: Modifier
) {
    val selectedIndex = options.indexOfFirst { it.first == singleCurveMode }

    val colors = MiuixTheme.colorScheme
    val cardShape = RoundedCornerShape(10.dp)
    val cardHeight = 36.dp
    val itemSpacing = 8.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight),
        horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, (key, label, dotColor) ->
            val isSelected = selectedIndex == index
            val targetBg = if (isSelected) dotColor.copy(alpha = 0.20f) else colors.surfaceContainer
            val targetTextColor = if (isSelected) dotColor else colors.onSurfaceVariantSummary

            // 选中项渐入动画；取消选中项立即熄灭，避免切换时新旧两项同时显示高亮色
            val bgSpec: AnimationSpec<Color> = if (isSelected) tween(durationMillis = 300, easing = FastOutSlowInEasing) else snap()
            val textSpec: AnimationSpec<Color> = if (isSelected) tween(durationMillis = 300, easing = FastOutSlowInEasing) else snap()
            val animatedBg by animateColorAsState(
                targetValue = targetBg,
                animationSpec = bgSpec,
                label = "card_bg_$key"
            )
            val animatedTextColor by animateColorAsState(
                targetValue = targetTextColor,
                animationSpec = textSpec,
                label = "card_text_$key"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(cardHeight)
                    .clip(cardShape)
                    .background(animatedBg)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                        onModeChange(if (isSelected) null else key)
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = animatedTextColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }
    }
}
