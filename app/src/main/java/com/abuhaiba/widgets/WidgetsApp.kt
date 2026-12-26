package com.abuhaiba.widgets

import android.app.Application
import com.abuhaiba.widgets.data.WidgetRepository
import com.abuhaiba.widgets.updater.UpdateNotifier
import com.abuhaiba.widgets.widget.WidgetRefreshJobService

class WidgetsApp : Application() {

    lateinit var repository: WidgetRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = WidgetRepository(this)
        UpdateNotifier.ensureChannel(this)
        WidgetRefreshJobService.schedule(this)
    }
}
