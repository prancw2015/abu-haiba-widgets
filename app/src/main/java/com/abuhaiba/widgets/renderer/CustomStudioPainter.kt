package com.abuhaiba.widgets.renderer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.abuhaiba.widgets.data.CustomLayer
import com.abuhaiba.widgets.data.CustomLayerType
import com.abuhaiba.widgets.data.DayCalligraphyStyle
import com.abuhaiba.widgets.data.WidgetInstanceConfig
import com.abuhaiba.widgets.engine.DeviceStats
import com.abuhaiba.widgets.engine.PrayerDayInfo
import com.abuhaiba.widgets.engine.PrayerEngine
import com.abuhaiba.widgets.engine.WeatherSnapshot
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

object CustomStudioPainter {

    fun defaultLayers(): List<CustomLayer> = listOf(
        CustomLayer(
            id = "layer_clock",
            type = CustomLayerType.CLOCK_DIGITAL,
            x = 0.5f,
            y = 0.38f,
            scale = 1.25f,
            fontStyle = DayCalligraphyStyle.MODERN_PLEX,
            colorHex = 0xFFFFFFFF,
            shadowRadius = 10f
        ),
        CustomLayer(
            id = "layer_day",
            type = CustomLayerType.DAY,
            x = 0.5f,
            y = 0.58f,
            scale = 1.15f,
            fontStyle = DayCalligraphyStyle.RUQAA,
            colorHex = 0xFFEDE9FE,
            strokeEnabled = true,
            strokeWidth = 2f,
            strokeColorHex = 0xFF000000,
            kashidaLength = 4,
            showTashkeel = true
        ),
        CustomLayer(
            id = "layer_date",
            type = CustomLayerType.DATE_HIJRI,
            x = 0.5f,
            y = 0.78f,
            scale = 0.85f,
            fontStyle = DayCalligraphyStyle.CAIRO,
            colorHex = 0xFF93C5FD
        )
    )

    fun paint(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        prayer: PrayerDayInfo,
        weather: WeatherSnapshot,
        stats: DeviceStats,
        cal: Calendar
    ) {
        val layers = cfg.customLayers.ifEmpty { defaultLayers() }
        val w = b.width()
        val h = b.height()

        for (layer in layers) {
            if (!layer.visible) continue
            val cx = b.left + layer.x.coerceIn(0.05f, 0.95f) * w
            val cy = b.top + layer.y.coerceIn(0.05f, 0.95f) * h
            val baseSize = (minOf(w, h) * 0.16f) * layer.scale.coerceIn(0.4f, 2.5f)

            if (layer.type == CustomLayerType.CLOCK_ANALOG) {
                drawAnalogClock(canvas, cx, cy, baseSize * 1.45f, layer, cal)
                continue
            }

            val text = resolveLayerText(layer, cfg, prayer, weather, stats, cal)
            val tp = WidgetDrawHelper.resolveDayTypeface(ctx, layer.fontStyle)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tp
                textSize = when (layer.type) {
                    CustomLayerType.CLOCK_DIGITAL -> baseSize * 1.55f
                    CustomLayerType.DAY -> baseSize * 1.35f
                    CustomLayerType.CUSTOM_TEXT -> baseSize * 1.05f
                    else -> baseSize * 0.82f
                }
                textAlign = Paint.Align.CENTER
                color = layer.colorHex.toInt()
                if (layer.shadowRadius > 0.2f) {
                    setShadowLayer(
                        layer.shadowRadius,
                        layer.shadowOffsetX,
                        layer.shadowOffsetY,
                        Color.argb(170, 0, 0, 0)
                    )
                }
            }

            canvas.save()
            if (layer.rotationDeg != 0f) {
                canvas.rotate(layer.rotationDeg, cx, cy)
            }
            WidgetDrawHelper.drawTextWithStroke(
                canvas = canvas,
                text = text,
                x = cx,
                y = cy + paint.textSize * 0.30f,
                maxWidth = w * 0.92f,
                paint = paint,
                strokeEnabled = layer.strokeEnabled,
                strokeWidth = layer.strokeWidth,
                strokeColor = layer.strokeColorHex.toInt(),
                minTextSize = 14f
            )
            canvas.restore()
        }
    }

    private fun resolveLayerText(
        layer: CustomLayer,
        cfg: WidgetInstanceConfig,
        prayer: PrayerDayInfo,
        weather: WeatherSnapshot,
        stats: DeviceStats,
        cal: Calendar
    ): String {
        val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)
        return when (layer.type) {
            CustomLayerType.DAY -> {
                if (layer.fontStyle == DayCalligraphyStyle.ENGLISH_BADGE) {
                    PrayerEngine.dayNameEn(cal)
                } else {
                    val base = PrayerEngine.dayNameAr(cal, tashkeel = layer.showTashkeel)
                    if (layer.kashidaLength > 0) PrayerEngine.applyKashida(base, layer.kashidaLength) else base
                }
            }
            CustomLayerType.DATE_GREG -> PrayerEngine.toArabicDigits(
                "${cal.get(Calendar.DAY_OF_MONTH)} ${PrayerEngine.monthNameAr(cal)} ${cal.get(Calendar.YEAR)}",
                cfg.arabicNumerals
            )
            CustomLayerType.DATE_HIJRI -> PrayerEngine.toArabicDigits(
                "${prayer.hijriDay} ${prayer.hijriMonthAr} ${prayer.hijriYear}",
                cfg.arabicNumerals
            )
            CustomLayerType.CLOCK_DIGITAL -> "$hh:$mm"
            CustomLayerType.CLOCK_ANALOG -> ""
            CustomLayerType.NEXT_PRAYER -> {
                val p = prayer.prayers[prayer.nextPrayerIndex]
                val t = PrayerEngine.toArabicDigits(if (cfg.use24Hour) p.time24 else p.time12, cfg.arabicNumerals)
                "${p.nameAr} $t"
            }
            CustomLayerType.WEATHER -> PrayerEngine.toArabicDigits("${weather.tempC}° • ${weather.conditionAr}", cfg.arabicNumerals)
            CustomLayerType.BATTERY -> PrayerEngine.toArabicDigits("البطارية ${stats.batteryPercent}%", cfg.arabicNumerals)
            CustomLayerType.STORAGE -> PrayerEngine.toArabicDigits("التخزين ${stats.storageUsedPercent}%", cfg.arabicNumerals)
            CustomLayerType.RAM -> PrayerEngine.toArabicDigits("RAM ${stats.ramUsedPercent}%", cfg.arabicNumerals)
            CustomLayerType.CUSTOM_TEXT -> layer.text.ifBlank { "نص مخصص" }
        }
    }

    private fun drawAnalogClock(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        layer: CustomLayer,
        cal: Calendar
    ) {
        val ringColor = layer.colorHex.toInt()
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (radius * 0.06f).coerceAtLeast(2.5f)
            color = ringColor
        }
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Hour ticks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = (radius * 0.045f).coerceAtLeast(2f)
            strokeCap = Paint.Cap.ROUND
            color = WidgetDrawHelper.withAlpha(ringColor, 0.72f)
        }
        for (i in 0 until 12) {
            val ang = Math.toRadians((i * 30.0) - 90.0)
            val rIn = radius * (if (i % 3 == 0) 0.76f else 0.84f)
            val rOut = radius * 0.94f
            canvas.drawLine(
                cx + (rIn * cos(ang)).toFloat(),
                cy + (rIn * sin(ang)).toFloat(),
                cx + (rOut * cos(ang)).toFloat(),
                cy + (rOut * sin(ang)).toFloat(),
                tickPaint
            )
        }

        val h = cal.get(Calendar.HOUR) % 12
        val m = cal.get(Calendar.MINUTE)
        val hAng = Math.toRadians(((h + m / 60.0) * 30.0) - 90.0)
        val mAng = Math.toRadians((m * 6.0) - 90.0)

        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            color = ringColor
            strokeWidth = (radius * 0.08f).coerceAtLeast(3f)
        }
        canvas.drawLine(
            cx, cy,
            cx + (radius * 0.50f * cos(hAng)).toFloat(),
            cy + (radius * 0.50f * sin(hAng)).toFloat(),
            handPaint
        )
        handPaint.strokeWidth = (radius * 0.055f).coerceAtLeast(2.2f)
        canvas.drawLine(
            cx, cy,
            cx + (radius * 0.72f * cos(mAng)).toFloat(),
            cy + (radius * 0.72f * sin(mAng)).toFloat(),
            handPaint
        )
        canvas.drawCircle(cx, cy, (radius * 0.08f).coerceAtLeast(3.5f), handPaint)
    }
}
