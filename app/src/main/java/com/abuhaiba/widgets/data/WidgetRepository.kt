package com.abuhaiba.widgets.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WidgetRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _globalSettings = MutableStateFlow(loadGlobalSettings())
    val globalSettings: StateFlow<AppGlobalSettings> = _globalSettings.asStateFlow()

    private val _templateConfigs = MutableStateFlow(loadTemplateConfigs())
    val templateConfigs: StateFlow<Map<WidgetTemplateId, WidgetInstanceConfig>> = _templateConfigs.asStateFlow()

    fun updateGlobal(transform: (AppGlobalSettings) -> AppGlobalSettings) {
        val updated = transform(_globalSettings.value)
        _globalSettings.value = updated
        prefs.edit().putString(KEY_GLOBAL, gson.toJson(updated)).apply()
    }

    fun getTemplateConfig(templateId: WidgetTemplateId): WidgetInstanceConfig {
        return _templateConfigs.value[templateId] ?: defaultConfigFor(templateId)
    }

    fun saveTemplateConfig(config: WidgetInstanceConfig) {
        val updated = _templateConfigs.value.toMutableMap()
        updated[config.templateId] = config
        _templateConfigs.value = updated
        val rawMap = updated.mapKeys { it.key.name }
        prefs.edit().putString(KEY_TEMPLATE_CONFIGS, gson.toJson(rawMap)).apply()
    }

    fun getWidgetConfig(appWidgetId: Int): WidgetInstanceConfig {
        val json = prefs.getString("$KEY_WIDGET_PREFIX$appWidgetId", null)
        if (json != null) {
            runCatching {
                gson.fromJson(json, WidgetInstanceConfig::class.java)
            }.getOrNull()?.let { return it }
        }
        return WidgetInstanceConfig()
    }

    fun saveWidgetConfig(appWidgetId: Int, config: WidgetInstanceConfig) {
        prefs.edit().putString("$KEY_WIDGET_PREFIX$appWidgetId", gson.toJson(config)).apply()
        saveTemplateConfig(config)
    }

    fun removeWidgetConfig(appWidgetId: Int) {
        prefs.edit().remove("$KEY_WIDGET_PREFIX$appWidgetId").apply()
    }

    fun hasWidgetConfig(appWidgetId: Int): Boolean =
        prefs.contains("$KEY_WIDGET_PREFIX$appWidgetId")

    fun exportBackupJson(): String {
        val payload = mapOf(
            "global" to _globalSettings.value,
            "templates" to _templateConfigs.value.mapKeys { it.key.name }
        )
        return gson.toJson(payload)
    }

    fun importBackupJson(json: String): Boolean = runCatching {
        val rootType = object : TypeToken<Map<String, Any>>() {}.type
        val map = gson.fromJson<Map<String, Any>>(json, rootType) ?: return false
        map["global"]?.let { g ->
            val gJson = gson.toJson(g)
            val parsed = gson.fromJson(gJson, AppGlobalSettings::class.java)
            if (parsed != null) updateGlobal { parsed }
        }
        map["templates"]?.let { t ->
            val tJson = gson.toJson(t)
            val tType = object : TypeToken<Map<String, WidgetInstanceConfig>>() {}.type
            val parsed = gson.fromJson<Map<String, WidgetInstanceConfig>>(tJson, tType)
            parsed?.forEach { (_, cfg) -> saveTemplateConfig(cfg) }
        }
        true
    }.getOrDefault(false)

    private fun loadGlobalSettings(): AppGlobalSettings {
        val json = prefs.getString(KEY_GLOBAL, null) ?: return AppGlobalSettings()
        return runCatching {
            gson.fromJson(json, AppGlobalSettings::class.java) ?: AppGlobalSettings()
        }.getOrDefault(AppGlobalSettings())
    }

    private fun loadTemplateConfigs(): Map<WidgetTemplateId, WidgetInstanceConfig> {
        val json = prefs.getString(KEY_TEMPLATE_CONFIGS, null) ?: return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, WidgetInstanceConfig>>() {}.type
            val raw = gson.fromJson<Map<String, WidgetInstanceConfig>>(json, type) ?: emptyMap()
            raw.mapNotNull { (k, v) ->
                runCatching { WidgetTemplateId.valueOf(k) to v }.getOrNull()
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val PREFS_NAME = "abu_haiba_widgets_prefs"
        private const val KEY_GLOBAL = "global_settings"
        private const val KEY_TEMPLATE_CONFIGS = "template_configs"
        private const val KEY_WIDGET_PREFIX = "widget_cfg_"

        fun defaultConfigFor(id: WidgetTemplateId): WidgetInstanceConfig {
            return when (id) {
                WidgetTemplateId.PRAYER_CLASSIC_KASHIDA,
                WidgetTemplateId.PRAYER_MONTH_KASHIDA -> WidgetInstanceConfig(
                    templateId = id,
                    bgColorHex = 0xFFF8FAFC,
                    bgSecondaryHex = 0xFFE2E8F0,
                    textColorHex = 0xFF0F172A,
                    clockColorHex = 0xFF0F172A,
                    accentColorHex = if (id == WidgetTemplateId.PRAYER_MONTH_KASHIDA) 0xFF10B981 else 0xFFEF4444,
                    glassStyle = GlassStyle.SOLID,
                    glassOpacityPercent = 96,
                    kashidaLength = 8,
                    dayStyle = DayCalligraphyStyle.AMIRI_KASHIDA
                )
                WidgetTemplateId.CLOCK_PLAYFUL_BADGE -> WidgetInstanceConfig(
                    templateId = id,
                    bgColorHex = 0xFF111827,
                    bgSecondaryHex = 0xFF1E293B,
                    textColorHex = 0xFFFFFFFF,
                    clockColorHex = 0xFFFDBA74,
                    accentColorHex = 0xFF38BDF8,
                    glassStyle = GlassStyle.GLASS_GRADIENT,
                    glassOpacityPercent = 60,
                    dayStyle = DayCalligraphyStyle.ENGLISH_BADGE
                )
                WidgetTemplateId.ISLAMIC_TASBIH -> WidgetInstanceConfig(
                    templateId = id,
                    bgColorHex = 0xFF0D9488,
                    bgSecondaryHex = 0xFF0F766E,
                    textColorHex = 0xFFFFFFFF,
                    clockColorHex = 0xFF0F172A,
                    accentColorHex = 0xFF2DD4BF,
                    glassStyle = GlassStyle.SOLID,
                    glassOpacityPercent = 95
                )
                WidgetTemplateId.DEVICE_BATTERY_RING -> WidgetInstanceConfig(
                    templateId = id,
                    bgColorHex = 0xFF2B1B17,
                    bgSecondaryHex = 0xFF432818,
                    textColorHex = 0xFFFFFFFF,
                    clockColorHex = 0xFFFFFFFF,
                    accentColorHex = 0xFFF59E0B,
                    glassStyle = GlassStyle.GLASS_GRADIENT,
                    glassOpacityPercent = 72
                )
                WidgetTemplateId.DEVICE_BLUETOOTH_RING,
                WidgetTemplateId.DEVICE_STEPS_RING -> WidgetInstanceConfig(
                    templateId = id,
                    bgColorHex = 0xFFF8FAFC,
                    bgSecondaryHex = 0xFFE2E8F0,
                    textColorHex = 0xFF0F172A,
                    clockColorHex = 0xFF0F172A,
                    accentColorHex = if (id == WidgetTemplateId.DEVICE_STEPS_RING) 0xFFEF4444 else 0xFF0D9488,
                    glassStyle = GlassStyle.SOLID,
                    glassOpacityPercent = 94
                )
                WidgetTemplateId.CUSTOM_STUDIO -> WidgetInstanceConfig(
                    templateId = id,
                    bgColorHex = 0xFF171324,
                    bgSecondaryHex = 0xFF231D36,
                    textColorHex = 0xFFFFFFFF,
                    clockColorHex = 0xFFFFFFFF,
                    accentColorHex = 0xFF8B5CF6,
                    glassStyle = GlassStyle.GLASS_GRADIENT,
                    glassOpacityPercent = 65,
                    customLayers = com.abuhaiba.widgets.renderer.CustomStudioPainter.defaultLayers()
                )
                else -> WidgetInstanceConfig(templateId = id)
            }
        }
    }
}
