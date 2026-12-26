package com.abuhaiba.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abuhaiba.widgets.data.WidgetRepository
import com.abuhaiba.widgets.data.WidgetSlotSize
import com.abuhaiba.widgets.data.WidgetTemplateId
import com.abuhaiba.widgets.ui.screens.WidgetEditorScreen
import com.abuhaiba.widgets.ui.screens.WidgetsGalleryScreen
import com.abuhaiba.widgets.ui.theme.AbuHaibaWidgetsTheme
import com.abuhaiba.widgets.widget.WidgetUpdater

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val repo = (application as WidgetsApp).repository
        val manager = AppWidgetManager.getInstance(this)
        val hasExisting = repo.hasWidgetConfig(appWidgetId)

        setContent {
            val settings by repo.globalSettings.collectAsStateWithLifecycle()
            val templateConfigs by repo.templateConfigs.collectAsStateWithLifecycle()
            var selectedTemplate by remember {
                mutableStateOf(if (hasExisting) repo.getWidgetConfig(appWidgetId).templateId else null)
            }

            AbuHaibaWidgetsTheme(themeMode = settings.themeMode) {
                Scaffold { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        val activeId = selectedTemplate
                        if (activeId == null) {
                            WidgetsGalleryScreen(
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
                                onToggleTheme = {},
                                onSelectTemplate = { tid -> selectedTemplate = tid }
                            )
                        } else {
                            val initCfg = if (hasExisting && repo.getWidgetConfig(appWidgetId).templateId == activeId) {
                                repo.getWidgetConfig(appWidgetId)
                            } else {
                                repo.getTemplateConfig(activeId)
                            }
                            WidgetEditorScreen(
                                initialConfig = initCfg,
                                settings = settings,
                                isConfiguringExistingSlot = true,
                                onBack = {
                                    if (hasExisting) finish() else selectedTemplate = null
                                },
                                onSaveTemplate = { cfg -> repo.saveTemplateConfig(cfg) },
                                onApplyToExistingSlot = { cfg ->
                                    repo.saveWidgetConfig(appWidgetId, cfg)
                                    val info = manager.getAppWidgetInfo(appWidgetId)
                                    val slot = when {
                                        info?.provider?.className?.contains("4x1") == true -> WidgetSlotSize.SIZE_4X1
                                        info?.provider?.className?.contains("4x2") == true -> WidgetSlotSize.SIZE_4X2
                                        info?.provider?.className?.contains("4x3") == true -> WidgetSlotSize.SIZE_4X3
                                        else -> WidgetSlotSize.SIZE_2X2
                                    }
                                    WidgetUpdater.updateSingleWidget(this@WidgetConfigActivity, manager, appWidgetId, slot)
                                    setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                                    finish()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
