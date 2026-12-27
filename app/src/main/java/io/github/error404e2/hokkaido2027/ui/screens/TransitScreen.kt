package io.github.error404e2.hokkaido2027.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.error404e2.hokkaido2027.data.AirportFlightItem
import io.github.error404e2.hokkaido2027.data.AirportFlightStats
import io.github.error404e2.hokkaido2027.data.AirportMetar
import io.github.error404e2.hokkaido2027.data.JrLineStatus
import io.github.error404e2.hokkaido2027.data.RopewayStatus
import io.github.error404e2.hokkaido2027.data.SunsetCalculator
import io.github.error404e2.hokkaido2027.ui.theme.BadRed
import io.github.error404e2.hokkaido2027.ui.theme.DivPink
import io.github.error404e2.hokkaido2027.ui.theme.OkGreen
import io.github.error404e2.hokkaido2027.ui.theme.WarnAmber
import io.github.error404e2.hokkaido2027.viewmodel.MainUiState

private data class AirportMetaSpec(val icao: String, val icon: String, val label: String, val url: String)

private val AIRPORT_ORDER = listOf(
    AirportMetaSpec("ZGSZ", "🛫", "深圳宝安机场 (ZGSZ)", "https://www.szairport.com/szairport/cfhb/Departure_Arrival.shtml"),
    AirportMetaSpec("RJTT", "🛫", "羽田机场 (RJTT)", "https://tokyo-haneda.com/en/flight/dms_search.html"),
    AirportMetaSpec("RJCH", "❄️", "函馆机场 (RJCH)", "https://www.airport.ne.jp/"),
    AirportMetaSpec("RJEC", "❄️", "旭川机场 (RJEC)", "https://www.aapb.co.jp/en/"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransitScreen(state: MainUiState) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
    var jrDay by remember { mutableStateOf("today") }
    val metarMap = state.opsWorker?.airports?.associateBy { it.icao } ?: emptyMap()
    val flightMap = state.airportFlights?.airports ?: emptyMap()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🚡 缆车 & 四机场实时状态", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val fltTime = state.airportFlights?.fetchedAt?.takeLast(9) ?: ""
                if (fltTime.isNotBlank()) {
                    Text("统计 $fltTime", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Mt. Hakodate Ropeway card
        item {
            RopewayCard(state.opsWorker?.ropeway, openUrl)
        }

        // 4 Airports with METAR + Delay/Cancel/Divert statistics
        items(AIRPORT_ORDER) { spec ->
            AirportCard(
                spec = spec,
                metar = metarMap[spec.icao],
                flt = flightMap[spec.icao],
                openUrl = openUrl,
            )
        }

        // Quick official links
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickLinkChip("✈️ ANA 国内", "https://www.ana.co.jp/fs/dom/jp/", openUrl)
                QuickLinkChip("🌏 ANA 国际", "https://www.ana.co.jp/fs/int/jp/", openUrl)
                QuickLinkChip("🚌 宗谷巴士", "http://www.soyabus.co.jp/traffic", openUrl)
                QuickLinkChip("🚆 列车位置", "https://www3.jrhokkaido.co.jp/trainlocation/index_sc.html", openUrl)
            }
        }

        item { Spacer(modifier = Modifier.height(4.dp)) }

        // JR Hokkaido Status section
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("🚆 JR 北海道行程线路运行状态", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            val jrhTime = state.jrStatus?.jrhTime ?: ""
                            if (jrhTime.isNotBlank()) {
                                Text(jrhTime, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = jrDay == "today",
                                onClick = { jrDay = "today" },
                                label = { Text("今日", fontSize = 11.sp) },
                            )
                            FilterChip(
                                selected = jrDay == "tomorrow",
                                onClick = { jrDay = "tomorrow" },
                                label = { Text("明日", fontSize = 11.sp) },
                            )
                        }
                    }

                    val block = if (jrDay == "today") state.jrStatus?.today else state.jrStatus?.tomorrow
                    if (block == null) {
                        Text("正在加载 JR 北海道官方状态…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        block.lines.forEachIndexed { idx, line ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            JrLineRow(line, openUrl)
                        }
                        if (block.notices.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            block.notices.forEach { n ->
                                val cleanBody = n.bodyZh
                                    .replace(Regex("<BR\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                                    .replace(Regex("<[^>]+>"), "")
                                    .trim()
                                Surface(
                                    color = if (n.isWeather) BadRed.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = (if (n.isWeather) "❄️ " else "ℹ️ ") + (n.titleSc.ifBlank { n.titleJa }),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (n.isWeather) BadRed else MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (cleanBody.isNotBlank()) {
                                            Text(cleanBody, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
                                        }
                                        if (n.time.isNotBlank()) {
                                            Text(n.time, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun translateRopewayText(raw: String): String {
    if (raw.isBlank()) return ""
    var s = raw.replace(Regex("\\s+"), " ").trim()
    val rules = listOf(
        Regex("(\\d+)\\s*分間隔") to "每 \$1 分钟一班",
        Regex("急遽運転を見合わせる可能性があり(?:ます)?[。.]?") to "有可能临时暂停运营",
        Regex("急遽運転を見合わせる場合があり(?:ます)?[。.]?") to "有可能临时暂停运营",
        Regex("強風のため運転を見合わせる(?:可能性|場合)があり(?:ます)?[。.]?") to "受强风影响，可能暂停运营",
        Regex("悪天候のため運転を見合わせる(?:可能性|場合)があり(?:ます)?[。.]?") to "受恶劣天气影响，可能暂停运营",
        Regex("天候(?:により|のため)運転を見合わせる(?:可能性|場合)があり(?:ます)?[。.]?") to "受天气影响，可能暂停运营",
        Regex("天候(?:により|のため)運休となる(?:可能性|場合)があり(?:ます)?[。.]?") to "受天气影响，可能停运",
        Regex("運転を見合わせる(?:可能性|場合|恐れ|おそれ)があり(?:ます)?[。.]?") to "可能暂停运营",
        Regex("運休となる(?:可能性|場合|恐れ|おそれ)があり(?:ます)?[。.]?") to "可能停运",
        Regex("強風のため運転を見合わせております[。.]?") to "因强风暂停运营",
        Regex("強風のため運転見合わせ") to "因强风暂停运营",
        Regex("悪天候のため運転を見合わせております[。.]?") to "因恶劣天气暂停运营",
        Regex("悪天候のため運転見合わせ") to "因恶劣天气暂停运营",
        Regex("強風のため運休") to "因强风停运",
        Regex("悪天候のため運休") to "因恶劣天气停运",
        Regex("法定整備点検のため運休") to "因法定检修停运",
        Regex("整備点検のため運休") to "因设备检修停运",
        Regex("点検のため運休") to "因检修停运",
        Regex("運転を見合わせております[。.]?") to "暂停运营",
        Regex("運転見合わせ") to "暂停运营",
        Regex("終日運休") to "全天停运",
        Regex("運転休止|運転中止") to "暂停运营",
        Regex("運休") to "停运",
        Regex("通常運転|平常運転") to "正常运行",
        Regex("連続運転") to "连续发车",
        Regex("本日の営業は終了しました[。.]?") to "今日营业已结束",
        Regex("営業時間外") to "非营业时间",
        Regex("営業終了") to "今日营业已结束",
        Regex("空いている") to "空闲",
        Regex("やや混雑") to "略拥挤",
        Regex("大変混雑") to "非常拥挤",
        Regex("混雑") to "拥挤",
    )
    for ((re, rep) in rules) {
        s = re.replace(s, rep)
    }
    return s
        .replace(Regex("\\s*（"), "（")
        .replace(Regex("（\\s+"), "（")
        .replace(Regex("\\s+）"), "）")
        .replace(Regex("\\s+"), " ")
        .trim()
}

private fun translateRopewayTime(raw: String): String {
    if (raw.isBlank()) return ""
    val m = Regex("(\\d{1,2}:\\d{2})\\s*頃").find(raw)
    if (m != null) return "约 ${m.groupValues[1]}"
    return raw.replace("頃", "左右").trim()
}

@Composable
private fun RopewayCard(rw: RopewayStatus?, openUrl: (String) -> Unit) {
    val rawSrc = rw?.rawStatus?.ifBlank { rw.status } ?: ""
    val coreSrc = rawSrc
        .replace(Regex("[（(][^）)]*(?:可能性|場合|恐れ|おそれ|可能|予定)[^）)]*[）)]"), " ")
        .replace(Regex("[^。、（）()]*?(?:可能性|場合|恐れ|おそれ|有可能|可能暂停|可能停运)[^。]*"), " ")
    val isRunning = Regex("\\d+\\s*分間隔|每\\s*\\d+\\s*分钟|通常運転|平常運転|連続運転|正常运行|连续发车").containsMatchIn(coreSrc)
    val isClosed = (rw?.closed == true) || Regex("営業時間外|営業終了|非营业时间|营业已结束").containsMatchIn(coreSrc)
    val isSuspended = (rw?.suspended == true) && !isRunning
    val isCaution = !isSuspended && !isClosed && (
        (rw?.caution == true) ||
            Regex("(?:見合わせ|運休|暂停|停运)[^。]*?(?:可能性|場合|恐れ|おそれ)|有可能临时暂停|可能暂停|可能停运").containsMatchIn(rawSrc)
    )

    val pillColor = when {
        rw == null || !rw.ok -> Color(0xFF64748B)
        isSuspended -> BadRed
        isClosed -> Color(0xFF64748B)
        isCaution -> WarnAmber
        else -> OkGreen
    }
    val pillText = when {
        rw == null || !rw.ok -> "待定"
        isSuspended -> "停运/暂停"
        isClosed -> "非营业时间"
        isCaution -> "正常·预警"
        else -> "正常运行"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().clickable { openUrl("https://334.co.jp/ropeway/") },
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🚡 函馆山缆车", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                StatusPill(pillText, pillColor)
            }
            val mainText = if (rw != null && rw.ok) {
                val statusCn = translateRopewayText(rw.status)
                val crowdCn = translateRopewayText(rw.crowd)
                statusCn + (if (crowdCn.isNotBlank()) " · $crowdCn" else "")
            } else {
                "点击直达函馆山缆车官网查看运行公告"
            }
            Text(mainText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            val subParts = buildList {
                if (!rw?.sunset.isNullOrBlank()) add("日落 ${translateRopewayTime(rw?.sunset ?: "")}")
                if (!rw?.nightview.isNullOrBlank()) add("夜景 ${translateRopewayTime(rw?.nightview ?: "")}")
            }
            Text(
                if (subParts.isNotEmpty()) subParts.joinToString(" · ") else "强风时可能临时停运",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AirportCard(
    spec: AirportMetaSpec,
    metar: AirportMetar?,
    flt: AirportFlightStats?,
    openUrl: (String) -> Unit,
) {
    val cat = metar?.fltCat?.uppercase() ?: ""
    val (badgeText, badgeColor) = when (cat) {
        "VFR" -> (if (metar?.isOpenMeteo == true) "良好" else "VFR 良好") to OkGreen
        "MVFR" -> (if (metar?.isOpenMeteo == true) "边缘" else "MVFR 边缘") to Color(0xFF0EA5E9)
        "IFR" -> (if (metar?.isOpenMeteo == true) "仪表" else "IFR 仪表") to WarnAmber
        "LIFR" -> (if (metar?.isOpenMeteo == true) "低能见度" else "LIFR 低能见度") to BadRed
        else -> "实况待定" to Color(0xFF64748B)
    }

    var expanded by remember(spec.icao) { mutableStateOf(false) }
    var filterMode by remember(spec.icao) { mutableStateOf("all") }
    var dirFilter by remember(spec.icao) { mutableStateOf("ALL") }
    var query by remember(spec.icao) { mutableStateOf("") }
    var showAllRows by remember(spec.icao) { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openUrl(spec.url) },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                ) {
                    Text(
                        "${spec.icon} ${spec.label}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = "打开官网",
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(badgeText, badgeColor)
            }

            if (metar != null) {
                val temp = metar.tempC?.let { "%.1f°C".format(it) } ?: "—"
                val wx = if (metar.isOpenMeteo) metar.wxText else SunsetCalculator.decodeMetarWx(metar.wx)
                val vis = SunsetCalculator.formatVisibility(metar.visibMi)
                val wind = SunsetCalculator.formatWindMs(metar.windKt, metar.gustKt)
                Text("$temp · $wx", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "能见度 $vis · 风 $wind" + (if (metar.localTimeStr.isNotBlank()) " · ${metar.localTimeStr}" else ""),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("气象实况暂不可达（点击查看官网 ↗）", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Flight disruption stats strip
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (flt == null || !flt.ok) {
                MiniTag("✈ 航班统计暂不可用", Color(0xFF64748B))
            } else {
                val dly = flt.delayed ?: 0
                val can = flt.cancelled ?: 0
                val div = flt.diverted
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (dly == 0 && can == 0 && (div == 0 || div == null)) {
                        MiniTag("✈ 延误0 · 取消0${if (div == 0) " · 返航0" else ""}", OkGreen)
                        if (div == null) MiniTag("返航未单列", Color(0xFF64748B))
                    } else {
                        if (div != null) {
                            MiniTag("返航/备降 $div", if (div > 0) DivPink else Color(0xFF64748B))
                        } else {
                            MiniTag("返航 —", Color(0xFF64748B))
                        }
                        MiniTag("取消 $can", if (can > 0) BadRed else Color(0xFF64748B))
                        val dlyLabel = if (flt.delayedToday != null) "延误 $dly (累计 ${flt.delayedToday})" else "延误 $dly"
                        MiniTag(dlyLabel, if (dly > 0) WarnAmber else Color(0xFF64748B))
                    }
                    if (flt.total != null) {
                        MiniTag("当日 ${flt.total} 班", MaterialTheme.colorScheme.primary)
                    }
                    if (flt.stale) {
                        MiniTag("缓存", Color(0xFF64748B))
                    }
                }
                if (flt.routeAlerts.isNotEmpty()) {
                    var severe = false
                    val parts = flt.routeAlerts.mapNotNull { r ->
                        val sub = buildList {
                            if ((r.diverted ?: 0) > 0) { add("返航${r.diverted}"); severe = true }
                            if (r.cancelled > 0) { add("取消${r.cancelled}"); severe = true }
                            if (r.delayed > 0) add("延误${r.delayed}")
                        }
                        if (sub.isEmpty()) null else "${r.label} ${sub.joinToString("/")}"
                    }
                    if (parts.isNotEmpty()) {
                        Text(
                            text = "行程航线：${parts.joinToString(" · ")}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (severe) BadRed else WarnAmber,
                        )
                    }
                }
                if (flt.note.isNotBlank() && div == null) {
                    Text(flt.note, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // Pinned itinerary flights strip
                val allFlights = flt.flights
                val myFlights = allFlights.filter { it.my }
                if (myFlights.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                "★ 我的行程航班",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            myFlights.forEach { mf ->
                                val (stText, stColor) = flightStatusBadge(mf)
                                val arrow = if (mf.dir == "D") "出→" else "进←"
                                val timeStr = if (mf.est.isNotBlank() && mf.est != mf.sched) {
                                    "${mf.sched}→${mf.est}"
                                } else {
                                    mf.sched
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${mf.no} · $arrow${mf.peer}${if (timeStr.isNotBlank()) " · $timeStr" else ""}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                                    )
                                    StatusPill(stText, stColor)
                                }
                            }
                        }
                    }
                }

                // Expandable per-flight board
                if (allFlights.isEmpty()) {
                    Text(
                        "暂无具体航班明细（点右上角刷新获取最新数据）",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val abnCount = allFlights.count { it.status != "normal" }
                    val normCount = allFlights.count { it.status == "normal" }
                    val tripCount = allFlights.count { it.trip }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .clickable { expanded = !expanded },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "✈ 具体航班号（异常 $abnCount · 正常 $normCount）",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "收起" else "展开",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (expanded) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            FilterChip(
                                selected = filterMode == "all",
                                onClick = { filterMode = "all"; showAllRows = false },
                                label = { Text("全部 (${allFlights.size})", fontSize = 11.sp) },
                            )
                            FilterChip(
                                selected = filterMode == "abnormal",
                                onClick = { filterMode = "abnormal"; showAllRows = false },
                                label = { Text("异常 ($abnCount)", fontSize = 11.sp) },
                            )
                            FilterChip(
                                selected = filterMode == "normal",
                                onClick = { filterMode = "normal"; showAllRows = false },
                                label = { Text("正常 ($normCount)", fontSize = 11.sp) },
                            )
                            if (tripCount > 0) {
                                FilterChip(
                                    selected = filterMode == "trip",
                                    onClick = { filterMode = "trip"; showAllRows = false },
                                    label = { Text("行程航线 ($tripCount)", fontSize = 11.sp) },
                                )
                            }
                        }

                        if (allFlights.size > 10) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf("ALL" to "全部", "D" to "出港", "A" to "进港").forEach { (key, label) ->
                                    FilterChip(
                                        selected = dirFilter == key,
                                        onClick = { dirFilter = key; showAllRows = false },
                                        label = { Text(label, fontSize = 11.sp) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it; showAllRows = false },
                                singleLine = true,
                                placeholder = { Text("搜航班号或城市，如 NH559", fontSize = 12.sp) },
                                trailingIcon = {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { query = ""; showAllRows = false }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "清除", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        val q = query.trim().lowercase()
                        val filtered = allFlights.filter { f ->
                            val statusOk = when (filterMode) {
                                "abnormal" -> f.status != "normal"
                                "normal" -> f.status == "normal"
                                "trip" -> f.trip
                                else -> true
                            }
                            val dirOk = dirFilter == "ALL" || f.dir == dirFilter
                            val queryOk = q.isEmpty() ||
                                f.no.lowercase().contains(q) ||
                                f.al.any { it.lowercase().contains(q) } ||
                                f.peer.lowercase().contains(q) ||
                                f.code.lowercase().contains(q) ||
                                f.statusText.lowercase().contains(q)
                            statusOk && dirOk && queryOk
                        }

                        if (filtered.isEmpty()) {
                            Text(
                                "当前筛选条件下无匹配航班",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                        } else {
                            val visibleList = if (showAllRows) filtered else filtered.take(30)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                visibleList.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                    }
                                    FlightItemRow(item)
                                }
                            }
                            if (filtered.size > 30 && !showAllRows) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showAllRows = true },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "展开剩余 ${filtered.size - 30} 班 ▾",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (flt.flightsComplete) {
                                "已收录当日全部 ${allFlights.size} 班（含国内/国际线）"
                            } else {
                                "已收录全部异常航班 + 行程航线 + 近期正常航班（共 ${allFlights.size} 班），全量请点上方官网 ↗"
                            },
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun flightStatusBadge(flight: AirportFlightItem): Pair<String, Color> = when (flight.status) {
    "diverted" -> flight.statusText.ifBlank { "返航/备降" } to DivPink
    "cancelled" -> flight.statusText.ifBlank { "航班取消" } to BadRed
    "delayed" -> flight.statusText.ifBlank { "延误" } to WarnAmber
    else -> flight.statusText.ifBlank { "正常" } to OkGreen
}

@Composable
private fun FlightItemRow(flight: AirportFlightItem) {
    val (stText, stColor) = flightStatusBadge(flight)
    val isDep = flight.dir == "D"
    val dirLabel = if (isDep) "出" else "进"
    val dirColor = if (isDep) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val hasEstChange = flight.est.isNotBlank() && flight.est != flight.sched
    val timeColor = when {
        hasEstChange && (flight.status == "cancelled" || flight.status == "diverted") -> BadRed
        hasEstChange && flight.status == "delayed" -> WarnAmber
        hasEstChange -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .background(dirColor.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(dirLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = dirColor)
                }
                Text(flight.no, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (flight.al.isNotEmpty()) {
                    Text(
                        text = "/ ${flight.al.joinToString("/")}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (flight.my) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text("★行程", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                } else if (flight.trip) {
                    Box(
                        modifier = Modifier
                            .background(WarnAmber.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text("行程线", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = WarnAmber)
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = (if (isDep) "→ " else "← ") + flight.peer,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val timeText = if (hasEstChange) "${flight.sched} → ${flight.est}" else flight.sched
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        fontSize = 11.sp,
                        fontWeight = if (hasEstChange) FontWeight.Bold else FontWeight.Normal,
                        color = timeColor,
                    )
                }
            }
        }
        StatusPill(stText, stColor)
    }
}

@Composable
private fun JrLineRow(line: JrLineStatus, openUrl: (String) -> Unit) {
    val (stText, stColor) = when (line.status) {
        0 -> "正常" to OkGreen
        1 -> (if (line.isWeather) "天气影响" else "延误/停运") to BadRed
        else -> "暂未运行" to Color(0xFF64748B)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (line.url.isNotBlank()) openUrl(line.url) }
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(line.name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(line.trip, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatusPill(stText, stColor)
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun MiniTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text = text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickLinkChip(label: String, url: String, openUrl: (String) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable { openUrl(url) },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
