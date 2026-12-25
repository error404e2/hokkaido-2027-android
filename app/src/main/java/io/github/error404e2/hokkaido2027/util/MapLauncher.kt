package io.github.error404e2.hokkaido2027.util

import android.content.Context
import android.content.Intent
import android.net.Uri

fun openMapUrl(context: Context, url: String) {
    if (url.isBlank()) return
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return

    if (url.contains("uri.amap.com", ignoreCase = true)) {
        val keyword = uri.getQueryParameter("keyword")?.takeIf { it.isNotBlank() } ?: "深圳宝安国际机场"
        val isBaoanAirport = keyword.contains("宝安") || keyword.contains("深圳") && keyword.contains("机场")

        // 1. Try native Amap (高德地图) intent directly
        val amapUri = if (isBaoanAirport) {
            Uri.parse(
                "androidamap://route/plan/?sourceApplication=hokkaido2027" +
                    "&dlat=22.639444&dlon=113.810833" +
                    "&dname=${Uri.encode(keyword)}&dev=1&t=0"
            )
        } else {
            Uri.parse(
                "androidamap://poi?sourceApplication=hokkaido2027" +
                    "&keywords=${Uri.encode(keyword)}&dev=0"
            )
        }
        val amapIntent = Intent(Intent.ACTION_VIEW, amapUri).apply {
            setPackage("com.autonavi.minimap")
            addCategory(Intent.CATEGORY_DEFAULT)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(amapIntent) }.isSuccess) return

        // 2. Fallback to generic Android geo: intent so Baidu / Tencent / other map apps handle it
        val geoUri = if (isBaoanAirport) {
            Uri.parse("geo:22.639444,113.810833?q=22.639444,113.810833(${Uri.encode(keyword)})")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(keyword)}")
        }
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(geoIntent) }.isSuccess) return
    }

    // 3. Default / web fallback (also handles Google Maps links)
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
