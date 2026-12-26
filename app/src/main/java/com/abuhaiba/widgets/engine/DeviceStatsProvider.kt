package com.abuhaiba.widgets.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat

data class DeviceStats(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val storageUsedPercent: Int,
    val storageFreeGb: Int,
    val storageTotalGb: Int,
    val ramUsedPercent: Int,
    val ramFreeGb: Int,
    val bluetoothConnectedName: String?,
    val hasBluetoothPermission: Boolean,
    val stepsToday: Int,
    val hasStepsPermission: Boolean
)

object DeviceStatsProvider {

    @SuppressLint("MissingPermission")
    fun collect(context: Context, stepsToday: Int): DeviceStats {
        // 1. Battery
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 80
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        // 2. Internal Storage
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.totalBytes.coerceAtLeast(1L)
        val freeBytes = stat.availableBytes.coerceAtLeast(0L)
        val usedPct = (((totalBytes - freeBytes).toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val freeGb = (freeBytes / (1024L * 1024L * 1024L)).toInt()
        val totalGb = (totalBytes / (1024L * 1024L * 1024L)).toInt()

        // 3. RAM
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRam = mi.totalMem.coerceAtLeast(1L)
        val availRam = mi.availMem.coerceAtLeast(0L)
        val ramUsedPct = (((totalRam - availRam).toDouble() / totalRam.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val ramFreeGb = ((availRam + 512L * 1024L * 1024L) / (1024L * 1024L * 1024L)).toInt().coerceAtLeast(1)

        // 4. Bluetooth Audio
        val hasBtPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        var btName: String? = null
        if (hasBtPerm) {
            runCatching {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter = bm?.adapter
                if (adapter?.isEnabled == true) {
                    val a2dpState = adapter.getProfileConnectionState(BluetoothProfile.A2DP)
                    val hsState = adapter.getProfileConnectionState(BluetoothProfile.HEADSET)
                    if (a2dpState == BluetoothProfile.STATE_CONNECTED || hsState == BluetoothProfile.STATE_CONNECTED) {
                        btName = adapter.bondedDevices?.firstOrNull()?.name ?: "جهاز صوتي متصل"
                    }
                }
            }
        }

        // 5. Steps permission
        val hasStepsPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

        return DeviceStats(
            batteryPercent = batteryPct,
            isCharging = charging,
            storageUsedPercent = usedPct,
            storageFreeGb = freeGb,
            storageTotalGb = totalGb,
            ramUsedPercent = ramUsedPct,
            ramFreeGb = ramFreeGb,
            bluetoothConnectedName = btName,
            hasBluetoothPermission = hasBtPerm,
            stepsToday = stepsToday.coerceAtLeast(0),
            hasStepsPermission = hasStepsPerm
        )
    }
}
