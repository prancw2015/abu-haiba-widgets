package com.abuhaiba.widgets

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abuhaiba.widgets.data.ThemeMode
import com.abuhaiba.widgets.data.WidgetRepository
import com.abuhaiba.widgets.data.WidgetTemplateId
import com.abuhaiba.widgets.engine.WeatherEngine
import com.abuhaiba.widgets.ui.screens.SettingsScreen
import com.abuhaiba.widgets.ui.screens.WallpapersScreen
import com.abuhaiba.widgets.ui.screens.WidgetEditorScreen
import com.abuhaiba.widgets.ui.screens.WidgetsGalleryScreen
import com.abuhaiba.widgets.ui.theme.AbuHaibaWidgetsTheme
import com.abuhaiba.widgets.updater.AppUpdateInfo
import com.abuhaiba.widgets.updater.AppUpdater
import com.abuhaiba.widgets.updater.InstallLaunchResult
import com.abuhaiba.widgets.updater.UpdateCheckJobService
import com.abuhaiba.widgets.updater.UpdateCheckState
import com.abuhaiba.widgets.updater.UpdateNotifier
import com.abuhaiba.widgets.widget.WidgetUpdater
import kotlinx.coroutines.launch
import java.io.File

private enum class MainTab(val labelAr: String, val icon: ImageVector) {
    WIDGETS("الويدجت", Icons.Rounded.GridView),
    WALLPAPERS("الخلفيات", Icons.Rounded.Wallpaper),
    DEVELOPER("المطور", Icons.Rounded.Person)
}

class MainActivity : ComponentActivity() {

    private val openUpdateSignal = mutableStateOf(false)
    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        UpdateCheckJobService.schedule(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        handleIntent(intent)

        val repo = (application as WidgetsApp).repository

        setContent {
            val settings by repo.globalSettings.collectAsStateWithLifecycle()
            AbuHaibaWidgetsTheme(themeMode = settings.themeMode) {
                WidgetsRoot(
                    repo = repo,
                    openUpdateSignal = openUpdateSignal.value,
                    onConsumeUpdateSignal = { openUpdateSignal.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        val repo = (application as WidgetsApp).repository
        val pendingPath = repo.globalSettings.value.pendingUpdateApkPath ?: return
        val file = File(pendingPath)
        if (file.exists() && AppUpdater.canInstallPackages(this)) {
            repo.updateGlobal { it.copy(pendingUpdateApkPath = null, pendingUpdateVersion = null) }
            AppUpdater.launchInstaller(this, file)
            UpdateNotifier.clear(this)
        }
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateNotifier.EXTRA_OPEN_UPDATE, false) == true) {
            openUpdateSignal.value = true
            intent.removeExtra(UpdateNotifier.EXTRA_OPEN_UPDATE)
        }
    }
}

@Composable
private fun WidgetsRoot(
    repo: WidgetRepository,
    openUpdateSignal: Boolean,
    onConsumeUpdateSignal: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by repo.globalSettings.collectAsStateWithLifecycle()
    val templateConfigs by repo.templateConfigs.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.WIDGETS) }
    var editingTemplate by rememberSaveable { mutableStateOf<WidgetTemplateId?>(null) }
    var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
    var dismissUpdateDialog by rememberSaveable { mutableStateOf(false) }

    fun checkUpdates(manual: Boolean) {
        if (updateState is UpdateCheckState.Checking || updateState is UpdateCheckState.Downloading) return
        if (manual) UpdateNotifier.resetLastNotified(context)
        scope.launch {
            updateState = UpdateCheckState.Checking
            AppUpdater.checkForUpdate(BuildConfig.VERSION_NAME)
                .onSuccess { info ->
                    if (info != null) {
                        val cached = AppUpdater.getCachedVerifiedApk(context, info)
                        updateState = if (cached != null) {
                            UpdateCheckState.ReadyToInstall(info, cached)
                        } else {
                            UpdateCheckState.Available(info)
                        }
                        if (!manual) UpdateNotifier.showUpdateAvailable(context, info)
                        else Toast.makeText(context, "يتوفر تحديث جديد: ${info.versionName}", Toast.LENGTH_SHORT).show()
                    } else {
                        UpdateNotifier.clear(context)
                        updateState = UpdateCheckState.UpToDate
                        if (manual) Toast.makeText(context, "لديك أحدث إصدار (${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                    }
                }
                .onFailure { err ->
                    updateState = UpdateCheckState.Error(err.localizedMessage ?: "تعذر التحقق من التحديثات")
                }
        }
    }

    fun startUpdate(info: AppUpdateInfo) {
        if (updateState is UpdateCheckState.Downloading) return
        scope.launch {
            updateState = UpdateCheckState.Downloading(info, 0f, "جاري بدء التنزيل...")
            AppUpdater.downloadAndInstall(context, info) { pct, detail ->
                updateState = UpdateCheckState.Downloading(info, pct, detail)
            }.onSuccess { (apkFile, res) ->
                updateState = UpdateCheckState.ReadyToInstall(info, apkFile)
                if (res == InstallLaunchResult.NEED_PERMISSION) {
                    repo.updateGlobal { it.copy(pendingUpdateApkPath = apkFile.absolutePath, pendingUpdateVersion = info.versionName) }
                } else {
                    UpdateNotifier.clear(context)
                }
            }.onFailure { err ->
                updateState = UpdateCheckState.Error(err.localizedMessage ?: "فشل تنزيل التحديث")
            }
        }
    }

    LaunchedEffect(Unit) {
        WeatherEngine.refreshWeather(context, settings)
        WidgetUpdater.updateAllWidgets(context)
        checkUpdates(manual = false)
    }

    LaunchedEffect(openUpdateSignal) {
        if (openUpdateSignal) {
            currentTab = MainTab.DEVELOPER
            editingTemplate = null
            dismissUpdateDialog = false
            checkUpdates(manual = true)
            onConsumeUpdateSignal()
        }
    }

    BackHandler(enabled = editingTemplate != null || currentTab != MainTab.WIDGETS) {
        if (editingTemplate != null) {
            editingTemplate = null
        } else {
            currentTab = MainTab.WIDGETS
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1F1435),
                        Color(0xFF101326),
                        Color(0xFF0A0D18)
                    )
                )
            )
            .statusBarsPadding()
    ) {
        val activeEdit = editingTemplate
        if (activeEdit != null) {
            WidgetEditorScreen(
                initialConfig = repo.getTemplateConfig(activeEdit),
                settings = settings,
                isConfiguringExistingSlot = false,
                onBack = { editingTemplate = null },
                onSaveTemplate = { cfg ->
                    repo.saveTemplateConfig(cfg)
                    WidgetUpdater.updateAllWidgets(context)
                }
            )
        } else {
            when (currentTab) {
                MainTab.WIDGETS -> WidgetsGalleryScreen(
                    settings = settings,
                    templateConfigs = templateConfigs,
                    getDefaultConfig = WidgetRepository::defaultConfigFor,
                    onToggleFavorite = { tid ->
                        repo.updateGlobal { s ->
                            val favs = s.favorites.toMutableSet()
                            if (!favs.add(tid.name)) favs.remove(tid.name)
                            s.copy(favorites = favs)
                        }
                    },
                    onToggleTheme = {
                        val next = when (settings.themeMode) {
                            ThemeMode.DARK -> ThemeMode.LIGHT
                            ThemeMode.LIGHT -> ThemeMode.SCHEDULED
                            ThemeMode.SCHEDULED -> ThemeMode.SYSTEM
                            ThemeMode.SYSTEM -> ThemeMode.DARK
                        }
                        repo.updateGlobal { it.copy(themeMode = next) }
                    },
                    onSelectTemplate = { tid -> editingTemplate = tid }
                )

                MainTab.WALLPAPERS -> WallpapersScreen(
                    settings = settings,
                    onSelectPreviewWallpaper = { wpId ->
                        repo.updateGlobal { it.copy(previewWallpaperId = wpId, customPreviewWallpaperPath = null) }
                    },
                    onPickCustomBackdrop = { uriStr ->
                        repo.updateGlobal { it.copy(customPreviewWallpaperPath = uriStr) }
                    }
                )

                MainTab.DEVELOPER -> SettingsScreen(
                    settings = settings,
                    updateState = updateState,
                    onCheckAppUpdate = { checkUpdates(manual = true) },
                    onStartAppUpdate = { startUpdate(it) },
                    onInstallReadyUpdate = { file -> AppUpdater.launchInstaller(context, file) },
                    onCancelAppUpdate = { AppUpdater.cancelDownload() },
                    onSelectCity = { city ->
                        repo.updateGlobal {
                            it.copy(
                                cityNameAr = city.nameAr,
                                countryNameAr = city.countryAr,
                                latitude = city.lat,
                                longitude = city.lon,
                                calcMethod = city.method
                            )
                        }
                        scope.launch {
                            WeatherEngine.refreshWeather(context, repo.globalSettings.value)
                            WidgetUpdater.updateAllWidgets(context)
                        }
                    },
                    onSelectCalcMethod = { m ->
                        repo.updateGlobal { it.copy(calcMethod = m) }
                        WidgetUpdater.updateAllWidgets(context)
                    },
                    onThemeChanged = { mode -> repo.updateGlobal { it.copy(themeMode = mode) } },
                    onExportBackupJson = { repo.exportBackupJson() },
                    onImportBackupJson = { json ->
                        val ok = repo.importBackupJson(json)
                        if (ok) WidgetUpdater.updateAllWidgets(context)
                        ok
                    }
                )
            }

            // Frosted Glass Floating Pill Bottom Dock
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(34.dp),
                color = Color(0xD91A1629),
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = if (selected) Color(0xFF6D28D9) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { currentTab = tab }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.labelAr,
                                    tint = if (selected) Color.White else Color(0xFFC4BEDA),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color(0xFFC4BEDA)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val avail = updateState as? UpdateCheckState.Available
    val ready = updateState as? UpdateCheckState.ReadyToInstall
    val info = avail?.info ?: ready?.info
    if (info != null && !dismissUpdateDialog) {
        AlertDialog(
            onDismissRequest = { dismissUpdateDialog = true },
            title = { Text("يتوفر تحديث جديد (${info.versionName})") },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())
                ) {
                    Text(info.releaseNotes, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    dismissUpdateDialog = true
                    currentTab = MainTab.DEVELOPER
                    if (ready != null) AppUpdater.launchInstaller(context, ready.apkFile) else startUpdate(info)
                }) { Text(if (ready != null) "تثبيت الآن" else "تحديث الآن") }
            },
            dismissButton = {
                TextButton(onClick = { dismissUpdateDialog = true }) { Text("لاحقاً") }
            }
        )
    }
}
