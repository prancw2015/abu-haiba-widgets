package com.abuhaiba.widgets.engine

import android.content.Context
import com.abuhaiba.widgets.data.AppGlobalSettings
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyForecastItem(
    val dayNumber: String,
    val weatherCode: Int,
    val maxTemp: Int,
    val minTemp: Int
)

data class WeatherSnapshot(
    val tempC: Int = 22,
    val minTempC: Int = 14,
    val maxTempC: Int = 24,
    val weatherCode: Int = 0,
    val summaryEn: String = "Clear Sky",
    val summaryAr: String = "سماء صافية",
    val isNight: Boolean = false,
    val daily: List<DailyForecastItem> = emptyList(),
    val updatedAtMs: Long = 0L
)

object WeatherEngine {

    private const val PREFS_NAME = "abu_haiba_weather_cache"
    private const val KEY_CACHE = "weather_json"
    private val gson = Gson()

    fun getCached(context: Context): WeatherSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHE, null)
        if (raw != null) {
            runCatching { gson.fromJson(raw, WeatherSnapshot::class.java) }
                .getOrNull()?.let { return it }
        }
        return WeatherSnapshot(
            tempC = 20,
            minTempC = 13,
            maxTempC = 23,
            weatherCode = 1,
            summaryEn = "Clear Sky",
            summaryAr = "سماء صافية",
            daily = List(6) { idx ->
                DailyForecastItem("${26 + idx}", if (idx == 0) 0 else 2, 22 + (idx % 3), 13 + (idx % 2))
            }
        )
    }

    suspend fun refreshWeather(context: Context, settings: AppGlobalSettings): WeatherSnapshot =
        withContext(Dispatchers.IO) {
            val cached = getCached(context)
            val urlStr =
                "https://api.open-meteo.com/v1/forecast?latitude=${settings.latitude}&longitude=${settings.longitude}" +
                    "&current=temperature_2m,weather_code,is_day&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=7"
            runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "AbuHaibaWidgets/1.0")
                }
                try {
                    if (conn.responseCode !in 200..299) return@withContext cached
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val json = JSONObject(body)
                    val cur = json.getJSONObject("current")
                    val temp = cur.optDouble("temperature_2m", 20.0).toInt()
                    val code = cur.optInt("weather_code", 0)
                    val isNight = cur.optInt("is_day", 1) == 0

                    val dailyObj = json.getJSONObject("daily")
                    val dates = dailyObj.getJSONArray("time")
                    val codes = dailyObj.getJSONArray("weather_code")
                    val maxs = dailyObj.getJSONArray("temperature_2m_max")
                    val mins = dailyObj.getJSONArray("temperature_2m_min")

                    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val outDayFmt = SimpleDateFormat("d", Locale.US)
                    val list = mutableListOf<DailyForecastItem>()
                    for (i in 0 until dates.length()) {
                        val dStr = dates.optString(i)
                        val dNum = runCatching {
                            val parsed: Date? = dayFmt.parse(dStr)
                            if (parsed != null) outDayFmt.format(parsed) else dStr.takeLast(2)
                        }.getOrDefault(dStr.takeLast(2))
                        list.add(
                            DailyForecastItem(
                                dayNumber = dNum,
                                weatherCode = codes.optInt(i, 0),
                                maxTemp = maxs.optDouble(i, temp.toDouble()).toInt(),
                                minTemp = mins.optDouble(i, (temp - 6).toDouble()).toInt()
                            )
                        )
                    }
                    val (en, ar) = describeWeatherCode(code)
                    val snap = WeatherSnapshot(
                        tempC = temp,
                        minTempC = list.firstOrNull()?.minTemp ?: (temp - 5),
                        maxTempC = list.firstOrNull()?.maxTemp ?: (temp + 4),
                        weatherCode = code,
                        summaryEn = en,
                        summaryAr = ar,
                        isNight = isNight,
                        daily = list,
                        updatedAtMs = System.currentTimeMillis()
                    )
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit().putString(KEY_CACHE, gson.toJson(snap)).apply()
                    snap
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(cached)
        }

    fun describeWeatherCode(code: Int): Pair<String, String> = when (code) {
        0 -> "Clear Sky" to "سماء صافية"
        1, 2 -> "Partly Cloudy" to "غائم جزئياً"
        3 -> "Overcast" to "غائم"
        45, 48 -> "Foggy" to "ضباب"
        51, 53, 55, 61, 63, 65 -> "Rainy" to "ممطر"
        71, 73, 75 -> "Snowy" to "مثلج"
        80, 81, 82 -> "Showers" to "زخات مطر"
        95, 96, 99 -> "Thunderstorm" to "عاصفة رعدية"
        else -> "Clear" to "معتدل"
    }
}
