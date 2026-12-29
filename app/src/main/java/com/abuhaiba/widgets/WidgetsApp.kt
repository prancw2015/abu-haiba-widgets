package com.abuhaiba.widgets

import android.app.Application
import com.abuhaiba.widgets.data.WidgetRepository
import com.abuhaiba.widgets.updater.UpdateNotifier
import com.abuhaiba.widgets.widget.WidgetRefreshJobService
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

class WidgetsApp : Application() {

    lateinit var repository: WidgetRepository
        private set

    override fun onCreate() {
        super.onCreate()
        if (FirebaseOptions.fromResource(this) != null) {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            FirebaseAnalytics.getInstance(this)
            FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = true
        }
        repository = WidgetRepository(this)
        UpdateNotifier.ensureChannel(this)
        WidgetRefreshJobService.schedule(this)
    }
}
