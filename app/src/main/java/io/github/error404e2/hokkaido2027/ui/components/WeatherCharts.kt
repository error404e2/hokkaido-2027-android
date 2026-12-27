package io.github.error404e2.hokkaido2027.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.error404e2.hokkaido2027.data.CityWeather
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

@Composable
fun TemperatureChart(
    dates: List<String>,
    city: CityWeather,
    todayIdx: Int,
    ecmwfEndIdx: Int,
    showExtended: Boolean,
) {
    val endIdx = remember(dates, ecmwfEndIdx, showExtended) {
        if (showExtended) dates.lastIndex else min(ecmwfEndIdx, dates.lastIndex)
    }
    if (dates.isEmpty() || endIdx < 1) {
        Text("暂无气温序列数据", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        return
    }

    var selectedIdx by remember(city.name, endIdx) {
        mutableIntStateOf(todayIdx.coerceIn(0, endIdx))
    }

    val subDates = dates.subList(0, endIdx + 1)
    val tmax = city.tmax.take(endIdx + 1)
    val tmin = city.tmin.take(endIdx + 1)
    val tmean = city.tmean.take(endIdx + 1)
    val p25 = city.tmeanP25.take(endIdx + 1)
    val p75 = city.tmeanP75.take(endIdx + 1)

    val allVals = buildList {
        tmax.forEach { if (it != null) add(it) }
        tmin.forEach { if (it != null) add(it) }
        tmean.forEach { if (it != null) add(it) }
        p25.forEach { if (it != null) add(it) }
        p75.forEach { if (it != null) add(it) }
        add(0.0)
    }
    val rawMin = allVals.minOrNull() ?: -10.0
    val rawMax = allVals.maxOrNull() ?: 5.0
    val yMin = floor((rawMin - 1.5) / 2.0) * 2.0
    val yMax = ceil((rawMax + 1.5) / 2.0) * 2.0
    val yRange = max(4.0, yMax - yMin)

    val selDate = subDates.getOrNull(selectedIdx) ?: ""
    val selMax = tmax.getOrNull(selectedIdx)?.let { "%.1f°C".format(it) } ?: "—"
    val selMean = tmean.getOrNull(selectedIdx)?.let { "%.1f°C".format(it) } ?: "—"
    val selMin = tmin.getOrNull(selectedIdx)?.let { "%.1f°C".format(it) } ?: "—"
    val phaseTag = if (selectedIdx <= todayIdx) "实况" else if (selectedIdx <= ecmwfEndIdx) "预报" else "GEFS推演"

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val maxColor = Color(0xFFEF4444)
    val meanColor = MaterialTheme.colorScheme.primary
    val minColor = Color(0xFF0EA5E9)
    val bandColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Legend + readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${selDate.takeLast(5)} ($phaseTag)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "高 $selMax · 均 $selMean · 低 $selMin",
                fontSize = 11.sp,
                color = labelMuted,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.width(30.dp).height(170.dp).padding(end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text("${yMax.toInt()}°", fontSize = 10.sp, color = labelMuted)
                Text("${((yMax + yMin) / 2.0).toInt()}°", fontSize = 10.sp, color = labelMuted)
                Text("${yMin.toInt()}°", fontSize = 10.sp, color = labelMuted)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(170.dp)
                    .pointerInput(endIdx) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            selectedIdx = (ratio * endIdx).toInt().coerceIn(0, endIdx)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val padY = 8.dp.toPx()
                val innerH = (h - 2f * padY).coerceAtLeast(1f)
                fun xOf(i: Int): Float = if (endIdx <= 0) 0f else (i.toFloat() / endIdx.toFloat()) * w
                fun yOf(v: Double): Float = (h - padY - ((v - yMin) / yRange).toFloat() * innerH).coerceIn(padY, h - padY)

                // Horizontal grid
                listOf(yMax, (yMax + yMin) / 2.0, yMin).forEach { gv ->
                    drawLine(gridColor, Offset(0f, yOf(gv)), Offset(w, yOf(gv)), strokeWidth = 1.dp.toPx())
                }

                // 0C dashed line
                if (0.0 in yMin..yMax) {
                    val y0 = yOf(0.0)
                    drawLine(
                        color = Color(0xFF0284C7).copy(alpha = 0.65f),
                        start = Offset(0f, y0),
                        end = Offset(w, y0),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    )
                }

                // Today divider
                if (todayIdx in 0..endIdx) {
                    val xt = xOf(todayIdx)
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = 0.7f),
                        start = Offset(xt, 0f),
                        end = Offset(xt, h),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                    )
                }

                // Ensemble band
                val bandPts = (0..endIdx).filter { p25.getOrNull(it) != null && p75.getOrNull(it) != null }
                if (bandPts.size >= 2) {
                    val bandPath = Path().apply {
                        moveTo(xOf(bandPts.first()), yOf(p75[bandPts.first()]!!))
                        bandPts.drop(1).forEach { i -> lineTo(xOf(i), yOf(p75[i]!!)) }
                        bandPts.reversed().forEach { i -> lineTo(xOf(i), yOf(p25[i]!!)) }
                        close()
                    }
                    drawPath(bandPath, color = bandColor)
                }

                fun drawSeries(vals: List<Double?>, color: Color, widthDp: Float) {
                    val path = Path()
                    var started = false
                    for (i in 0..endIdx) {
                        val v = vals.getOrNull(i)
                        if (v == null) {
                            started = false
                            continue
                        }
                        val pt = Offset(xOf(i), yOf(v))
                        if (!started) {
                            path.moveTo(pt.x, pt.y)
                            started = true
                        } else {
                            path.lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = widthDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                drawSeries(tmax, maxColor, 1.8f)
                drawSeries(tmin, minColor, 1.8f)
                drawSeries(tmean, meanColor, 2.2f)

                // Selected cursor
                val sx = xOf(selectedIdx)
                drawLine(labelMuted.copy(alpha = 0.5f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 1.dp.toPx())
                tmean.getOrNull(selectedIdx)?.let { mv ->
                    drawCircle(meanColor, radius = 4.dp.toPx(), center = Offset(sx, yOf(mv)))
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        ChartXAxisRow(
            startLabel = subDates.first().takeLast(5),
            todayLabel = "今日 ${dates.getOrNull(todayIdx)?.takeLast(5) ?: ""}",
            endLabel = subDates.last().takeLast(5),
            todayRatio = if (endIdx > 0 && todayIdx in 0..endIdx) todayIdx.toFloat() / endIdx.toFloat() else null,
            labelMuted = labelMuted,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot("最高", maxColor)
            LegendDot("均温", meanColor)
            LegendDot("最低", minColor)
            LegendDot("集合带", meanColor.copy(alpha = 0.4f))
        }
    }
}

@Composable
fun SnowChart(
    dates: List<String>,
    city: CityWeather,
    todayIdx: Int,
    ecmwfEndIdx: Int,
    showExtended: Boolean,
) {
    val endIdx = remember(dates, ecmwfEndIdx, showExtended) {
        if (showExtended) dates.lastIndex else min(ecmwfEndIdx, dates.lastIndex)
    }
    if (dates.isEmpty() || endIdx < 1) {
        Text("暂无积雪序列数据", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        return
    }

    var selectedIdx by remember(city.name, endIdx) {
        mutableIntStateOf(todayIdx.coerceIn(0, endIdx))
    }

    val subDates = dates.subList(0, endIdx + 1)
    val sd = city.sd.take(endIdx + 1)
    val sf = city.sf.take(endIdx + 1)
    val p25 = city.sdP25.take(endIdx + 1)
    val p75 = city.sdP75.take(endIdx + 1)

    val maxSd = max(
        10.0,
        listOfNotNull(
            sd.filterNotNull().maxOrNull(),
            p75.filterNotNull().maxOrNull(),
            sf.filterNotNull().maxOrNull()?.times(1.5),
        ).maxOrNull() ?: 20.0
    )
    val yMax = ceil(maxSd / 10.0) * 10.0

    val selDate = subDates.getOrNull(selectedIdx) ?: ""
    val selSd = sd.getOrNull(selectedIdx)?.let { "%.0f cm".format(it) } ?: "—"
    val selSf = sf.getOrNull(selectedIdx)?.let { "%.1f cm".format(it) } ?: "—"
    val phaseTag = if (selectedIdx <= todayIdx) "实测" else if (selectedIdx <= ecmwfEndIdx) "锚定预报" else "GEFS推演"

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val depthColor = Color(0xFF0284C7)
    val fallColor = Color(0xFF38BDF8).copy(alpha = 0.6f)
    val bandColor = Color(0xFF0284C7).copy(alpha = 0.14f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${selDate.takeLast(5)} ($phaseTag)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "积雪 $selSd · 日降雪 $selSf",
                fontSize = 11.sp,
                color = labelMuted,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.width(30.dp).height(160.dp).padding(end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text("${yMax.toInt()}", fontSize = 10.sp, color = labelMuted)
                Text("${(yMax / 2).toInt()}", fontSize = 10.sp, color = labelMuted)
                Text("0", fontSize = 10.sp, color = labelMuted)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp)
                    .pointerInput(endIdx) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            selectedIdx = (ratio * endIdx).toInt().coerceIn(0, endIdx)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val padY = 8.dp.toPx()
                val innerH = (h - 2f * padY).coerceAtLeast(1f)
                fun xOf(i: Int): Float = if (endIdx <= 0) 0f else (i.toFloat() / endIdx.toFloat()) * w
                fun yOf(v: Double): Float = (h - padY - (v / yMax).toFloat() * innerH).coerceIn(padY, h - padY)

                listOf(yMax, yMax / 2.0, 0.0).forEach { gv ->
                    drawLine(gridColor, Offset(0f, yOf(gv)), Offset(w, yOf(gv)), strokeWidth = 1.dp.toPx())
                }

                // Daily snowfall bars
                val barW = max(2f, (w / (endIdx + 1).toFloat()) * 0.58f)
                val baseLineY = yOf(0.0)
                for (i in 0..endIdx) {
                    val v = sf.getOrNull(i) ?: continue
                    if (v <= 0.0) continue
                    val topY = yOf(v)
                    drawRect(
                        color = fallColor,
                        topLeft = Offset(xOf(i) - barW / 2f, topY),
                        size = Size(barW, (baseLineY - topY).coerceAtLeast(2f)),
                    )
                }

                // Confidence band
                val bandPts = (0..endIdx).filter { p25.getOrNull(it) != null && p75.getOrNull(it) != null }
                if (bandPts.size >= 2) {
                    val bandPath = Path().apply {
                        moveTo(xOf(bandPts.first()), yOf(p75[bandPts.first()]!!))
                        bandPts.drop(1).forEach { i -> lineTo(xOf(i), yOf(p75[i]!!)) }
                        bandPts.reversed().forEach { i -> lineTo(xOf(i), yOf(p25[i]!!)) }
                        close()
                    }
                    drawPath(bandPath, color = bandColor)
                }

                // Today divider
                if (todayIdx in 0..endIdx) {
                    val xt = xOf(todayIdx)
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = 0.7f),
                        start = Offset(xt, 0f),
                        end = Offset(xt, h),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                    )
                }

                // Snow depth line
                val path = Path()
                var started = false
                for (i in 0..endIdx) {
                    val v = sd.getOrNull(i)
                    if (v == null) {
                        started = false
                        continue
                    }
                    val pt = Offset(xOf(i), yOf(v))
                    if (!started) {
                        path.moveTo(pt.x, pt.y)
                        started = true
                    } else {
                        path.lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = path,
                    color = depthColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                val sx = xOf(selectedIdx)
                drawLine(labelMuted.copy(alpha = 0.5f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 1.dp.toPx())
                sd.getOrNull(selectedIdx)?.let { sv ->
                    drawCircle(depthColor, radius = 4.dp.toPx(), center = Offset(sx, yOf(sv)))
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        ChartXAxisRow(
            startLabel = subDates.first().takeLast(5),
            todayLabel = "今日 ${dates.getOrNull(todayIdx)?.takeLast(5) ?: ""}",
            endLabel = subDates.last().takeLast(5),
            todayRatio = if (endIdx > 0 && todayIdx in 0..endIdx) todayIdx.toFloat() / endIdx.toFloat() else null,
            labelMuted = labelMuted,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot("积雪深度(cm)", depthColor)
            LegendDot("日降雪量(cm)", fallColor)
            LegendDot("集合置信带", depthColor.copy(alpha = 0.35f))
        }
    }
}

@Composable
fun PrecipitationChart(
    dates: List<String>,
    city: CityWeather,
    todayIdx: Int,
    ecmwfEndIdx: Int,
    showExtended: Boolean,
) {
    val endIdx = remember(dates, ecmwfEndIdx, showExtended) {
        if (showExtended) dates.lastIndex else min(ecmwfEndIdx, dates.lastIndex)
    }
    if (dates.isEmpty() || endIdx < 1 || city.prcp.isEmpty() || city.prcp.take(endIdx + 1).all { it == null }) {
        Text("暂无降水量序列数据", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        return
    }

    var selectedIdx by remember(city.name, endIdx) {
        mutableIntStateOf(todayIdx.coerceIn(0, endIdx))
    }

    val subDates = dates.subList(0, endIdx + 1)
    val prcp = city.prcp.take(endIdx + 1)
    val cumPrcp = remember(prcp) {
        var acc = 0.0
        var seen = false
        prcp.map { v ->
            if (v != null) {
                acc += max(0.0, v)
                seen = true
                acc
            } else if (seen) {
                acc
            } else {
                null
            }
        }
    }

    val maxDailyRaw = prcp.filterNotNull().maxOrNull() ?: 5.0
    val yMaxDaily = max(5.0, ceil(maxDailyRaw / 5.0) * 5.0)
    val maxCumRaw = cumPrcp.filterNotNull().maxOrNull() ?: 20.0
    val cumStep = if (maxCumRaw <= 50.0) 10.0 else if (maxCumRaw <= 150.0) 25.0 else 50.0
    val yMaxCum = max(10.0, ceil(maxCumRaw / cumStep) * cumStep)

    val selDate = subDates.getOrNull(selectedIdx) ?: ""
    val selPrcp = prcp.getOrNull(selectedIdx)?.let { "%.1f mm".format(it) } ?: "—"
    val selCum = cumPrcp.getOrNull(selectedIdx)?.let { "%.1f mm".format(it) } ?: "—"
    val phaseTag = if (selectedIdx <= todayIdx) "实测" else if (selectedIdx <= ecmwfEndIdx) "预报" else "GEFS推演"

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val dailyColor = Color(0xFF0EA5E9).copy(alpha = 0.65f)
    val cumColor = Color(0xFF2563EB)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${selDate.takeLast(5)} ($phaseTag)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "日降水 $selPrcp · 累计 $selCum",
                fontSize = 11.sp,
                color = labelMuted,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.width(30.dp).height(160.dp).padding(end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text("${yMaxDaily.toInt()}", fontSize = 10.sp, color = labelMuted)
                Text("${(yMaxDaily / 2).toInt()}", fontSize = 10.sp, color = labelMuted)
                Text("0", fontSize = 10.sp, color = labelMuted)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp)
                    .pointerInput(endIdx) {
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            selectedIdx = (ratio * endIdx).toInt().coerceIn(0, endIdx)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val padY = 8.dp.toPx()
                val innerH = (h - 2f * padY).coerceAtLeast(1f)
                fun xOf(i: Int): Float = if (endIdx <= 0) 0f else (i.toFloat() / endIdx.toFloat()) * w
                fun yDaily(v: Double): Float = (h - padY - (v / yMaxDaily).toFloat() * innerH).coerceIn(padY, h - padY)
                fun yCum(v: Double): Float = (h - padY - (v / yMaxCum).toFloat() * innerH).coerceIn(padY, h - padY)

                listOf(1.0, 0.5, 0.0).forEach { frac ->
                    val gy = h - padY - frac.toFloat() * innerH
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
                }

                // Daily precipitation bars
                val barW = max(2f, (w / (endIdx + 1).toFloat()) * 0.58f)
                val baseLineY = yDaily(0.0)
                for (i in 0..endIdx) {
                    val v = prcp.getOrNull(i) ?: continue
                    if (v <= 0.0) continue
                    val topY = yDaily(v)
                    drawRect(
                        color = dailyColor,
                        topLeft = Offset(xOf(i) - barW / 2f, topY),
                        size = Size(barW, (baseLineY - topY).coerceAtLeast(2f)),
                    )
                }

                // Today divider
                if (todayIdx in 0..endIdx) {
                    val xt = xOf(todayIdx)
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = 0.7f),
                        start = Offset(xt, 0f),
                        end = Offset(xt, h),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                    )
                }

                // Cumulative precipitation line
                val path = Path()
                var started = false
                for (i in 0..endIdx) {
                    val v = cumPrcp.getOrNull(i)
                    if (v == null) {
                        started = false
                        continue
                    }
                    val pt = Offset(xOf(i), yCum(v))
                    if (!started) {
                        path.moveTo(pt.x, pt.y)
                        started = true
                    } else {
                        path.lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = path,
                    color = cumColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                val sx = xOf(selectedIdx)
                drawLine(labelMuted.copy(alpha = 0.5f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 1.dp.toPx())
                cumPrcp.getOrNull(selectedIdx)?.let { cv ->
                    drawCircle(cumColor, radius = 4.dp.toPx(), center = Offset(sx, yCum(cv)))
                }
            }
            Column(
                modifier = Modifier.width(34.dp).height(160.dp).padding(start = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start,
            ) {
                Text("${yMaxCum.toInt()}", fontSize = 10.sp, color = cumColor)
                Text("${(yMaxCum / 2).toInt()}", fontSize = 10.sp, color = cumColor)
                Text("0", fontSize = 10.sp, color = cumColor)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        ChartXAxisRow(
            startLabel = subDates.first().takeLast(5),
            todayLabel = "今日 ${dates.getOrNull(todayIdx)?.takeLast(5) ?: ""}",
            endLabel = subDates.last().takeLast(5),
            todayRatio = if (endIdx > 0 && todayIdx in 0..endIdx) todayIdx.toFloat() / endIdx.toFloat() else null,
            labelMuted = labelMuted,
            endPadding = 34.dp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot("日降水量(左轴 mm)", dailyColor)
            LegendDot("累计降水(右轴 mm)", cumColor)
        }
    }
}

@Composable
private fun ChartXAxisRow(
    startLabel: String,
    todayLabel: String,
    endLabel: String,
    todayRatio: Float?,
    labelMuted: Color,
    endPadding: Dp = 0.dp,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(start = 30.dp, end = endPadding),
    ) {
        Text(
            text = startLabel,
            fontSize = 10.sp,
            color = labelMuted,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        if (todayRatio != null) {
            val labelHalfWidth = 28.dp
            val maxLeft = (maxWidth - 102.dp).coerceAtLeast(46.dp)
            val targetX = (maxWidth * todayRatio - labelHalfWidth).coerceIn(46.dp, maxLeft)
            Text(
                text = todayLabel,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD97706),
                maxLines = 1,
                modifier = Modifier.align(Alignment.CenterStart).offset(x = targetX),
            )
        }
        Text(
            text = endLabel,
            fontSize = 10.sp,
            color = labelMuted,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(2.dp)),
        )
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
