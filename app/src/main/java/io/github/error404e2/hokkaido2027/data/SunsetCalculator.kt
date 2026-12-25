package io.github.error404e2.hokkaido2027.data

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

object SunsetCalculator {
    private val JST: ZoneId = ZoneId.of("Asia/Tokyo")

    data class SunTimes(val sunsetMin: Int, val blueEndMin: Int) {
        val sunsetText: String get() = formatMin(sunsetMin)
        val blueHourRange: String get() = "${formatMin(sunsetMin)}–${formatMin(blueEndMin)}"
    }

    fun calcTodayJst(lat: Double, lon: Double): SunTimes {
        val dayOfYear = ZonedDateTime.now(JST).dayOfYear
        val rad = PI / 180.0
        val gamma = (2.0 * PI / 365.0) * (dayOfYear - 1)
        val eqtime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)
        val zenith = 90.833 * rad
        val cosH = (cos(zenith) / (cos(lat * rad) * cos(decl))) - tan(lat * rad) * tan(decl)
        val clamped = max(-1.0, min(1.0, cosH))
        val haDeg = acos(clamped) / rad
        val sunsetUtcMin = 720.0 - 4.0 * (lon - haDeg) - eqtime
        val sunsetJstMin = (((sunsetUtcMin + 540.0) % 1440.0) + 1440.0) % 1440.0
        val sMin = sunsetJstMin.roundToInt()
        return SunTimes(sunsetMin = sMin, blueEndMin = (sMin + 32) % 1440)
    }

    fun formatMin(m: Int): String {
        val total = ((m % 1440) + 1440) % 1440
        return "%02d:%02d".format(total / 60, total % 60)
    }

    fun calcWindChill(tempC: Double?, windMs: Double?): Double? {
        if (tempC == null || windMs == null) return null
        val vKmh = windMs * 3.6
        return if (tempC <= 10.0 && vKmh >= 4.8) {
            13.12 + 0.6215 * tempC - 11.37 * vKmh.pow(0.16) + 0.3965 * tempC * vKmh.pow(0.16)
        } else {
            tempC
        }
    }

    fun chillAdvice(wc: Double?): Pair<Int, String> = when {
        wc == null -> 0 to "正在获取实时风寒…"
        wc <= -15.0 -> 3 to "极寒风寒 · 面罩+暖贴+防风羽绒"
        wc <= -8.0 -> 2 to "严寒 · 厚羽绒+防风帽+手套"
        wc <= 0.0 -> 1 to "冰点下 · 羽绒服+防滑靴"
        else -> 0 to "体感较温和 · 防风外套"
    }

    fun wmoLabel(code: Int): Pair<String, String> = when (code) {
        0 -> "☀️" to "晴朗"
        1 -> "🌤️" to "大部晴"
        2 -> "⛅" to "多云"
        3 -> "☁️" to "阴天"
        45, 48 -> "🌫️" to "有雾"
        in 51..57 -> "🌦️" to "毛毛雨"
        61, 80 -> "🌧️" to "小雨"
        63, 81 -> "🌧️" to "中雨"
        65, 82 -> "⛈️" to "大雨"
        66, 67 -> "🌨️" to "冻雨"
        71, 77, 85 -> "🌨️" to "小雪"
        73 -> "❄️" to "中雪"
        75, 86 -> "❄️" to "大雪"
        in 95..99 -> "⛈️" to "雷暴"
        else -> "☁️" to "多云"
    }

    fun decodeMetarWx(wx: String?): String {
        if (wx.isNullOrBlank()) return "无显著降水"
        val s = wx.uppercase()
        val parts = mutableListOf<String>()
        if ("TS" in s) parts.add("雷暴")
        when {
            "BLSN" in s -> parts.add("吹雪")
            "SHSN" in s -> parts.add(if (s.startsWith("-")) "小阵雪" else if (s.startsWith("+")) "强阵雪" else "阵雪")
            "SN" in s -> parts.add(if (s.startsWith("-")) "小雪" else if (s.startsWith("+")) "大雪" else "降雪")
        }
        when {
            "FZRA" in s || "FZFG" in s -> parts.add("冻雨/冻雾")
            "RA" in s -> parts.add(if (s.startsWith("-")) "小雨" else if (s.startsWith("+")) "大雨" else "降雨")
        }
        if ("FG" in s && "FZFG" !in s) parts.add("浓雾")
        else if ("BR" in s) parts.add("轻雾")
        return if (parts.isEmpty()) wx else parts.joinToString(" · ")
    }

    fun formatVisibility(v: String?): String {
        if (v.isNullOrBlank()) return "—"
        if ("+" in v) return "≥10 km"
        val num = v.toDoubleOrNull() ?: return v
        val km = num * 1.609
        return if (km >= 10.0) "≥10 km" else "%.1f km".format(km)
    }

    fun formatWindMs(kt: Double?, gustKt: Double?): String {
        if (kt == null) return "—"
        val ms = "%.1f".format(kt * 0.514444)
        return if (gustKt != null) {
            "$ms m/s (阵风 ${"%.1f".format(gustKt * 0.514444)})"
        } else {
            "$ms m/s"
        }
    }
}
