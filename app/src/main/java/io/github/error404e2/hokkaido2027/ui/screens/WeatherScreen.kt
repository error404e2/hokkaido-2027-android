package io.github.error404e2.hokkaido2027.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.error404e2.hokkaido2027.data.CityWarningState
import io.github.error404e2.hokkaido2027.data.HOKKAIDO_CITIES
import io.github.error404e2.hokkaido2027.data.JmaP1m
import io.github.error404e2.hokkaido2027.data.OniLatest
import io.github.error404e2.hokkaido2027.data.SunsetCalculator
import io.github.error404e2.hokkaido2027.ui.components.PrecipitationChart
import io.github.error404e2.hokkaido2027.ui.components.SnowChart
import io.github.error404e2.hokkaido2027.ui.components.TemperatureChart
import io.github.error404e2.hokkaido2027.ui.theme.BadRed
import io.github.error404e2.hokkaido2027.ui.theme.OkGreen
import io.github.error404e2.hokkaido2027.ui.theme.WarnAmber
import io.github.error404e2.hokkaido2027.viewmodel.MainUiState

@Composable
fun WeatherScreen(
    state: MainUiState,
    onSelectCity: (String) -> Unit,
) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    val cityMeta = HOKKAIDO_CITIES.find { it.id == state.selectedCityId } ?: HOKKAIDO_CITIES.first()
    val isKanto = cityMeta.id == "tokyo" || cityMeta.id == "enoshima"
    val cityWeather = state.weather?.cities?.get(cityMeta.id)
    val live = state.liveCities[cityMeta.id]
    val sun = remember(cityMeta.id) { SunsetCalculator.calcTodayJst(cityMeta.lat, cityMeta.lon) }
    val wc = SunsetCalculator.calcWindChill(live?.tempC, live?.windMs)
    val (wcLevel, wcAdvice) = SunsetCalculator.chillAdvice(wc)

    // Match user preferences: GEFS extended off by default, Outlook collapsed by default
    var showTempGefs by remember { mutableStateOf(false) }
    var showSnowGefs by remember { mutableStateOf(false) }
    var showPrecipGefs by remember { mutableStateOf(false) }
    var outlookExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // City chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(HOKKAIDO_CITIES) { c ->
                FilterChip(
                    selected = c.id == state.selectedCityId,
                    onClick = { onSelectCity(c.id) },
                    label = { Text(c.label, fontSize = 12.sp) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. JMA single-city warning (follows selected city)
            val cityWarning = state.warnings.find { it.cityId == cityMeta.id }
            item { CityWarningCard(cityName = cityMeta.name, warning = cityWarning, openUrl = openUrl) }

            // 2. Live temp + Wind chill + Sunset
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${cityMeta.label} · 实况与日落蓝调", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("🌅 ${sun.sunsetText} JST", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(
                                label = "当前气温",
                                value = live?.tempC?.let { "%.1f°C".format(it) } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "风速",
                                value = live?.windMs?.let { "%.1f m/s".format(it) } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "风寒体感",
                                value = wc?.let { "%.1f°C".format(it) } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val pillColor = when (wcLevel) {
                                3 -> BadRed
                                2 -> WarnAmber
                                else -> Color(0xFF0284C7)
                            }
                            Surface(color = pillColor.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    wcAdvice,
                                    color = pillColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                            Text("蓝调 ${sun.blueHourRange}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!cityWeather?.altNote.isNullOrBlank()) {
                            Text(
                                "海拔提示：${cityWeather?.altNote}",
                                fontSize = 11.sp,
                                color = WarnAmber,
                            )
                        }
                    }
                }
            }

            // 3. 7-day forecast horizontal row
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${cityMeta.name} 未来 7 天逐日预报", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        val days = live?.daily ?: emptyList()
                        if (days.isEmpty()) {
                            Text("正在加载 7 天预报…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(days) { d ->
                                    val (icon, desc) = SunsetCalculator.wmoLabel(d.weatherCode)
                                    Column(
                                        modifier = Modifier
                                            .width(90.dp)
                                            .heightIn(min = 156.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                    ) {
                                        Text(d.date.takeLast(5).replace("-", "/"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text(icon, fontSize = 20.sp, maxLines = 1)
                                        Text(desc, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        Text(
                                            "${d.tMax?.let { "%.0f°".format(it) } ?: "—"} / ${d.tMin?.let { "%.0f°".format(it) } ?: "—"}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                        Text(
                                            "降水 ${d.precipProb ?: 0}%",
                                            fontSize = 10.sp,
                                            color = Color(0xFF0284C7),
                                            maxLines = 1,
                                        )
                                        if (!isKanto) {
                                            if ((d.snowCm ?: 0.0) > 0.0) {
                                                Text(
                                                    "雪 ${"%.1f".format(d.snowCm)}cm",
                                                    fontSize = 10.sp,
                                                    color = Color(0xFF2563EB),
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                )
                                            } else {
                                                Text(
                                                    "无降雪",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                    maxLines = 1,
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

            // 4. Temperature trend chart
            if (state.weather != null && cityWeather != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("📈 ${cityMeta.name} 气温趋势 (°C)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("轻触图表查看单日数值 · 含 0°C 冰点虚线", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (state.weather.hasGefsExtended) {
                                    FilterChip(
                                        selected = showTempGefs,
                                        onClick = { showTempGefs = !showTempGefs },
                                        label = { Text("16–35天", fontSize = 11.sp, maxLines = 1) },
                                    )
                                }
                            }
                            TemperatureChart(
                                dates = state.weather.dates,
                                city = cityWeather,
                                todayIdx = state.weather.todayIdx,
                                ecmwfEndIdx = state.weather.ecmwfEndIdx,
                                showExtended = showTempGefs,
                            )
                        }
                    }
                }

                // 5. Snow depth & snowfall chart (Hokkaido cities only)
                if (!isKanto) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("❄️ ${cityMeta.name} 积雪与降雪 (cm)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        val anchor = cityWeather.obsAnchorSd?.let { "今日 JMA 实测雪深 ${"%.0f".format(it)} cm" } ?: "Delta 锚定拼接"
                                        Text(anchor, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (state.weather.hasGefsExtended) {
                                        FilterChip(
                                            selected = showSnowGefs,
                                            onClick = { showSnowGefs = !showSnowGefs },
                                            label = { Text("16–35天", fontSize = 11.sp, maxLines = 1) },
                                        )
                                    }
                                }
                                SnowChart(
                                    dates = state.weather.dates,
                                    city = cityWeather,
                                    todayIdx = state.weather.todayIdx,
                                    ecmwfEndIdx = state.weather.ecmwfEndIdx,
                                    showExtended = showSnowGefs,
                                )
                            }
                        }
                    }
                }

                // 5b. Daily & cumulative precipitation chart (Kanto cities only: Tokyo & Enoshima)
                if (isKanto) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("💧 ${cityMeta.name} 降水量趋势 (mm)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        val todayPrcp = cityWeather.prcp.getOrNull(state.weather.todayIdx)
                                            ?.let { "今日 ${"%.1f".format(it)} mm · 柱状日降水 / 折线累计" }
                                            ?: "柱状日降水 / 折线累计"
                                        Text(todayPrcp, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (state.weather.hasGefsExtended) {
                                        FilterChip(
                                            selected = showPrecipGefs,
                                            onClick = { showPrecipGefs = !showPrecipGefs },
                                            label = { Text("16–35天", fontSize = 11.sp, maxLines = 1) },
                                        )
                                    }
                                }
                                PrecipitationChart(
                                    dates = state.weather.dates,
                                    city = cityWeather,
                                    todayIdx = state.weather.todayIdx,
                                    ecmwfEndIdx = state.weather.ecmwfEndIdx,
                                    showExtended = showPrecipGefs,
                                )
                            }
                        }
                    }
                }
            }

            // 6. Default-collapsed JMA P1M + NOAA ONI
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { outlookExpanded = !outlookExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("📊 中长期趋势：JMA 1个月预报与 NOAA ONI", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("点击${if (outlookExpanded) "收起" else "展开"}官方概率展望", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                imageVector = if (outlookExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                            )
                        }
                        AnimatedVisibility(visible = outlookExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                state.weather?.jmaP1m?.let { P1mSection(it) }
                                state.weather?.oniLatest?.let { OniSection(it) }
                                if (state.weather?.jmaP1m == null && state.weather?.oniLatest == null) {
                                    Text("暂无中长期数据", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                val meta = state.weather?.generatedAt?.ifBlank { "—" } ?: "加载中"
                Text(
                    "数据更新：$meta · JMA AMeDAS / ECMWF IFS 9km / Open-Meteo",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CityWarningCard(
    cityName: String,
    warning: CityWarningState?,
    openUrl: (String) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (warning != null) Modifier.clickable { openUrl(warning.officeUrl) } else Modifier),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("⚠️ JMA $cityName 实时气象预警", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (warning != null) {
                    Text(
                        text = "官网详情 ↗",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            when {
                warning == null -> {
                    Text("正在直连日本气象厅防灾接口…", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                warning.level < 0 -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "预警状态待定",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                warning.labels.isEmpty() -> {
                    Surface(
                        color = OkGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "当前无气象预警",
                            color = OkGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                else -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        warning.labels.forEach { label ->
                            val (fgColor, bgColor) = when {
                                label.contains("特别") || label.contains("特別") || warning.level == 3 ->
                                    Color(0xFF9333EA) to Color(0xFF9333EA).copy(alpha = 0.16f)
                                label.contains("警报") || label.contains("警報") ->
                                    BadRed to BadRed.copy(alpha = 0.15f)
                                else ->
                                    WarnAmber to WarnAmber.copy(alpha = 0.15f)
                            }
                            Surface(
                                color = bgColor,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = label,
                                    color = fgColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun P1mSection(p1m: JmaP1m) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "JMA 1个月概率预报（发布：${p1m.publishedAt.ifBlank { "—" }}）",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
        )
        if (p1m.headline.isNotBlank()) {
            Text(p1m.headline.trim(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
        }
        p1m.temperature?.let { ProbBar("气温（日本海侧）", it, listOf("偏低", "平年", "偏高")) }
        p1m.snowSeaJapan?.let { ProbBar("降雪量（日本海侧：札幌/稚内/旭川）", it, listOf("偏少", "平年", "偏多")) }
        p1m.precipPacific?.let { ProbBar("降水量（太平洋侧：JMA 仅发总降水量含雨雪）", it, listOf("偏少", "平年", "偏多")) }
    }
}

@Composable
private fun ProbBar(title: String, probs: List<Int>, labels: List<String>) {
    if (probs.size < 3) return
    val colors = listOf(Color(0xFFF59E0B), Color(0xFF64748B), Color(0xFF0EA5E9))
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(6.dp)),
        ) {
            probs.take(3).forEachIndexed { idx, pct ->
                val w = pct.coerceAtLeast(10).toFloat()
                Box(
                    modifier = Modifier
                        .weight(w)
                        .height(24.dp)
                        .background(colors[idx]),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${labels[idx]} $pct%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OniSection(oni: OniLatest) {
    val label = when {
        oni.anom >= 0.5 -> "厄尔尼诺态势（偏暖）"
        oni.anom <= -0.5 -> "拉尼娜态势（偏冷）"
        else -> "ENSO 中性"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text("NOAA ONI 厄尔尼诺指数（${oni.year} ${oni.season}）", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text("距平 ${"%+.2f".format(oni.anom)}°C · $label", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}
