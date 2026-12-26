package com.abuhaiba.widgets.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.abuhaiba.widgets.R
import com.abuhaiba.widgets.WidgetConfigActivity
import com.abuhaiba.widgets.data.WidgetRepository
import com.abuhaiba.widgets.data.WidgetSlotSize
import com.abuhaiba.widgets.data.WidgetTemplateId
import com.abuhaiba.widgets.renderer.WidgetRenderer

object WidgetUpdater {

    fun updateSingleWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        defaultSlot: WidgetSlotSize
    ) {
        val repo = WidgetRepository(context)
        val settings = repo.globalSettings.value
        val cfg = repo.getWidgetConfig(appWidgetId)

        val options: Bundle = manager.getAppWidgetOptions(appWidgetId)
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 3.0f)

        val rawW = if (minW > 40) (minW * density).toInt() else defaultSlot.defaultW
        val rawH = if (minH > 40) (minH * density).toInt() else defaultSlot.defaultH

        // Cap bitmap size safely below Android RemoteViews Binder transaction limit
        val maxPixels = 760
        val scale = if (maxOf(rawW, rawH) > maxPixels) maxPixels.toFloat() / maxOf(rawW, rawH) else 1f
        val w = (rawW * scale).toInt().coerceIn(200, 760)
        val h = (rawH * scale).toInt().coerceIn(140, 760)

        val bmp = WidgetRenderer.renderBitmap(context, cfg, settings, w, h)
        val views = RemoteViews(context.packageName, R.layout.widget_host_layout)
        views.setImageViewBitmap(R.id.widget_image, bmp)

        // Default click opens WidgetConfigActivity to customize this widget
        val configPi = PendingIntent.getActivity(
            context,
            appWidgetId,
            Intent(context, WidgetConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val zoneIds = listOf(
            R.id.zone_top_left,
            R.id.zone_top_right,
            R.id.zone_left,
            R.id.zone_center,
            R.id.zone_right
        )
        zoneIds.forEach { id -> views.setOnClickPendingIntent(id, configPi) }

        // Special interactive home-screen zones
        when (cfg.templateId) {
            WidgetTemplateId.ISLAMIC_TASBIH -> {
                val incPi = actionBroadcast(context, WidgetActionReceiver.ACTION_TASBIH_INC, appWidgetId * 10 + 1)
                val resetPi = actionBroadcast(context, WidgetActionReceiver.ACTION_TASBIH_RESET, appWidgetId * 10 + 2)
                views.setOnClickPendingIntent(R.id.zone_center, incPi)
                views.setOnClickPendingIntent(R.id.zone_right, incPi)
                views.setOnClickPendingIntent(R.id.zone_left, resetPi)
            }
            WidgetTemplateId.ISLAMIC_AZKAR -> {
                val nextZikrPi = actionBroadcast(context, WidgetActionReceiver.ACTION_NEXT_ZIKR, appWidgetId * 10 + 3)
                views.setOnClickPendingIntent(R.id.zone_left, nextZikrPi)
                views.setOnClickPendingIntent(R.id.zone_center, nextZikrPi)
                views.setOnClickPendingIntent(R.id.zone_right, nextZikrPi)
            }
            WidgetTemplateId.FAMILY_LAUNCHER -> {
                launchPackagePi(context, "com.abuhaiba.saver", appWidgetId * 10 + 4)?.let {
                    views.setOnClickPendingIntent(R.id.zone_left, it)
                }
                launchPackagePi(context, "com.abuhaiba.player", appWidgetId * 10 + 5)?.let {
                    views.setOnClickPendingIntent(R.id.zone_center, it)
                }
                launchPackagePi(context, "com.quickbeam.share", appWidgetId * 10 + 6)?.let {
                    views.setOnClickPendingIntent(R.id.zone_right, it)
                }
            }
            else -> Unit
        }

        manager.updateAppWidget(appWidgetId, views)
    }

    fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val slots = listOf(
            Slot2x2WidgetProvider::class.java to WidgetSlotSize.SIZE_2X2,
            Slot4x1WidgetProvider::class.java to WidgetSlotSize.SIZE_4X1,
            Slot4x2WidgetProvider::class.java to WidgetSlotSize.SIZE_4X2,
            Slot4x3WidgetProvider::class.java to WidgetSlotSize.SIZE_4X3
        )
        for ((cls, slotSize) in slots) {
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            ids.forEach { id ->
                runCatching { updateSingleWidget(context, manager, id, slotSize) }
            }
        }
    }

    private fun actionBroadcast(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun launchPackagePi(context: Context, pkg: String, reqCode: Int): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return null
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
