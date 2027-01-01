package io.github.error404e2.hokkaido2027.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.error404e2.hokkaido2027.data.DayEvent
import io.github.error404e2.hokkaido2027.data.FxState
import io.github.error404e2.hokkaido2027.data.ItineraryData
import io.github.error404e2.hokkaido2027.data.TripDay
import io.github.error404e2.hokkaido2027.ui.theme.OkGreen
import io.github.error404e2.hokkaido2027.ui.theme.WarnAmber
import io.github.error404e2.hokkaido2027.util.openMapUrl
import io.github.error404e2.hokkaido2027.viewmodel.MainUiState
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ItineraryScreen(
    state: MainUiState,
    onSelectSection: (String) -> Unit,
    onToggleChecklist: (String) -> Unit,
) {
    val context = LocalContext.current
    val itinerary = state.itinerary
    val openUrl: (String) -> Unit = { url ->
        openMapUrl(context, url)
    }

    val sections = buildList {
        add("overview" to "总览")
        itinerary.days.forEach { d ->
            add(d.id to "D${d.dayNumber} ${d.date.takeLast(5).replace("-", "/")}")
        }
        add("checklist" to "行前清单")
        add("budget" to "预算")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Section pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(sections) { (key, label) ->
                FilterChip(
                    selected = state.selectedDaySection == key,
                    onClick = { onSelectSection(key) },
                    label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { HeroTripBanner(itinerary = itinerary, fx = state.fx) }

            when (state.selectedDaySection) {
                "overview" -> {
                    item { AlertsCard(itinerary.seasonAlerts) }
                    item { FlightsOverviewCard(itinerary) }
                    item { JrTicketsOverviewCard(itinerary) }
                    item { HotelsOverviewCard(itinerary, openUrl) }
                }

                "checklist" -> {
                    item { ChecklistCard(itinerary, state.checkedIds, onToggleChecklist) }
                }

                "budget" -> {
                    item { BudgetCard(itinerary, state.fx) }
                }

                else -> {
                    val day = itinerary.days.find { it.id == state.selectedDaySection }
                    if (day != null) {
                        item { DayHeaderCard(day) }
                        items(day.items) { ev ->
                            DayEventCard(ev, openUrl)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroTripBanner(itinerary: ItineraryData, fx: FxState) {
    val brush = Brush.linearGradient(
        colors = listOf(Color(0xFF0F3460), Color(0xFF1D4ED8))
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(brush)
            .padding(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "❄️ 日本关东 × 北海道 12天11晚",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${itinerary.dateRange} · ${itinerary.travelers}位成人",
                color = Color(0xFFDBEAFE),
                fontSize = 12.sp,
            )
            Text(
                text = "JR 北海道 7 日券：${itinerary.jrPassWindow}",
                color = Color(0xFFBFDBFE),
                fontSize = 11.sp,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val fxLabel = if (fx.isLive) "实时" else "参考"
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "$fxLabel 1 CNY ≈ ${"%.2f".format(fx.cnyToJpy)} JPY",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (fx.source.isNotBlank()) {
                    Text(fx.source, color = Color(0xFFBFDBFE), fontSize = 11.sp)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            TripCountdownBlock()
        }
    }
}

private val PREP_START_MS: Long =
    ZonedDateTime.of(2026, 9, 13, 0, 0, 0, 0, ZoneId.of("Asia/Shanghai")).toInstant().toEpochMilli()
private val DEPART_INSTANT_MS: Long =
    ZonedDateTime.of(2027, 1, 10, 17, 25, 0, 0, ZoneId.of("Asia/Shanghai")).toInstant().toEpochMilli()
private val RETURN_INSTANT_MS: Long =
    ZonedDateTime.of(2027, 1, 21, 15, 30, 0, 0, ZoneId.of("Asia/Shanghai")).toInstant().toEpochMilli()

@Composable
private fun TripCountdownBlock() {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                nowMs < DEPART_INSTANT_MS -> {
                    val diffSec = ((DEPART_INSTANT_MS - nowMs) / 1000L).coerceAtLeast(0L)
                    val days = diffSec / 86400L
                    val hours = (diffSec % 86400L) / 3600L
                    val mins = (diffSec % 3600L) / 60L
                    val secs = diffSec % 60L
                    Text(
                        text = "✈️ 距离出发 · NH966 深圳→羽田（1/10 17:25）",
                        color = Color(0xFFDBEAFE),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CountdownUnitTile(value = days.toString(), unit = "天", modifier = Modifier.weight(1f))
                        CountdownUnitTile(value = "%02d".format(hours), unit = "时", modifier = Modifier.weight(1f))
                        CountdownUnitTile(value = "%02d".format(mins), unit = "分", modifier = Modifier.weight(1f))
                        CountdownUnitTile(value = "%02d".format(secs), unit = "秒", modifier = Modifier.weight(1f))
                    }
                    val rawProgress = (nowMs - PREP_START_MS).toDouble() / (DEPART_INSTANT_MS - PREP_START_MS).toDouble()
                    val waitProgress = rawProgress.coerceIn(0.0, 1.0)
                    val pctText = String.format(Locale.US, "%.2f%%", waitProgress * 100.0)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "📅 9/13 至今等待进度",
                                color = Color(0xFFDBEAFE),
                                fontSize = 11.sp,
                            )
                            Text(
                                text = pctText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { waitProgress.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF38BDF8),
                            trackColor = Color.Black.copy(alpha = 0.28f),
                        )
                    }
                }

                nowMs <= RETURN_INSTANT_MS -> {
                    val todayJst = Instant.ofEpochMilli(nowMs).atZone(ZoneId.of("Asia/Tokyo")).toLocalDate()
                    val dayNum = (ChronoUnit.DAYS.between(LocalDate.of(2027, 1, 10), todayJst).toInt() + 1).coerceIn(1, 12)
                    val remainSec = ((RETURN_INSTANT_MS - nowMs) / 1000L).coerceAtLeast(0L)
                    val rDays = remainSec / 86400L
                    val rHours = (remainSec % 86400L) / 3600L
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "🏔️ 北海道旅途进行中 · 第 $dayNum / 12 天",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "距返程 ${rDays}天${rHours}时",
                            color = Color(0xFFDBEAFE),
                            fontSize = 11.sp,
                        )
                    }
                }

                else -> {
                    Text(
                        text = "✨ 北海道 2027 之旅已圆满结束",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownUnitTile(value: String, unit: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.Black.copy(alpha = 0.22f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = value,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = unit,
                color = Color(0xFFBFDBFE),
                fontSize = 10.sp,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun AlertsCard(alerts: List<String>) {
    if (alerts.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarnAmber, modifier = Modifier.size(18.dp))
                Text("1月冬季假日与季节提示", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            alerts.forEach { line ->
                Text("• $line", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun FlightsOverviewCard(itinerary: ItineraryData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Flight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("航班信息（ANA 全日空 · 3人）", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            itinerary.flights.forEachIndexed { idx, f ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(f.flightNo, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        Text(f.date, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(f.route, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${f.localTime} · ${f.note}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val seatText = f.resolvedSeats()
                    if (seatText.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                "座位 $seatText",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JrTicketsOverviewCard(itinerary: ItineraryData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Train, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("已预订 JR 指定席（4 段）", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            itinerary.jrTickets.forEachIndexed { idx, t ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.route, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(t.day, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${t.train} · ${t.time}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            t.seats,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (itinerary.passHighlight.isNotBlank()) {
                Text(
                    text = itinerary.passHighlight,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun HotelsOverviewCard(itinerary: ItineraryData, openUrl: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Hotel, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("住宿安排（7 家 / 11 晚）", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            itinerary.hotels.forEachIndexed { idx, h ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (h.mapUrl.isNotBlank()) openUrl(h.mapUrl) },
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${h.city} · ${h.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(h.dates, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        Text(h.address, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (h.mapUrl.isNotBlank()) {
                        Icon(
                            Icons.Rounded.Navigation,
                            contentDescription = "导航",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp).size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeaderCard(day: TripDay) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        "DAY ${day.dayNumber}",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(day.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(day.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (day.sunsetBadge.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        day.sunsetBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
            if (day.noteBox.isNotBlank()) {
                Text(
                    day.noteBox,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun DayEventCard(ev: DayEvent, openUrl: (String) -> Unit) {
    if (ev.isSunsetDivider) {
        Surface(
            color = Color(0xFFFEF3C7),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = ev.sunsetText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF92400E),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        ev.time,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                if (ev.mapUrl.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable { openUrl(ev.mapUrl) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                "导航",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
            Text(ev.place, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
            if (ev.transport.isNotBlank()) {
                Text("接驳：${ev.transport}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 17.sp)
            }
            if (ev.cost.isNotBlank()) {
                Text("费用：${ev.cost}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 17.sp)
            }
            if (ev.note.isNotBlank()) {
                Text("备注：${ev.note}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun ChecklistCard(
    itinerary: ItineraryData,
    checkedIds: Set<String>,
    onToggle: (String) -> Unit,
) {
    val total = itinerary.checklistGroups.sumOf { it.items.size }
    val done = itinerary.checklistGroups.sumOf { g -> g.items.count { it.id in checkedIds } }
    val progress = if (total > 0) done.toFloat() / total.toFloat() else 0f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(14.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("行前打包与防踩坑清单", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("$done / $total", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OkGreen)
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = OkGreen,
                )
            }
        }

        itinerary.checklistGroups.forEach { group ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(group.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    group.items.forEachIndexed { idx, item ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val checked = item.id in checkedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(item.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (checked) OkGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp).size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                )
                                if (item.detail.isNotBlank()) {
                                    Text(
                                        text = item.detail,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp,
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

@Composable
private fun BudgetCard(itinerary: ItineraryData, fx: FxState) {
    val rate = fx.cnyToJpy.coerceAtLeast(1.0)
    val minSum = itinerary.budgetItems.sumOf { it.minJpy }
    val maxSum = itinerary.budgetItems.sumOf { it.maxJpy }
    val minCny = (minSum / rate).roundToInt()
    val maxCny = (maxSum / rate).roundToInt()
    val dMinCny = (itinerary.diningMinJpy / rate).roundToInt()
    val dMaxCny = (itinerary.diningMaxJpy / rate).roundToInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("当地交通与活动预算（单人）", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                "汇率：1 CNY ≈ ${"%.2f".format(rate)} JPY · 不含已付机票/住宿/JR 7日券",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            itinerary.budgetItems.forEachIndexed { idx, b ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(b.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${b.date} · ${b.note}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                    }
                    Text(b.amountText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.primary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("活动与当地交通合计", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Column(horizontalAlignment = Alignment.End) {
                    Text("¥%,d – ¥%,d JPY".format(minSum, maxSum), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    Text("约 ¥%,d – ¥%,d CNY/人".format(minCny, maxCny), fontSize = 11.sp, color = OkGreen)
                }
            }
            Text(
                "另计餐饮参考：¥%,d – ¥%,d JPY（约 ¥%,d – ¥%,d CNY/人）".format(
                    itinerary.diningMinJpy, itinerary.diningMaxJpy, dMinCny, dMaxCny
                ),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
