package io.github.error404e2.hokkaido2027.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.error404e2.hokkaido2027.BuildConfig
import io.github.error404e2.hokkaido2027.data.AirportFlightsResponse
import io.github.error404e2.hokkaido2027.data.AppUpdater
import io.github.error404e2.hokkaido2027.data.AppVersionInfo
import io.github.error404e2.hokkaido2027.data.CityLiveWeather
import io.github.error404e2.hokkaido2027.data.CityWarningState
import io.github.error404e2.hokkaido2027.data.ExpenseEntry
import io.github.error404e2.hokkaido2027.data.FxState
import io.github.error404e2.hokkaido2027.data.HOKKAIDO_CAMS
import io.github.error404e2.hokkaido2027.data.InstallOutcome
import io.github.error404e2.hokkaido2027.data.ItineraryData
import io.github.error404e2.hokkaido2027.data.JrStatusResponse
import io.github.error404e2.hokkaido2027.data.LatestWeatherResponse
import io.github.error404e2.hokkaido2027.data.OpsWorkerResponse
import io.github.error404e2.hokkaido2027.data.PrefsStore
import io.github.error404e2.hokkaido2027.data.ThemeMode
import io.github.error404e2.hokkaido2027.data.TravelRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.math.round

data class MainUiState(
    val itinerary: ItineraryData = ItineraryData(),
    val checkedIds: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val selectedCityId: String = "sapporo",
    val selectedDaySection: String = "overview", // overview, day1..day12, checklist, budget
    val weather: LatestWeatherResponse? = null,
    val liveCities: Map<String, CityLiveWeather> = emptyMap(),
    val warnings: List<CityWarningState> = emptyList(),
    val jrStatus: JrStatusResponse? = null,
    val airportFlights: AirportFlightsResponse? = null,
    val opsWorker: OpsWorkerResponse? = null,
    val fx: FxState = FxState(),
    val resolvedCamUrls: Map<String, String> = emptyMap(),
    val camRefreshTick: Long = System.currentTimeMillis(),
    val isRefreshing: Boolean = false,
    val lastSyncedJst: String = "",
    val itineraryHotSynced: Boolean = false,
    val availableUpdate: AppVersionInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isCheckingUpdate: Boolean = false,
    val updateProgress: Float? = null,
    val downloadedApkPath: String? = null,
    val updateStatusMsg: String = "",
    val expenses: List<ExpenseEntry> = emptyList(),
    val ledgerWebhookUrl: String = "",
    val ledgerToken: String = "hokkaido2027",
    val ledgerPayers: List<String> = PrefsStore.DEFAULT_PAYERS,
    val isLedgerSyncing: Boolean = false,
    val ledgerStatusMsg: String = "",
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PrefsStore(application)
    private val repo = TravelRepository(application, prefs)

    private val _uiState = MutableStateFlow(
        MainUiState(
            checkedIds = prefs.loadCheckedIds(),
            themeMode = prefs.loadThemeMode(),
            selectedCityId = defaultCityByJstDate(),
            selectedDaySection = defaultSectionByJstDate(),
            fx = prefs.loadFx() ?: FxState(),
            expenses = repo.loadExpenses(),
            ledgerWebhookUrl = prefs.loadWebhookUrl(),
            ledgerToken = prefs.loadWebhookToken(),
            ledgerPayers = prefs.loadPayers(),
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val itinerary = repo.loadItinerary()
            _uiState.update { it.copy(itinerary = itinerary) }
            refreshAll(forceFx = false)
            refreshDynamicCams()
            checkAppUpdate(silent = true)
        }
    }

    fun refreshAll(forceFx: Boolean = true) {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            val itDef = async { repo.fetchRemoteItinerary() }
            val wDef = async { repo.fetchLatestWeather() }
            val jrDef = async { repo.fetchJrStatus() }
            val afDef = async { repo.fetchAirportFlights() }
            val opsDef = async { repo.fetchOpsWorker() }
            val liveDef = async { repo.fetchLiveCityWeather() }
            val warnDef = async { repo.fetchJmaWarnings() }
            val fxDef = async { repo.fetchFxRate(force = forceFx) }

            val remoteIt = itDef.await()
            val w = wDef.await()
            val jr = jrDef.await()
            val af = afDef.await()
            val ops = opsDef.await()
            val live = liveDef.await()
            val warn = warnDef.await()
            val fx = fxDef.await()

            val now = ZonedDateTime.now(ZoneId.of("Asia/Tokyo"))
            val stamp = "%02d:%02d JST".format(now.hour, now.minute)
            _uiState.update {
                it.copy(
                    itinerary = remoteIt ?: it.itinerary,
                    itineraryHotSynced = remoteIt != null || it.itineraryHotSynced,
                    weather = w ?: it.weather,
                    jrStatus = jr ?: it.jrStatus,
                    airportFlights = af ?: it.airportFlights,
                    opsWorker = ops,
                    liveCities = if (live.isNotEmpty()) live else it.liveCities,
                    warnings = if (warn.isNotEmpty()) warn else it.warnings,
                    fx = fx,
                    isRefreshing = false,
                    lastSyncedJst = stamp,
                )
            }
        }
    }

    fun checkAppUpdate(silent: Boolean = false) {
        if (_uiState.value.isCheckingUpdate) return
        _uiState.update {
            it.copy(
                isCheckingUpdate = true,
                updateStatusMsg = if (silent) it.updateStatusMsg else "正在检查新版 APK…",
            )
        }
        viewModelScope.launch {
            val result = runCatching { repo.checkAppUpdate(BuildConfig.VERSION_CODE) }
            result.onSuccess { info ->
                if (info != null) {
                    val suppressed = silent && info.versionCode <= prefs.loadIgnoredVersionCode()
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = info,
                            showUpdateDialog = !suppressed,
                            updateStatusMsg = if (suppressed) it.updateStatusMsg else "发现新版本 v${info.versionName}",
                            updateProgress = null,
                            downloadedApkPath = null,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = null,
                            updateStatusMsg = if (silent) it.updateStatusMsg else "当前已是最新版本 v${BuildConfig.VERSION_NAME}",
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        updateStatusMsg = if (silent) it.updateStatusMsg else "检查更新失败：${err.message ?: "网络异常"}",
                    )
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val info = _uiState.value.availableUpdate ?: return
        if (_uiState.value.updateProgress != null && _uiState.value.updateProgress!! < 1f) return
        _uiState.update { it.copy(updateProgress = 0f, updateStatusMsg = "正在下载 v${info.versionName}…") }
        viewModelScope.launch {
            val dlResult = runCatching {
                repo.downloadUpdateApk(info.apkUrl) { progress ->
                    _uiState.update { it.copy(updateProgress = progress) }
                }
            }
            dlResult.onSuccess { apkFile ->
                _uiState.update { it.copy(downloadedApkPath = apkFile.absolutePath, updateProgress = 1f) }
                launchInstaller(apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        updateProgress = null,
                        updateStatusMsg = "下载失败：${err.message ?: "请检查网络后重试"}",
                    )
                }
            }
        }
    }

    fun installDownloadedApk() {
        val path = _uiState.value.downloadedApkPath ?: return
        launchInstaller(File(path))
    }

    private fun launchInstaller(apkFile: File) {
        when (AppUpdater.installApk(getApplication(), apkFile)) {
            InstallOutcome.LAUNCHED -> {
                _uiState.update { it.copy(updateStatusMsg = "已调起系统安装器，请点击确认完成升级") }
            }
            InstallOutcome.NEED_PERMISSION -> {
                _uiState.update {
                    it.copy(updateStatusMsg = "请在系统设置中允许「北海道2027」安装未知应用，返回后点击「继续安装」")
                }
            }
            InstallOutcome.FAILED -> {
                _uiState.update { it.copy(updateStatusMsg = "调起安装器失败，请稍后重试") }
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun ignoreCurrentUpdate() {
        val code = _uiState.value.availableUpdate?.versionCode ?: return
        prefs.saveIgnoredVersionCode(code)
        _uiState.update {
            it.copy(
                showUpdateDialog = false,
                updateStatusMsg = "已忽略 v${it.availableUpdate?.versionName ?: ""}，仍可在下方手动检查",
            )
        }
    }

    // ==================== Travel Bookkeeping (Google Sheets Push) ====================

    fun saveLedgerConfig(url: String, token: String, payersRaw: String) {
        val cleanUrl = url.trim()
        val cleanToken = token.trim().ifEmpty { "hokkaido2027" }
        val payers = payersRaw.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            .ifEmpty { PrefsStore.DEFAULT_PAYERS }
        prefs.saveWebhookUrl(cleanUrl)
        prefs.saveWebhookToken(cleanToken)
        prefs.savePayers(payers)
        _uiState.update {
            it.copy(
                ledgerWebhookUrl = cleanUrl,
                ledgerToken = cleanToken,
                ledgerPayers = payers,
                ledgerStatusMsg = if (cleanUrl.isNotBlank()) "已保存记账脚本配置" else "已清空脚本链接（仅本地保存）",
            )
        }
    }

    fun testLedgerConnection(url: String, token: String) {
        _uiState.update { it.copy(isLedgerSyncing = true, ledgerStatusMsg = "正在测试表格连接…") }
        viewModelScope.launch {
            val res = repo.testLedgerWebhook(url, token)
            _uiState.update {
                it.copy(
                    isLedgerSyncing = false,
                    ledgerStatusMsg = res.fold(
                        onSuccess = { msg -> "✓ $msg" },
                        onFailure = { e -> "连接失败：${e.message ?: "请检查 URL 与部署权限"}" },
                    ),
                )
            }
        }
    }

    fun addExpense(
        name: String,
        date: String,
        payer: String,
        currency: String,
        amount: Double,
        cashback: Double,
        splitCount: Int,
        status: String,
    ) {
        val fx = _uiState.value.fx
        val jpyRate = fx.cnyToJpy.coerceAtLeast(1.0)
        val hkdRate = fx.cnyToHkd.coerceAtLeast(0.5)
        val cleanAmt = round2(amount)
        val cleanCb = round2(cashback.coerceAtLeast(0.0))

        val cnyAmt = when (currency) {
            "JPY" -> round2(cleanAmt / jpyRate)
            "HKD" -> round2(cleanAmt / hkdRate)
            else -> cleanAmt
        }
        val hkdText = if (currency == "HKD") formatCompactNum(cleanAmt) else "无"
        val jpyText = if (currency == "JPY") formatCompactNum(cleanAmt) else "无"
        val perPersonText = if (splitCount > 1) {
            val per = round2(((cnyAmt - cleanCb).coerceAtLeast(0.0)) / splitCount.toDouble())
            "每人${"%.2f".format(per)}"
        } else {
            "无"
        }

        val todayJst = LocalDate.now(ZoneId.of("Asia/Tokyo"))
        val defaultDate = "${todayJst.year}/${todayJst.monthValue}/${todayJst.dayOfMonth}"
        val entry = ExpenseEntry(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            date = date.trim().ifEmpty { defaultDate },
            payer = payer.trim().ifEmpty { _uiState.value.ledgerPayers.firstOrNull() ?: "安" },
            currency = currency,
            amount = cleanAmt,
            cnyAmount = cnyAmt,
            hkdText = hkdText,
            jpyText = jpyText,
            cashback = cleanCb,
            splitCount = splitCount,
            perPersonText = perPersonText,
            status = status.trim().ifEmpty { "待结" },
            fxRateUsed = if (currency == "HKD") hkdRate else jpyRate,
            synced = false,
            createdAtMs = System.currentTimeMillis(),
        )

        val nextList = listOf(entry) + _uiState.value.expenses
        repo.saveExpenses(nextList)
        val url = _uiState.value.ledgerWebhookUrl
        val token = _uiState.value.ledgerToken
        _uiState.update {
            it.copy(
                expenses = nextList,
                ledgerStatusMsg = if (url.isBlank()) "已保存到手机本地（配置脚本后可一键推送）" else "正在推送到谷歌表格…",
            )
        }

        if (url.isNotBlank()) {
            pushSingleEntry(entry, url, token)
        }
    }

    fun retryExpense(id: String) {
        val url = _uiState.value.ledgerWebhookUrl
        if (url.isBlank()) {
            _uiState.update { it.copy(ledgerStatusMsg = "请先点击右上角「配置」填写 Apps Script 链接") }
            return
        }
        val entry = _uiState.value.expenses.find { it.id == id } ?: return
        if (entry.synced) return
        _uiState.update { it.copy(ledgerStatusMsg = "正在重试推送「${entry.name}」…") }
        pushSingleEntry(entry, url, _uiState.value.ledgerToken)
    }

    fun syncPendingExpenses() {
        val url = _uiState.value.ledgerWebhookUrl
        if (url.isBlank()) {
            _uiState.update { it.copy(ledgerStatusMsg = "请先点击右上角「配置」填写 Apps Script 链接") }
            return
        }
        val pending = _uiState.value.expenses.filter { !it.synced }.sortedBy { it.createdAtMs }
        if (pending.isEmpty()) {
            _uiState.update { it.copy(ledgerStatusMsg = "所有账单均已同步") }
            return
        }
        val token = _uiState.value.ledgerToken
        _uiState.update { it.copy(isLedgerSyncing = true, ledgerStatusMsg = "正在补推 ${pending.size} 笔账单…") }
        viewModelScope.launch {
            var okCount = 0
            var failMsg = ""
            for (item in pending) {
                val res = repo.pushLedgerEntry(url, token, item)
                res.onSuccess { row ->
                    okCount += 1
                    markExpenseSynced(item.id, row)
                }.onFailure { err ->
                    failMsg = err.message ?: "网络异常"
                    markExpenseError(item.id, failMsg)
                }
            }
            _uiState.update {
                it.copy(
                    isLedgerSyncing = false,
                    ledgerStatusMsg = if (failMsg.isEmpty()) {
                        "✓ 已成功补推 $okCount 笔到谷歌表格"
                    } else {
                        "已推送 $okCount/${pending.size} 笔，失败原因：$failMsg"
                    },
                )
            }
        }
    }

    fun deleteLocalExpense(id: String) {
        val next = _uiState.value.expenses.filterNot { it.id == id }
        repo.saveExpenses(next)
        _uiState.update { it.copy(expenses = next, ledgerStatusMsg = "已从手机本地记录移除") }
    }

    private fun pushSingleEntry(entry: ExpenseEntry, url: String, token: String) {
        _uiState.update { it.copy(isLedgerSyncing = true) }
        viewModelScope.launch {
            val res = repo.pushLedgerEntry(url, token, entry)
            res.onSuccess { row ->
                markExpenseSynced(entry.id, row)
                val rowDesc = if (row > 0) "第 $row 行" else "已去重跳过"
                _uiState.update {
                    it.copy(
                        isLedgerSyncing = false,
                        ledgerStatusMsg = "✓ 已推送「${entry.name}」到工作表1（$rowDesc）",
                    )
                }
            }.onFailure { err ->
                val msg = err.message ?: "网络异常"
                markExpenseError(entry.id, msg)
                _uiState.update {
                    it.copy(
                        isLedgerSyncing = false,
                        ledgerStatusMsg = "已存本地，推送失败：$msg（可稍后重试）",
                    )
                }
            }
        }
    }

    private fun markExpenseSynced(id: String, row: Int) {
        val next = _uiState.value.expenses.map {
            if (it.id == id) it.copy(synced = true, sheetRow = if (row > 0) row else it.sheetRow, syncError = "") else it
        }
        repo.saveExpenses(next)
        _uiState.update { it.copy(expenses = next) }
    }

    private fun markExpenseError(id: String, msg: String) {
        val next = _uiState.value.expenses.map {
            if (it.id == id) it.copy(syncError = msg) else it
        }
        repo.saveExpenses(next)
        _uiState.update { it.copy(expenses = next) }
    }

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0

    private fun formatCompactNum(v: Double): String {
        val r = round2(v)
        return if (r == r.toLong().toDouble()) r.toLong().toString() else "%.2f".format(r)
    }

    fun refreshCams() {
        _uiState.update { it.copy(camRefreshTick = System.currentTimeMillis()) }
        refreshDynamicCams()
    }

    private fun refreshDynamicCams() {
        viewModelScope.launch {
            val updates = mutableMapOf<String, String>()
            HOKKAIDO_CAMS.filter { it.jmaVolcamUrl != null }.forEach { cam ->
                repo.resolveJmaVolcamUrl(cam)?.let { url -> updates[cam.id] = url }
            }
            if (updates.isNotEmpty()) {
                _uiState.update { it.copy(resolvedCamUrls = it.resolvedCamUrls + updates) }
            }
        }
    }

    fun selectCity(cityId: String) {
        _uiState.update { it.copy(selectedCityId = cityId) }
    }

    fun selectDaySection(section: String) {
        _uiState.update { it.copy(selectedDaySection = section) }
    }

    fun toggleChecklist(id: String) {
        val next = _uiState.value.checkedIds.toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs.saveCheckedIds(next)
        _uiState.update { it.copy(checkedIds = next) }
    }

    fun cycleTheme() {
        val next = when (_uiState.value.themeMode) {
            ThemeMode.AUTO -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.AUTO
        }
        prefs.saveThemeMode(next)
        _uiState.update { it.copy(themeMode = next) }
    }

    private fun defaultCityByJstDate(): String {
        val today = LocalDate.now(ZoneId.of("Asia/Tokyo"))
        return when (today.toString()) {
            "2027-01-11", "2027-01-12" -> "hakodate"
            "2027-01-13" -> "noboribetsu"
            "2027-01-14", "2027-01-15", "2027-01-16" -> "sapporo"
            "2027-01-17" -> "wakkanai"
            "2027-01-18", "2027-01-19" -> "asahikawa"
            else -> "sapporo"
        }
    }

    private fun defaultSectionByJstDate(): String {
        val today = LocalDate.now(ZoneId.of("Asia/Tokyo"))
        val start = LocalDate.of(2027, 1, 10)
        val end = LocalDate.of(2027, 1, 21)
        if (!today.isBefore(start) && !today.isAfter(end)) {
            val dayNum = (today.toEpochDay() - start.toEpochDay()).toInt() + 1
            return "day$dayNum"
        }
        return "overview"
    }
}
