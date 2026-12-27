package io.github.error404e2.hokkaido2027.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class TravelRepository(
    private val context: Context,
    private val prefs: PrefsStore,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun getString(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Hokkaido2027Android/1.0")
            .header("Cache-Control", "no-cache")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} for $url")
            return resp.body?.string() ?: throw IllegalStateException("Empty body for $url")
        }
    }

    suspend fun loadItinerary(): ItineraryData = withContext(Dispatchers.IO) {
        prefs.loadCachedJson("itinerary")?.let { cached ->
            val parsed = runCatching { json.decodeFromString<ItineraryData>(cached) }.getOrNull()
            if (parsed != null && parsed.days.isNotEmpty()) {
                return@withContext parsed
            }
        }
        val text = context.assets.open("itinerary.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        json.decodeFromString<ItineraryData>(text)
    }

    suspend fun fetchRemoteItinerary(): ItineraryData? = withContext(Dispatchers.IO) {
        val url = "https://error404e2.github.io/japan-2027/itinerary.json?t=${System.currentTimeMillis()}"
        runCatching {
            val raw = getString(url)
            val parsed = json.decodeFromString<ItineraryData>(raw)
            if (parsed.days.isNotEmpty()) {
                prefs.saveCachedJson("itinerary", raw)
                parsed
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun checkAppUpdate(currentVersionCode: Int): AppVersionInfo? =
        AppUpdater.checkForUpdate(client = client, json = json, currentVersionCode = currentVersionCode)

    suspend fun downloadUpdateApk(apkUrl: String, onProgress: (Float) -> Unit): File =
        AppUpdater.downloadApk(context = context, client = client, apkUrl = apkUrl, onProgress = onProgress)

    suspend fun fetchLatestWeather(): LatestWeatherResponse? = withContext(Dispatchers.IO) {
        val url = "https://error404e2.github.io/hokkaido-weather/data/latest.json?t=${System.currentTimeMillis()}"
        runCatching {
            val raw = getString(url)
            val parsed = json.decodeFromString<LatestWeatherResponse>(raw)
            prefs.saveCachedJson("latest", raw)
            parsed
        }.getOrElse {
            prefs.loadCachedJson("latest")?.let { cached ->
                runCatching { json.decodeFromString<LatestWeatherResponse>(cached) }.getOrNull()
            }
        }
    }

    suspend fun fetchJrStatus(): JrStatusResponse? = withContext(Dispatchers.IO) {
        val url = "https://error404e2.github.io/hokkaido-weather/data/jr_status.json?t=${System.currentTimeMillis()}"
        runCatching {
            val raw = getString(url)
            val parsed = json.decodeFromString<JrStatusResponse>(raw)
            prefs.saveCachedJson("jr", raw)
            parsed
        }.getOrElse {
            prefs.loadCachedJson("jr")?.let { cached ->
                runCatching { json.decodeFromString<JrStatusResponse>(cached) }.getOrNull()
            }
        }
    }

    suspend fun fetchAirportFlights(): AirportFlightsResponse? = withContext(Dispatchers.IO) {
        val url = "https://error404e2.github.io/hokkaido-weather/data/airport_flights.json?t=${System.currentTimeMillis()}"
        runCatching {
            val raw = getString(url)
            val parsed = json.decodeFromString<AirportFlightsResponse>(raw)
            prefs.saveCachedJson("flights", raw)
            parsed
        }.getOrElse {
            prefs.loadCachedJson("flights")?.let { cached ->
                runCatching { json.decodeFromString<AirportFlightsResponse>(cached) }.getOrNull()
            }
        }
    }

    suspend fun fetchOpsWorker(): OpsWorkerResponse = withContext(Dispatchers.IO) {
        val liveWorker = runCatching {
            val raw = getString("https://hokkaido-ops.a2083077314.workers.dev/")
            val parsed = json.decodeFromString<OpsWorkerResponse>(raw)
            prefs.saveCachedJson("ops_worker", raw)
            parsed
        }.getOrNull()

        val worker = liveWorker ?: prefs.loadCachedJson("ops_worker")?.let { cached ->
            runCatching { json.decodeFromString<OpsWorkerResponse>(cached) }.getOrNull()
        }

        val airports = worker?.airports?.toMutableList() ?: mutableListOf()
        val present = airports.map { it.icao }.toSet()
        val missingSpecs = AIRPORT_OPEN_METEO_SPECS.filter { it.icao !in present }
        if (missingSpecs.isNotEmpty()) {
            coroutineScope {
                missingSpecs.map { spec ->
                    async { fetchAirportOpenMeteoFallback(spec) }
                }.awaitAll().filterNotNull().forEach { airports.add(it) }
            }
        }

        OpsWorkerResponse(
            updatedAt = worker?.updatedAt ?: "",
            ropeway = worker?.ropeway,
            airports = airports,
        )
    }

    private data class AirportFallbackSpec(
        val icao: String,
        val name: String,
        val lat: Double,
        val lon: Double,
        val tzParam: String,
        val tzOffset: String,
        val tzLabel: String,
    )

    private fun fetchAirportOpenMeteoFallback(spec: AirportFallbackSpec): AirportMetar? = runCatching {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${spec.lat}&longitude=${spec.lon}" +
            "&current=temperature_2m,wind_speed_10m,wind_gusts_10m,visibility,weather_code" +
            "&wind_speed_unit=ms&timezone=${spec.tzParam}"
        val root = json.parseToJsonElement(getString(url)).jsonObject
        val cur = root["current"]?.jsonObject ?: return@runCatching null
        val visM = cur["visibility"]?.jsonPrimitive?.doubleOrNull
        val wCode = cur["weather_code"]?.jsonPrimitive?.intOrNull ?: 2
        val fltCat = when {
            (visM != null && visM < 1600.0) || wCode >= 95 -> "LIFR"
            visM != null && visM < 4800.0 -> "IFR"
            visM != null && visM < 8000.0 -> "MVFR"
            else -> "VFR"
        }
        val tRaw = cur["time"]?.jsonPrimitive?.contentOrNull ?: ""
        val localTime = if (tRaw.length >= 16) "${tRaw.substring(11, 16)} ${spec.tzLabel}" else ""
        AirportMetar(
            icao = spec.icao,
            name = spec.name,
            reportTime = if (tRaw.isNotEmpty()) "$tRaw${spec.tzOffset}" else "",
            fltCat = fltCat,
            tempC = cur["temperature_2m"]?.jsonPrimitive?.doubleOrNull,
            windKt = cur["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull?.div(0.514444),
            gustKt = cur["wind_gusts_10m"]?.jsonPrimitive?.doubleOrNull?.div(0.514444),
            visibMi = visM?.let { if (it >= 10000.0) "6+" else "%.1f".format(it / 1609.34) },
            raw = "Open-Meteo ${spec.name}实时气象",
            isOpenMeteo = true,
            wxText = SunsetCalculator.wmoLabel(wCode).second,
            localTimeStr = localTime,
        )
    }.getOrNull()

    suspend fun fetchLiveCityWeather(): Map<String, CityLiveWeather> = withContext(Dispatchers.IO) {
        runCatching {
            val lats = HOKKAIDO_CITIES.joinToString(",") { it.lat.toString() }
            val lons = HOKKAIDO_CITIES.joinToString(",") { it.lon.toString() }
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lats&longitude=$lons" +
                "&current=temperature_2m,wind_speed_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,snowfall_sum,wind_speed_10m_max" +
                "&wind_speed_unit=ms&forecast_days=7&timezone=Asia%2FTokyo"
            val el = json.parseToJsonElement(getString(url))
            val arr = when (el) {
                is JsonArray -> el
                is JsonObject -> JsonArray(listOf(el))
                else -> JsonArray(emptyList())
            }
            val map = mutableMapOf<String, CityLiveWeather>()
            HOKKAIDO_CITIES.forEachIndexed { idx, city ->
                val obj = arr.getOrNull(idx)?.jsonObject ?: return@forEachIndexed
                val cur = obj["current"]?.jsonObject
                val dailyObj = obj["daily"]?.jsonObject
                val dates = dailyObj?.get("time")?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
                val codes = dailyObj?.get("weather_code")?.jsonArray ?: JsonArray(emptyList())
                val tmax = dailyObj?.get("temperature_2m_max")?.jsonArray ?: JsonArray(emptyList())
                val tmin = dailyObj?.get("temperature_2m_min")?.jsonArray ?: JsonArray(emptyList())
                val pop = dailyObj?.get("precipitation_probability_max")?.jsonArray ?: JsonArray(emptyList())
                val snow = dailyObj?.get("snowfall_sum")?.jsonArray ?: JsonArray(emptyList())
                val wind = dailyObj?.get("wind_speed_10m_max")?.jsonArray ?: JsonArray(emptyList())

                val items = dates.mapIndexed { dIdx, dStr ->
                    DailyForecastItem(
                        date = dStr,
                        weatherCode = codes.getOrNull(dIdx)?.jsonPrimitive?.intOrNull ?: 2,
                        tMax = tmax.getOrNull(dIdx)?.jsonPrimitive?.doubleOrNull,
                        tMin = tmin.getOrNull(dIdx)?.jsonPrimitive?.doubleOrNull,
                        precipProb = pop.getOrNull(dIdx)?.jsonPrimitive?.intOrNull,
                        snowCm = snow.getOrNull(dIdx)?.jsonPrimitive?.doubleOrNull,
                        windMsMax = wind.getOrNull(dIdx)?.jsonPrimitive?.doubleOrNull,
                    )
                }
                map[city.id] = CityLiveWeather(
                    tempC = cur?.get("temperature_2m")?.jsonPrimitive?.doubleOrNull,
                    windMs = cur?.get("wind_speed_10m")?.jsonPrimitive?.doubleOrNull,
                    daily = items,
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchJmaWarnings(): List<CityWarningState> = withContext(Dispatchers.IO) {
        coroutineScope {
            val offices = HOKKAIDO_CITIES.map { it.officeCode }.distinct()
            val officeData = offices.map { office ->
                async {
                    office to runCatching {
                        json.parseToJsonElement(
                            getString("https://www.jma.go.jp/bosai/warning/data/warning/$office.json")
                        ).jsonObject
                    }.getOrNull()
                }
            }.awaitAll().toMap()

            HOKKAIDO_CITIES.map { city ->
                val url = "https://www.jma.go.jp/bosai/warning/#area_type=offices&area_code=${city.officeCode}"
                val root = officeData[city.officeCode]
                    ?: return@map CityWarningState(city.id, city.name, -1, emptyList(), url)

                val areaTypes = root["areaTypes"]?.jsonArray ?: JsonArray(emptyList())
                var matchedWarnings: JsonArray? = null
                for (atEl in areaTypes) {
                    val areas = atEl.jsonObject["areas"]?.jsonArray ?: continue
                    for (aEl in areas) {
                        val aObj = aEl.jsonObject
                        if (aObj["code"]?.jsonPrimitive?.contentOrNull == city.cityCode) {
                            matchedWarnings = aObj["warnings"]?.jsonArray
                            break
                        }
                    }
                    if (matchedWarnings != null) break
                }

                if (matchedWarnings == null) {
                    return@map CityWarningState(city.id, city.name, 0, emptyList(), url)
                }

                var maxLevel = 0
                val labels = mutableListOf<String>()
                for (wEl in matchedWarnings) {
                    val wObj = wEl.jsonObject
                    val status = wObj["status"]?.jsonPrimitive?.contentOrNull ?: ""
                    val code = wObj["code"]?.jsonPrimitive?.contentOrNull ?: continue
                    if (status == "解除" || status.contains("なし")) continue
                    val info = JMA_WARNING_CODES[code] ?: continue
                    if (info.first > maxLevel) maxLevel = info.first
                    if (info.second !in labels) labels.add(info.second)
                }
                CityWarningState(city.id, city.name, maxLevel, labels, url)
            }
        }
    }

    suspend fun fetchFxRate(force: Boolean = false): FxState = withContext(Dispatchers.IO) {
        val cached = prefs.loadFx()
        if (!force && cached != null && cached.isLive && (System.currentTimeMillis() - cached.updatedAtMs) < FX_TTL_MS) {
            return@withContext cached
        }

        val sources: List<Pair<String, () -> Pair<Double?, Double?>>> = listOf(
            "Coinbase" to {
                val root = json.parseToJsonElement(
                    getString("https://api.coinbase.com/v2/exchange-rates?currency=CNY")
                ).jsonObject
                val rates = root["data"]?.jsonObject?.get("rates")?.jsonObject
                val jpy = rates?.get("JPY")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                val hkd = rates?.get("HKD")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                jpy to hkd
            },
            "ExchangeRate-API" to {
                val root = json.parseToJsonElement(
                    getString("https://open.er-api.com/v6/latest/CNY")
                ).jsonObject
                val rates = root["rates"]?.jsonObject
                val jpy = rates?.get("JPY")?.jsonPrimitive?.doubleOrNull
                val hkd = rates?.get("HKD")?.jsonPrimitive?.doubleOrNull
                jpy to hkd
            },
            "ECB" to {
                val root = json.parseToJsonElement(
                    getString("https://api.frankfurter.dev/v1/latest?base=CNY&symbols=JPY,HKD")
                ).jsonObject
                val rates = root["rates"]?.jsonObject
                val jpy = rates?.get("JPY")?.jsonPrimitive?.doubleOrNull
                val hkd = rates?.get("HKD")?.jsonPrimitive?.doubleOrNull
                jpy to hkd
            },
        )

        for ((name, fetcher) in sources) {
            val pair = runCatching { fetcher() }.getOrNull()
            val rate = pair?.first
            if (rate != null && rate.isFinite() && rate in 5.0..100.0) {
                val hkdRate = pair.second?.takeIf { it.isFinite() && it in 0.5..3.0 } ?: (cached?.cnyToHkd ?: 1.09)
                val fresh = FxState(
                    cnyToJpy = rate,
                    cnyToHkd = hkdRate,
                    isLive = true,
                    updatedAtMs = System.currentTimeMillis(),
                    source = name,
                )
                prefs.saveFx(fresh)
                return@withContext fresh
            }
        }
        cached ?: FxState()
    }

    fun loadExpenses(): List<ExpenseEntry> {
        val raw = prefs.loadExpensesJson() ?: return emptyList()
        return runCatching { json.decodeFromString<List<ExpenseEntry>>(raw) }.getOrDefault(emptyList())
    }

    fun saveExpenses(list: List<ExpenseEntry>) {
        runCatching { prefs.saveExpensesJson(json.encodeToString(list)) }
    }

    suspend fun testLedgerWebhook(url: String, token: String): Result<String> =
        LedgerSyncer.testConnection(client = client, json = json, webhookUrl = url, token = token)

    suspend fun pushLedgerEntry(url: String, token: String, entry: ExpenseEntry): Result<Int> =
        LedgerSyncer.pushEntry(client = client, json = json, webhookUrl = url, token = token, entry = entry)

    suspend fun resolveJmaVolcamUrl(cam: WebcamInfo): String? = withContext(Dispatchers.IO) {
        val pageUrl = cam.jmaVolcamUrl ?: return@withContext null
        val dirUrl = cam.jmaVolcamDir ?: return@withContext null
        runCatching {
            val html = getString("$pageUrl&t=${System.currentTimeMillis()}")
            val matches = Regex("""\.\./camera/111_82002CEC/(\d+\.jpg)""")
                .findAll(html)
                .map { it.groupValues[1] }
                .toList()
                .sortedDescending()
            val latest = matches.firstOrNull() ?: return@runCatching null
            "$dirUrl$latest"
        }.getOrNull()
    }

    companion object {
        private const val FX_TTL_MS = 30L * 60L * 1000L

        private val AIRPORT_OPEN_METEO_SPECS = listOf(
            AirportFallbackSpec("ZGSZ", "深圳宝安机场", 22.6394, 113.8108, "Asia%2FShanghai", "+08:00", "CST"),
            AirportFallbackSpec("RJTT", "羽田机场", 35.5494, 139.7798, "Asia%2FTokyo", "+09:00", "JST"),
            AirportFallbackSpec("RJCH", "函馆机场", 41.7700, 140.8219, "Asia%2FTokyo", "+09:00", "JST"),
            AirportFallbackSpec("RJEC", "旭川机场", 43.6708, 142.4475, "Asia%2FTokyo", "+09:00", "JST"),
        )

        private val JMA_WARNING_CODES: Map<String, Pair<Int, String>> = mapOf(
            // Special Warnings (3)
            "32" to (3 to "暴风雪特别警报"),
            "33" to (3 to "大雨特别警报"),
            "35" to (3 to "暴风特别警报"),
            "36" to (3 to "大雪特别警报"),
            "37" to (3 to "波浪特别警报"),
            "38" to (3 to "高潮特别警报"),
            // Warnings (2)
            "02" to (2 to "暴风雪警报"),
            "03" to (2 to "大雨警报"),
            "04" to (2 to "洪水警报"),
            "05" to (2 to "暴风警报"),
            "06" to (2 to "大雪警报"),
            "07" to (2 to "波浪警报"),
            "08" to (2 to "高潮警报"),
            // Advisories (1)
            "10" to (1 to "大雨注意"),
            "12" to (1 to "大雪注意"),
            "13" to (1 to "风雪注意"),
            "14" to (1 to "雷电注意"),
            "15" to (1 to "强风注意"),
            "16" to (1 to "波浪注意"),
            "17" to (1 to "融雪注意"),
            "18" to (1 to "洪水注意"),
            "19" to (1 to "高潮注意"),
            "20" to (1 to "浓雾注意"),
            "21" to (1 to "干燥注意"),
            "22" to (1 to "雪崩注意"),
            "23" to (1 to "低温注意"),
            "24" to (1 to "霜冻注意"),
            "25" to (1 to "着冰注意"),
            "26" to (1 to "着雪注意"),
        )
    }
}
