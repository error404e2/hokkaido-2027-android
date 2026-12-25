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
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = info,
                            showUpdateDialog = true,
                            updateStatusMsg = "发现新版本 v${info.versionName}",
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
