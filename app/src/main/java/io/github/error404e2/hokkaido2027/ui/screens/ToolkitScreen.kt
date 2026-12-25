package io.github.error404e2.hokkaido2027.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.error404e2.hokkaido2027.BuildConfig
import io.github.error404e2.hokkaido2027.data.HotelInfo
import io.github.error404e2.hokkaido2027.ui.theme.BadRed
import io.github.error404e2.hokkaido2027.util.openMapUrl
import io.github.error404e2.hokkaido2027.viewmodel.MainUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolkitScreen(
    state: MainUiState,
    onCheckUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url ->
        openMapUrl(context, url)
    }
    val dial: (String) -> Unit = { tel ->
        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel"))) }
    }
    val copyText: (String) -> Unit = { txt ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("address", txt))
        Toast.makeText(context, "已复制日文地址", Toast.LENGTH_SHORT).show()
    }

    val rate = state.fx.cnyToJpy.coerceAtLeast(1.0)
    var jpyText by remember { mutableStateOf("5500") }
    var cnyText by remember { mutableStateOf("%.1f".format(5500.0 / rate)) }
    var hotelModalIdx by remember { mutableIntStateOf(-1) }

    val jpyVal = jpyText.toDoubleOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Live FX Calculator with 3-person split & 10% tax refund
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("🧮 日元实时换算", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        val lbl = if (state.fx.isLive) "实时 ${state.fx.source}" else "参考汇率"
                        Text("$lbl · 100 JPY ≈ ${"%.2f".format(100.0 / rate)} CNY", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = jpyText,
                            onValueChange = { v ->
                                jpyText = v
                                val d = v.toDoubleOrNull()
                                cnyText = if (d != null) "%.1f".format(d / rate) else ""
                            },
                            label = { Text("JPY ¥") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = cnyText,
                            onValueChange = { v ->
                                cnyText = v
                                val d = v.toDoubleOrNull()
                                jpyText = if (d != null) (d * rate).roundToInt().toString() else ""
                            },
                            label = { Text("CNY ¥") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(1000, 3000, 5500, 10000, 20000, 50000).forEach { amt ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable {
                                    jpyText = amt.toString()
                                    cnyText = "%.1f".format(amt / rate)
                                },
                            ) {
                                Text("¥%,d".format(amt), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                    if (jpyVal != null && jpyVal.isFinite()) {
                        val perPersonCny = (jpyVal / rate) / 3.0
                        val perPersonJpy = (jpyVal / 3.0).roundToInt()
                        Text(
                            "👥 3 人同行均摊：约 ¥${"%.1f".format(perPersonCny)} 人民币/人（¥${"%,d".format(perPersonJpy)} JPY/人）",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val taxHint = if (jpyVal >= 5500.0) {
                            val refundJpy = (jpyVal / 1.1 * 0.1).roundToInt()
                            "约可退 10% 消费税 ¥${"%,d".format(refundJpy)}（≈ ¥${"%.1f".format(refundJpy / rate)} CNY），离境前机场核验退税。"
                        } else {
                            "未满 ¥5,500（含税约 ¥5,000 免税门槛）；便利店/餐饮通常不适用免税。"
                        }
                        Text(taxHint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // 2. Hotel driver big-text cards (7)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🏨 住宿日文大字卡（点击放大给司机看）", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    state.itinerary.hotels.forEachIndexed { idx, h ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { hotelModalIdx = idx }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${h.city} · ${h.name}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(h.dates, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("放大 ›", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 3. JR ticket wallet (4)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎫 JR 车票夹（4 段指定席）", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Surface(
                        color = BadRed.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "取票红线：须于乘车日前一日 21:00 前领取实体票，建议 1/12 在函馆站一次领齐 4 张。",
                            fontSize = 11.sp,
                            color = BadRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(9.dp),
                        )
                    }
                    state.itinerary.jrTickets.forEachIndexed { idx, t ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${t.day} · ${t.route}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${t.train} · ${t.time}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(t.seats, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 4. SOS Emergency dial & Plan B
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🆘 应急一键拨号 & 停运预案（离线可用）", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SosButton("报警 110") { dial("110") }
                        SosButton("急救/火警 119") { dial("119") }
                        SosButton("JNTO 中文 24h") { dial("05038162787") }
                        SosButton("驻札幌总领馆") { dial("+81115135335") }
                        SosButton("外交部领保") { dial("+861012308") }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("❄️ D8/D9 宗谷线暴雪停运 Plan B", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "1. 1/16 晚与 1/17 06:00 先看本 App「交通」页 JR 宗谷线状态。\n" +
                            "2. 若 07:30 宗谷号停运：立即联系稚内酒店说明不可抗力取消，改留札幌或直接 JR 南下旭川。\n" +
                            "3. 若在稚内遇 1/18 佐吕别 4 号停运：凭 JR 停运证明到稚内站改签，或改乘宗谷巴士高速「わっかない号」。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        // 5. App Version & Auto-Update card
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
                        Text("🔄 应用版本与自动更新", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        if (state.itineraryHotSynced) {
                            "行程 / 清单 / 预算 / 天气 / JR / 机场 / 监控 / 汇率：已启用云端静默热更新（最新已同步）"
                        } else {
                            "行程 / 清单 / 预算 / 天气 / JR / 机场 / 监控 / 汇率：每次打开自动静默同步，无需重装 APK"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp,
                    )
                    if (state.updateStatusMsg.isNotBlank()) {
                        Text(
                            state.updateStatusMsg,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    OutlinedButton(
                        onClick = onCheckUpdate,
                        enabled = !state.isCheckingUpdate,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.isCheckingUpdate) "正在检查更新…" else "检查新版 APK", fontSize = 12.sp)
                    }
                }
            }
        }
    }

    val hotels = state.itinerary.hotels
    if (hotelModalIdx in hotels.indices) {
        HotelDriverModal(
            hotel = hotels[hotelModalIdx],
            index = hotelModalIdx,
            total = hotels.size,
            onDismiss = { hotelModalIdx = -1 },
            onPrev = { hotelModalIdx = (hotelModalIdx - 1 + hotels.size) % hotels.size },
            onNext = { hotelModalIdx = (hotelModalIdx + 1) % hotels.size },
            onCopy = { copyText("${hotels[hotelModalIdx].jpName}\n${hotels[hotelModalIdx].address}") },
            onNavigate = { openUrl(hotels[hotelModalIdx].mapUrl) },
        )
    }
}

@Composable
private fun SosButton(label: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = BadRed)
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HotelDriverModal(
    hotel: HotelInfo,
    index: Int,
    total: Int,
    onDismiss: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCopy: () -> Unit,
    onNavigate: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${hotel.dates} · ${hotel.city} (${index + 1}/$total)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }
                Text("運転手さんへ（请给司机或前台出示此页）", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(hotel.jpName, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 32.sp)
                Text(hotel.name, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = hotel.address,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 26.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                )
                Text("备注：${hotel.note}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" 复制地址", fontSize = 12.sp)
                    }
                    Button(onClick = onNavigate, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" 地图导航", fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onPrev) { Text("← 上一家") }
                    TextButton(onClick = onNext) { Text("下一家 →") }
                }
            }
        }
    }
}
