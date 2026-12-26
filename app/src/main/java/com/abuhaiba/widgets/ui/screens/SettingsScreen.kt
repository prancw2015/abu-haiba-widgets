package com.abuhaiba.widgets.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abuhaiba.widgets.BuildConfig
import com.abuhaiba.widgets.data.AppGlobalSettings
import com.abuhaiba.widgets.data.CityPreset
import com.abuhaiba.widgets.data.CityPresets
import com.abuhaiba.widgets.data.PrayerCalcMethod
import com.abuhaiba.widgets.data.ThemeMode
import com.abuhaiba.widgets.media.WidgetsMediaListener
import com.abuhaiba.widgets.ui.theme.TealPrimary
import com.abuhaiba.widgets.updater.AppUpdateInfo
import com.abuhaiba.widgets.updater.UpdateCheckState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppGlobalSettings,
    updateState: UpdateCheckState,
    onCheckAppUpdate: () -> Unit,
    onStartAppUpdate: (AppUpdateInfo) -> Unit,
    onInstallReadyUpdate: (File) -> Unit,
    onCancelAppUpdate: () -> Unit,
    onSelectCity: (CityPreset) -> Unit,
    onSelectCalcMethod: (PrayerCalcMethod) -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Boolean
) {
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "تم تصدير النسخة الاحتياطية بنجاح", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            val ok = text != null && onImportBackupJson(text)
            Toast.makeText(
                context,
                if (ok) "تم استيراد الإعدادات بنجاح" else "ملف النسخة الاحتياطية غير صالح",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        Toast.makeText(context, "تم تحديث الصلاحيات", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("الإعدادات والمطور", style = MaterialTheme.typography.headlineMedium) }

        // 1. In-App Online Updater
        item {
            SettingsCard("تحديث التطبيق أونلاين") {
                Text("الإصدار الحالي: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val subtitle = when (updateState) {
                    UpdateCheckState.Idle -> "فحص تلقائي وإشعارات كل 12 ساعة من GitHub"
                    UpdateCheckState.Checking -> "جاري التحقق من وجود تحديث..."
                    UpdateCheckState.UpToDate -> "لديك أحدث إصدار متاح"
                    is UpdateCheckState.Available -> "يتوفر الإصدار ${updateState.info.versionName} الآن!"
                    is UpdateCheckState.ReadyToInstall -> "تم تنزيل الإصدار ${updateState.info.versionName} — جاهز للتثبيت"
                    is UpdateCheckState.Downloading -> updateState.detail
                    is UpdateCheckState.Error -> updateState.message
                }
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                when (updateState) {
                    is UpdateCheckState.Downloading -> {
                        LinearProgressIndicator(
                            progress = { (updateState.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = TealPrimary
                        )
                        OutlinedButton(onClick = onCancelAppUpdate, modifier = Modifier.fillMaxWidth()) {
                            Text("إلغاء التنزيل")
                        }
                    }
                    is UpdateCheckState.ReadyToInstall -> {
                        Button(onClick = { onInstallReadyUpdate(updateState.apkFile) }, modifier = Modifier.fillMaxWidth()) {
                            Text("تثبيت الآن (${updateState.info.versionName})")
                        }
                    }
                    is UpdateCheckState.Available -> {
                        Text(updateState.info.releaseNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { onStartAppUpdate(updateState.info) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحديث الآن (${updateState.info.versionName})")
                        }
                    }
                    else -> {
                        Button(
                            onClick = onCheckAppUpdate,
                            enabled = updateState !is UpdateCheckState.Checking,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (updateState is UpdateCheckState.Checking) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("جاري الفحص...")
                            } else {
                                Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("التحقق من وجود تحديثات")
                            }
                        }
                    }
                }
            }
        }

        // 2. City & Prayer Calculation
        item {
            SettingsCard("المدينة ومواقيت الصلاة (أوفلاين)") {
                Text("المدينة الحالية: ${settings.cityNameAr} (${settings.countryNameAr})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CityPresets.list.forEach { city ->
                        FilterChip(
                            selected = settings.cityNameAr == city.nameAr,
                            onClick = { onSelectCity(city) },
                            label = { Text(city.nameAr) }
                        )
                    }
                }
                Text("طريقة الحساب الفلكي", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PrayerCalcMethod.entries.forEach { method ->
                        FilterChip(
                            selected = settings.calcMethod == method,
                            onClick = { onSelectCalcMethod(method) },
                            label = { Text(method.labelAr) }
                        )
                    }
                }
            }
        }

        // 3. Theme
        item {
            SettingsCard("المظهر") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeChanged(mode) },
                            label = { Text(mode.labelAr) }
                        )
                    }
                }
                if (settings.themeMode == ThemeMode.SCHEDULED) {
                    Text(
                        "يتحوّل تلقائياً إلى الفاتح من 06:00 صباحاً وإلى الداكن من 06:00 مساءً.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Permissions & Backup
        item {
            SettingsCard("الصلاحيات والنسخ الاحتياطي") {
                OutlinedButton(
                    onClick = {
                        val perms = mutableListOf<String>()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) perms.add(Manifest.permission.BLUETOOTH_CONNECT)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) perms.add(Manifest.permission.ACTIVITY_RECOGNITION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) perms.add(Manifest.permission.POST_NOTIFICATIONS)
                        if (perms.isNotEmpty()) permLauncher.launch(perms.toTypedArray())
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تفعيل صلاحيات البلوتوث والخطوات والإشعارات")
                }

                val mediaEnabled = WidgetsMediaListener.isListenerEnabled(context)
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (mediaEnabled) "قراءة الميديا مفعّلة ✓" else "تفعيل قراءة الميديا لويدجت المشغّل")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("abu_haiba_widgets_backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تصدير")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("استيراد")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
