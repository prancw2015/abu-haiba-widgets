package com.abuhaiba.widgets.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.abuhaiba.widgets.data.WidgetRepository

class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val repo = WidgetRepository(context)
        when (action) {
            ACTION_TASBIH_INC -> {
                repo.updateGlobal { it.copy(tasbihCount = it.tasbihCount + 1) }
            }
            ACTION_TASBIH_RESET -> {
                repo.updateGlobal { it.copy(tasbihCount = 0) }
            }
            ACTION_NEXT_ZIKR -> {
                repo.updateGlobal { it.copy(zikrIndex = it.zikrIndex + 1) }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                WidgetRefreshJobService.schedule(context)
            }
        }
        WidgetUpdater.updateAllWidgets(context)
    }

    companion object {
        const val ACTION_TICK = "com.abuhaiba.widgets.ACTION_TICK"
        const val ACTION_TASBIH_INC = "com.abuhaiba.widgets.ACTION_TASBIH_INC"
        const val ACTION_TASBIH_RESET = "com.abuhaiba.widgets.ACTION_TASBIH_RESET"
        const val ACTION_NEXT_ZIKR = "com.abuhaiba.widgets.ACTION_NEXT_ZIKR"
        const val ACTION_REFRESH_ALL = "com.abuhaiba.widgets.ACTION_REFRESH_ALL"
    }
}
