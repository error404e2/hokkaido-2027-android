package io.github.error404e2.hokkaido2027.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ==================== Bundled Itinerary ====================

@Serializable
data class ItineraryData(
    val title: String = "",
    val dateRange: String = "",
    val travelers: Int = 3,
    val jrPassWindow: String = "",
    val passHighlight: String = "",
    val seasonAlerts: List<String> = emptyList(),
    val flights: List<FlightInfo> = emptyList(),
    val jrTickets: List<JrTicket> = emptyList(),
    val hotels: List<HotelInfo> = emptyList(),
    val days: List<TripDay> = emptyList(),
    val checklistGroups: List<ChecklistGroup> = emptyList(),
    val budgetItems: List<BudgetItem> = emptyList(),
    val diningMinJpy: Int = 49500,
    val diningMaxJpy: Int = 82500,
)

@Serializable
data class FlightInfo(
    val date: String = "",
    val route: String = "",
    val flightNo: String = "",
    val localTime: String = "",
    val seats: String = "",
    val note: String = "",
) {
    fun resolvedSeats(): String = seats.ifBlank {
        when {
            flightNo.contains("NH966") -> "29A(安) / 29B(韩) / 30A(叶)"
            flightNo.contains("NH559") -> "23A(安) / 23B(韩) / 23C(叶)"
            flightNo.contains("NH4782") || flightNo.contains("HD082") -> "12F(安) / 12G(韩) / 13G(叶)"
            flightNo.contains("NH965") -> "32H(韩) / 32J(叶) / 32K(安)"
            else -> ""
        }
    }
}

@Serializable
data class JrTicket(
    val day: String = "",
    val route: String = "",
    val train: String = "",
    val time: String = "",
    val seats: String = "",
    val note: String = "",
)

@Serializable
data class HotelInfo(
    val dates: String = "",
    val city: String = "",
    val name: String = "",
    val jpName: String = "",
    val address: String = "",
    val note: String = "",
    val mapUrl: String = "",
)

@Serializable
data class TripDay(
    val id: String = "",
    val dayNumber: Int = 1,
    val date: String = "",
    val title: String = "",
    val subtitle: String = "",
    val sunsetBadge: String = "",
    val noteBox: String = "",
    val items: List<DayEvent> = emptyList(),
)

@Serializable
data class DayEvent(
    val isSunsetDivider: Boolean = false,
    val time: String = "",
    val place: String = "",
    val transport: String = "",
    val cost: String = "",
    val note: String = "",
    val mapUrl: String = "",
    val sunsetText: String = "",
)

@Serializable
data class ChecklistGroup(
    val title: String = "",
    val items: List<ChecklistItem> = emptyList(),
)

@Serializable
data class ChecklistItem(
    val id: String = "",
    val title: String = "",
    val detail: String = "",
)

@Serializable
data class BudgetItem(
    val name: String = "",
    val date: String = "",
    val amountText: String = "",
    val minJpy: Int = 0,
    val maxJpy: Int = 0,
    val note: String = "",
)

// ==================== Weather (latest.json) ====================

@Serializable
data class LatestWeatherResponse(
    val schema: Int = 1,
    @SerialName("generated_at") val generatedAt: String = "",
    @SerialName("generated_date") val generatedDate: String = "",
    val pipeline: String = "",
    @SerialName("jma_short_temp_days") val jmaShortTempDays: Int = 0,
    val dates: List<String> = emptyList(),
    @SerialName("today_idx") val todayIdx: Int = 0,
    @SerialName("ecmwf_end_idx") val ecmwfEndIdx: Int = 44,
    @SerialName("has_gefs_extended") val hasGefsExtended: Boolean = false,
    @SerialName("jma_p1m") val jmaP1m: JmaP1m? = null,
    @SerialName("oni_latest") val oniLatest: OniLatest? = null,
    val cities: Map<String, CityWeather> = emptyMap(),
)

@Serializable
data class JmaP1m(
    @SerialName("published_at") val publishedAt: String = "",
    val period: String = "",
    val headline: String = "",
    val temperature: List<Int>? = null,
    @SerialName("temp_pacific") val tempPacific: List<Int>? = null,
    @SerialName("snow_sea_japan") val snowSeaJapan: List<Int>? = null,
    @SerialName("snow_pacific") val snowPacific: List<Int>? = null,
    @SerialName("precip_pacific") val precipPacific: List<Int>? = null,
)

@Serializable
data class OniLatest(
    val season: String = "",
    val year: Int = 0,
    val anom: Double = 0.0,
)

@Serializable
data class CityWeather(
    val name: String = "",
    @SerialName("alt_m") val altM: Int = 0,
    @SerialName("alt_note") val altNote: String = "",
    @SerialName("obs_days_jma") val obsDaysJma: Int = 0,
    @SerialName("obs_anchor_sd") val obsAnchorSd: Double? = null,
    val tmax: List<Double?> = emptyList(),
    val tmin: List<Double?> = emptyList(),
    val tmean: List<Double?> = emptyList(),
    @SerialName("tmean_p25") val tmeanP25: List<Double?> = emptyList(),
    @SerialName("tmean_p75") val tmeanP75: List<Double?> = emptyList(),
    val sd: List<Double?> = emptyList(),
    val sf: List<Double?> = emptyList(),
    val prcp: List<Double?> = emptyList(),
    @SerialName("sd_p25") val sdP25: List<Double?> = emptyList(),
    @SerialName("sd_p75") val sdP75: List<Double?> = emptyList(),
)

// ==================== JR Hokkaido Status ====================

@Serializable
data class JrStatusResponse(
    val schema: Int = 1,
    val source: String = "",
    @SerialName("fetched_at") val fetchedAt: String = "",
    @SerialName("jrh_time") val jrhTime: String = "",
    val today: JrDayBlock? = null,
    val tomorrow: JrDayBlock? = null,
)

@Serializable
data class JrDayBlock(
    @SerialName("date_text") val dateText: String = "",
    @SerialName("area_status") val areaStatus: Map<String, Int> = emptyMap(),
    val lines: List<JrLineStatus> = emptyList(),
    val notices: List<JrNotice> = emptyList(),
)

@Serializable
data class JrLineStatus(
    val key: String = "",
    val name: String = "",
    val trip: String = "",
    @SerialName("area_key") val areaKey: String = "",
    val url: String = "",
    val status: Int = 2,
    @SerialName("is_weather") val isWeather: Boolean = false,
)

@Serializable
data class JrNotice(
    val time: String = "",
    @SerialName("title_sc") val titleSc: String = "",
    @SerialName("title_ja") val titleJa: String = "",
    @SerialName("body_zh") val bodyZh: String = "",
    @SerialName("body_ja") val bodyJa: String = "",
    @SerialName("affected_areas") val affectedAreas: List<String> = emptyList(),
    @SerialName("is_weather") val isWeather: Boolean = false,
)

// ==================== Airport Flight Disruption Stats ====================

@Serializable
data class AirportFlightsResponse(
    val schema: Int = 1,
    @SerialName("fetched_at") val fetchedAt: String = "",
    @SerialName("fetched_at_utc") val fetchedAtUtc: String = "",
    val airports: Map<String, AirportFlightStats> = emptyMap(),
)

@Serializable
data class AirportFlightStats(
    val ok: Boolean = false,
    val stale: Boolean = false,
    val iata: String = "",
    val name: String = "",
    val source: String = "",
    @SerialName("source_url") val sourceUrl: String = "",
    @SerialName("source_updated") val sourceUpdated: String = "",
    val total: Int? = null,
    val delayed: Int? = null,
    @SerialName("delayed_today") val delayedToday: Int? = null,
    val cancelled: Int? = null,
    val diverted: Int? = null,
    @SerialName("diverted_supported") val divertedSupported: Boolean = false,
    @SerialName("route_alerts") val routeAlerts: List<RouteAlert> = emptyList(),
    @SerialName("flights_complete") val flightsComplete: Boolean = false,
    val flights: List<AirportFlightItem> = emptyList(),
    val note: String = "",
    val error: String = "",
)

@Serializable
data class RouteAlert(
    val code: String = "",
    val label: String = "",
    val delayed: Int = 0,
    val cancelled: Int = 0,
    val diverted: Int? = null,
)

@Serializable
data class AirportFlightItem(
    val no: String = "",
    val al: List<String> = emptyList(),
    val dir: String = "",
    val peer: String = "",
    val code: String = "",
    val sched: String = "",
    val est: String = "",
    val status: String = "normal",
    @SerialName("status_text") val statusText: String = "",
    val trip: Boolean = false,
    val my: Boolean = false,
)

// ==================== Ops Worker (Ropeway + Airport METAR) ====================

@Serializable
data class OpsWorkerResponse(
    val updatedAt: String = "",
    val ropeway: RopewayStatus? = null,
    val airports: List<AirportMetar> = emptyList(),
)

@Serializable
data class RopewayStatus(
    val ok: Boolean = false,
    val suspended: Boolean = false,
    val caution: Boolean = false,
    val closed: Boolean = false,
    val status: String = "",
    val rawStatus: String = "",
    val crowd: String = "",
    val sunset: String = "",
    val nightview: String = "",
    val date: String = "",
)

@Serializable
data class AirportMetar(
    val icao: String = "",
    val name: String = "",
    val reportTime: String = "",
    val fltCat: String = "",
    val tempC: Double? = null,
    val windKt: Double? = null,
    val gustKt: Double? = null,
    val visibMi: String? = null,
    val wx: String? = null,
    val raw: String = "",
    val isOpenMeteo: Boolean = false,
    val wxText: String = "",
    val localTimeStr: String = "",
)

// ==================== Live Open-Meteo Forecast & Warnings ====================

data class CityLiveWeather(
    val tempC: Double? = null,
    val windMs: Double? = null,
    val daily: List<DailyForecastItem> = emptyList(),
)

data class DailyForecastItem(
    val date: String,
    val weatherCode: Int,
    val tMax: Double?,
    val tMin: Double?,
    val precipProb: Int?,
    val snowCm: Double?,
    val windMsMax: Double?,
)

data class CityWarningState(
    val cityId: String,
    val cityName: String,
    val level: Int, // 0=none, 1=advisory, 2=warning, 3=special, -1=unknown
    val labels: List<String>,
    val officeUrl: String,
)

// ==================== Webcams ====================

data class WebcamInfo(
    val id: String,
    val city: String,
    val spot: String,
    val imgUrl: String,
    val fallbackImgUrl: String,
    val pageUrl: String,
    val secondaryLabel: String = "",
    val secondaryUrl: String = "",
    val resLabel: String = "1080p",
    val fallbackResLabel: String = "720p",
    val jmaVolcamUrl: String? = null,
    val jmaVolcamDir: String? = null,
)

// ==================== FX ====================

data class FxState(
    val cnyToJpy: Double = 24.11,
    val cnyToHkd: Double = 1.09,
    val isLive: Boolean = false,
    val updatedAtMs: Long = 0L,
    val source: String = "",
)

@Serializable
data class ExpenseEntry(
    val id: String,
    val name: String,
    val date: String,
    val payer: String,
    val currency: String = "JPY", // "JPY", "CNY", "HKD"
    val amount: Double = 0.0,
    val cnyAmount: Double = 0.0,
    val hkdText: String = "无",
    val jpyText: String = "无",
    val cashback: Double = 0.0,
    val splitCount: Int = 3,
    val perPersonText: String = "无",
    val status: String = "待结",
    val fxRateUsed: Double = 24.11,
    val synced: Boolean = false,
    val sheetRow: Int? = null,
    val syncError: String = "",
    val createdAtMs: Long = 0L,
)

enum class ThemeMode { AUTO, LIGHT, DARK }

data class CityMeta(
    val id: String,
    val name: String,
    val label: String,
    val lat: Double,
    val lon: Double,
    val officeCode: String,
    val cityCode: String,
)

val HOKKAIDO_CITIES = listOf(
    CityMeta("tokyo", "东京", "东京", 35.6762, 139.6503, "130000", "1310100"),
    CityMeta("enoshima", "江之岛", "江之岛", 35.3000, 139.4800, "140000", "1420500"),
    CityMeta("sapporo", "札幌", "札幌", 43.0618, 141.3545, "016000", "0110000"),
    CityMeta("hakodate", "函馆", "函馆", 41.7687, 140.7288, "017000", "0120200"),
    CityMeta("noboribetsu", "登别", "登别(197m)", 42.4936, 141.1422, "015000", "0123000"),
    CityMeta("wakkanai", "稚内", "稚内", 45.4157, 141.6731, "011000", "0121400"),
    CityMeta("asahikawa", "旭川", "旭川", 43.7706, 142.3650, "012000", "0120400"),
)

val HOKKAIDO_CAMS = listOf(
    WebcamInfo(
        id = "sapporo",
        city = "札幌",
        spot = "市区中心实景",
        imgUrl = "https://www.hbc.co.jp/info-cam/media/sapporohd_1080.jpg",
        fallbackImgUrl = "https://www.hbc.co.jp/info-cam/media/sapporohd_720.jpg",
        pageUrl = "https://www.hbc.co.jp/info-cam/sapporo.html",
        secondaryLabel = "藻岩山直播",
        secondaryUrl = "https://www.youtube.com/channel/UCQIw-e2W8a1e628l4_P1ZfQ/live",
    ),
    WebcamInfo(
        id = "hakodate",
        city = "函馆",
        spot = "函馆市区·港湾",
        imgUrl = "https://www.hbc.co.jp/info-cam/media/hakodatehd_1080.jpg",
        fallbackImgUrl = "https://www.hbc.co.jp/info-cam/media/hakodatehd_720.jpg",
        pageUrl = "https://www.hbc.co.jp/info-cam/hakodate.html",
        secondaryLabel = "站前直播",
        secondaryUrl = "https://www.youtube.com/@HAKODATELIVECAMERA",
    ),
    WebcamInfo(
        id = "otaru",
        city = "小樽",
        spot = "小樽市区·港湾",
        imgUrl = "https://www.hbc.co.jp/info-cam/media/otaruhd_1080.jpg",
        fallbackImgUrl = "https://www.hbc.co.jp/info-cam/media/otaruhd_720.jpg",
        pageUrl = "https://www.hbc.co.jp/info-cam/otaru.html",
        secondaryLabel = "钱函海岸4K",
        secondaryUrl = "https://www.youtube.com/channel/UCpeY0Kqqr90NaC2PsbJpCmg/live",
    ),
    WebcamInfo(
        id = "asahikawa",
        city = "旭川",
        spot = "OMO7 17F 俯瞰市区",
        imgUrl = "https://www.hbc.co.jp/info-cam/media/asahikawahd_1080.jpg",
        fallbackImgUrl = "https://www.hbc.co.jp/info-cam/media/asahikawahd_720.jpg",
        pageUrl = "https://www.hbc.co.jp/info-cam/asahikawa.html",
        secondaryLabel = "市区直播",
        secondaryUrl = "https://www.youtube.com/user/maru2net",
    ),
    WebcamInfo(
        id = "wakkanai",
        city = "稚内",
        spot = "JR稚内站旁·防波堤",
        imgUrl = "https://www.hbc.co.jp/info-cam/media/wakkanaihd_1080.jpg",
        fallbackImgUrl = "https://www.hbc.co.jp/info-cam/media/wakkanaihd_720.jpg",
        pageUrl = "https://www.hbc.co.jp/info-cam/wakkanai.html",
        secondaryLabel = "中央直播",
        secondaryUrl = "https://www.youtube.com/@%E7%A8%9A%E5%86%85%E5%B8%82%E4%B8%AD%E5%A4%AE%E3%83%A9%E3%82%A4%E3%83%96/live",
    ),
    WebcamInfo(
        id = "noboribetsu",
        city = "登别",
        spot = "地狱谷·JMA火山监控",
        imgUrl = "https://cam.river.go.jp/cam/now/100257368.jpg",
        fallbackImgUrl = "https://cam.river.go.jp/cam/now/100257368.jpg",
        pageUrl = "https://www.data.jma.go.jp/vois/data/obs/volcam/volcam.php?VC=11102",
        secondaryLabel = "温泉河实景",
        secondaryUrl = "https://cam.river.go.jp/cam/now/100257368.jpg",
        resLabel = "JMA 实况",
        fallbackResLabel = "登别温泉",
        jmaVolcamUrl = "https://www.data.jma.go.jp/vois/data/obs/volcam/volcam.php?VC=11102",
        jmaVolcamDir = "https://www.data.jma.go.jp/vois/data/obs/camera/111_82002CEC/",
    ),
    WebcamInfo(
        id = "takeura",
        city = "竹浦",
        spot = "白老町·敷生川1.2KP",
        imgUrl = "https://cam.river.go.jp/cam/now/100257337.jpg",
        fallbackImgUrl = "https://info-dam.hdb.hkd.mlit.go.jp/images/camera/1DE0FE36.jpg",
        pageUrl = "https://www.river.go.jp/index/twninfo/pc?prefCd=105&type=obs&tm=cctv",
        secondaryLabel = "白老海岸",
        secondaryUrl = "https://info-dam.hdb.hkd.mlit.go.jp/river/detail3/1de0fe36.htm",
        resLabel = "国土交通省",
        fallbackResLabel = "白老海岸",
    ),
)
