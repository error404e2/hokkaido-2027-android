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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import io.github.error404e2.hokkaido2027.data.HOKKAIDO_CAMS
import io.github.error404e2.hokkaido2027.data.WebcamInfo
import io.github.error404e2.hokkaido2027.ui.theme.OkGreen
import io.github.error404e2.hokkaido2027.viewmodel.MainUiState
import kotlinx.coroutines.delay

@Composable
fun CamsScreen(
    state: MainUiState,
    onRefreshCams: () -> Unit,
) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
    var modalIdx by remember { mutableIntStateOf(-1) }
    val fallbackMap = remember { mutableStateMapOf<String, Boolean>() }

    // HBC & live webcams auto-refresh every 30 seconds while tab is active
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            onRefreshCams()
        }
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text("📷 北海道实景监控 (7 机位)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("HBC 1080p + JMA 地狱谷 + 竹浦河川 · 每30秒刷新", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = {
                    fallbackMap.clear()
                    onRefreshCams()
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" 刷新", fontSize = 12.sp)
                }
            }
        }

        itemsIndexed(HOKKAIDO_CAMS) { idx, cam ->
            val useFallback = fallbackMap[cam.id] == true
            val imgUrl = resolveCamUrl(cam, state, useFallback)
            val badge = if (useFallback) "LIVE ${cam.fallbackResLabel}" else "LIVE ${cam.resLabel}"

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color(0xFF0F172A))
                            .clickable { modalIdx = idx },
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imgUrl)
                                .crossfade(true)
                                .memoryCachePolicy(CachePolicy.DISABLED)
                                .diskCachePolicy(CachePolicy.DISABLED)
                                .build(),
                            contentDescription = "${cam.city} ${cam.spot}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            onError = {
                                if (!useFallback && cam.fallbackImgUrl.isNotBlank()) {
                                    fallbackMap[cam.id] = true
                                }
                            },
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(modifier = Modifier.size(6.dp).background(OkGreen, RoundedCornerShape(3.dp)))
                                Text(badge, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${cam.city} · ${cam.spot}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (cam.secondaryUrl.isNotBlank()) {
                                Text(
                                    text = "${cam.secondaryLabel} ↗",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { openUrl(cam.secondaryUrl) },
                                )
                            }
                            Text(
                                text = "原页 ↗",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { openUrl(cam.pageUrl) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (modalIdx in HOKKAIDO_CAMS.indices) {
        val cam = HOKKAIDO_CAMS[modalIdx]
        val useFallback = fallbackMap[cam.id] == true
        val imgUrl = resolveCamUrl(cam, state, useFallback)
        Dialog(
            onDismissRequest = { modalIdx = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cam.city} · ${cam.spot}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(if (useFallback) cam.fallbackResLabel else cam.resLabel, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    Row {
                        IconButton(onClick = { onRefreshCams() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = Color.White)
                        }
                        IconButton(onClick = { openUrl(cam.pageUrl) }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "原页", tint = Color.White)
                        }
                        IconButton(onClick = { modalIdx = -1 }) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Color.White)
                        }
                    }
                }

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imgUrl)
                        .crossfade(true)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .build(),
                    contentDescription = cam.spot,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { modalIdx = (modalIdx - 1 + HOKKAIDO_CAMS.size) % HOKKAIDO_CAMS.size }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "上一个", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    if (cam.secondaryUrl.isNotBlank()) {
                        TextButton(onClick = { openUrl(cam.secondaryUrl) }) {
                            Text("${cam.secondaryLabel} ↗", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text("${modalIdx + 1} / ${HOKKAIDO_CAMS.size}", color = Color.White, fontSize = 12.sp)
                    }
                    IconButton(onClick = { modalIdx = (modalIdx + 1) % HOKKAIDO_CAMS.size }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "下一个", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
    }
}

private fun resolveCamUrl(cam: WebcamInfo, state: MainUiState, useFallback: Boolean): String {
    if (useFallback) return "${cam.fallbackImgUrl}?t=${state.camRefreshTick}"
    val dynamic = state.resolvedCamUrls[cam.id]
    if (!dynamic.isNullOrBlank()) return dynamic
    return "${cam.imgUrl}?t=${state.camRefreshTick}"
}
