package com.abuhaiba.widgets.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.abuhaiba.widgets.data.WidgetRepository
import com.abuhaiba.widgets.data.WidgetSlotSize

abstract class BaseSlotWidgetProvider(private val slotSize: WidgetSlotSize) : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            runCatching { WidgetUpdater.updateSingleWidget(context, appWidgetManager, id, slotSize) }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        runCatching { WidgetUpdater.updateSingleWidget(context, appWidgetManager, appWidgetId, slotSize) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val repo = WidgetRepository(context)
        appWidgetIds.forEach { repo.removeWidgetConfig(it) }
    }
}

class Slot2x2WidgetProvider : BaseSlotWidgetProvider(WidgetSlotSize.SIZE_2X2)
class Slot4x1WidgetProvider : BaseSlotWidgetProvider(WidgetSlotSize.SIZE_4X1)
class Slot4x2WidgetProvider : BaseSlotWidgetProvider(WidgetSlotSize.SIZE_4X2)
class Slot4x3WidgetProvider : BaseSlotWidgetProvider(WidgetSlotSize.SIZE_4X3)
