package io.github.error404e2.hokkaido2027

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.error404e2.hokkaido2027.data.ThemeMode
import io.github.error404e2.hokkaido2027.ui.screens.CamsScreen
import io.github.error404e2.hokkaido2027.ui.screens.ItineraryScreen
import io.github.error404e2.hokkaido2027.ui.screens.ToolkitScreen
import io.github.error404e2.hokkaido2027.ui.screens.TransitScreen
import io.github.error404e2.hokkaido2027.ui.screens.WeatherScreen
import io.github.error404e2.hokkaido2027.ui.theme.HokkaidoTheme
import io.github.error404e2.hokkaido2027.viewmodel.MainViewModel

private data class NavTab(val title: String, val icon: ImageVector)

private val TABS = listOf(
    NavTab("行程", Icons.Rounded.CalendarMonth),
    NavTab("天气", Icons.Rounded.WbSunny),
    NavTab("交通", Icons.Rounded.Train),
    NavTab("监控", Icons.Rounded.Videocam),
    NavTab("工具", Icons.Rounded.Build),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            HokkaidoTheme(themeMode = state.themeMode) {
                HokkaidoApp(vm = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HokkaidoApp(vm: MainViewModel) {
    val state by vm.uiState.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) }

    val themeIcon = when (state.themeMode) {
        ThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("北海道 2027 · ${TABS[activeTab].title}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        val sub = if (state.lastSyncedJst.isNotBlank()) "已同步 ${state.lastSyncedJst}" else "离线行程就绪 · 正在同步实况"
                        Text(sub, fontSize = 10.sp, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                actions = {
                    if (state.isRefreshing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.padding(end = 8.dp).size(18.dp),
                        )
                    } else {
                        IconButton(onClick = {
                            vm.refreshAll(forceFx = true)
                            vm.refreshCams()
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                        }
                    }
                    IconButton(onClick = { vm.cycleTheme() }) {
                        Icon(themeIcon, contentDescription = "切换主题")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                TABS.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 11.sp) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (activeTab) {
                0 -> ItineraryScreen(
                    state = state,
                    onSelectSection = vm::selectDaySection,
                    onToggleChecklist = vm::toggleChecklist,
                )
                1 -> WeatherScreen(
                    state = state,
                    onSelectCity = vm::selectCity,
                )
                2 -> TransitScreen(state = state)
                3 -> CamsScreen(
                    state = state,
                    onRefreshCams = vm::refreshCams,
                )
                4 -> ToolkitScreen(
                    state = state,
                    onCheckUpdate = { vm.checkAppUpdate(silent = false) },
                    onAddExpense = vm::addExpense,
                    onSyncPending = vm::syncPendingExpenses,
                    onRetryExpense = vm::retryExpense,
                    onDeleteExpense = vm::deleteLocalExpense,
                    onSaveLedgerConfig = vm::saveLedgerConfig,
                    onTestLedgerConnection = vm::testLedgerConnection,
                )
            }
        }
    }

    val updateInfo = state.availableUpdate
    if (state.showUpdateDialog && updateInfo != null) {
        val downloading = state.updateProgress != null && state.updateProgress!! < 1f
        val hasDownloaded = state.downloadedApkPath != null
        AlertDialog(
            onDismissRequest = { if (!downloading) vm.dismissUpdateDialog() },
            title = { Text("发现新版本 v${updateInfo.versionName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (updateInfo.notes.isNotBlank()) {
                        Text(updateInfo.notes, fontSize = 13.sp)
                    }
                    state.updateProgress?.let { p ->
                        LinearProgressIndicator(
                            progress = { p.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                        )
                        Text("下载进度：${(p * 100).toInt()}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (state.updateStatusMsg.isNotBlank()) {
                        Text(
                            state.updateStatusMsg,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "注：下载完成后需在 Android 系统安装器点一次「更新/安装」确认。",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = {
                        if (hasDownloaded) vm.installDownloadedApk()
                        else vm.downloadAndInstallUpdate()
                    },
                ) {
                    Text(if (downloading) "下载中…" else if (hasDownloaded) "继续安装" else "立即更新")
                }
            },
            dismissButton = {
                androidx.compose.foundation.layout.Row {
                    TextButton(
                        enabled = !downloading,
                        onClick = { vm.ignoreCurrentUpdate() },
                    ) {
                        Text("忽略此版")
                    }
                    TextButton(
                        enabled = !downloading,
                        onClick = { vm.dismissUpdateDialog() },
                    ) {
                        Text("稍后")
                    }
                }
            },
        )
    }
}
