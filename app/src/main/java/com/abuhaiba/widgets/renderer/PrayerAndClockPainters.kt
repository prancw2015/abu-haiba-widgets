package com.abuhaiba.widgets.renderer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.abuhaiba.widgets.data.AppGlobalSettings
import com.abuhaiba.widgets.data.WidgetInstanceConfig
import com.abuhaiba.widgets.engine.PrayerDayInfo
import com.abuhaiba.widgets.engine.PrayerEngine
import com.abuhaiba.widgets.engine.WeatherSnapshot
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

object PrayerAndClockPainters {

    fun paintPrayerArcCrescent(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        prayer: PrayerDayInfo,
        cal: Calendar
    ) {
        val w = b.width()
        val h = b.height()
        val dayTp = WidgetDrawHelper.resolveDayTypeface(ctx, cfg.dayStyle)
        val regTp = WidgetFonts.plexMedium(ctx)
        val boldTp = WidgetFonts.plexBold(ctx)

        // Dynamic curved week arc centered on today (-2 .. +2)
        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = dayTp
        }
        val cx = b.centerX()
        for (offset in -2..2) {
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val isToday = offset == 0
            val display = if (isToday) {
                WidgetDrawHelper.formatDayTitle(dayCal, cfg)
            } else {
                PrayerEngine.dayNameAr(dayCal, tashkeel = cfg.showTashkeel)
            }
            val x = cx - offset * (w * 0.175f)
            val y = b.top + h * (0.24f + kotlin.math.abs(offset) * 0.045f)
            dayPaint.textSize = h * (if (isToday) 0.145f else 0.105f)
            dayPaint.color = if (isToday) pal.text else WidgetDrawHelper.withAlpha(pal.text, 0.58f)
            if (isToday) {
                WidgetDrawHelper.drawTextAutoFit(canvas, display, x, y, w * 0.34f, dayPaint, h * 0.09f)
            } else {
                canvas.drawText(display, x, y, dayPaint)
            }
        }

        // Subtle curved arc line
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (h * 0.008f).coerceAtLeast(2f)
            color = WidgetDrawHelper.withAlpha(pal.text, 0.45f)
        }
        val arcPath = Path().apply {
            moveTo(b.left + w * 0.06f, b.top + h * 0.42f)
            quadTo(cx, b.top + h * 0.25f, b.right - w * 0.06f, b.top + h * 0.42f)
        }
        canvas.drawPath(arcPath, arcPaint)

        // Crescent + Hijri & Gregorian dates
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTp
            textSize = h * 0.072f
            color = pal.text
        }
        val gregStr = PrayerEngine.toArabicDigits(
            "${cal.get(Calendar.DAY_OF_MONTH)} ${PrayerEngine.monthNameAr(cal)} ${cal.get(Calendar.YEAR)}",
            cfg.arabicNumerals
        )
        val hijriStr = PrayerEngine.toArabicDigits(
            "${prayer.hijriDay} ${prayer.hijriMonthAr} ${prayer.hijriYear}",
            cfg.arabicNumerals
        )
        datePaint.textAlign = Paint.Align.LEFT
        canvas.drawText(gregStr, cx + w * 0.06f, b.top + h * 0.52f, datePaint)
        datePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(hijriStr, cx - w * 0.06f, b.top + h * 0.52f, datePaint)

        // Truly transparent crescent moon icon (works on frosted glass & gradients)
        WidgetDrawHelper.drawCrescent(
            canvas = canvas,
            cx = cx,
            cy = b.top + h * 0.495f,
            radius = h * 0.062f,
            color = Color.parseColor("#93C5FD")
        )

        // 6 prayer columns at bottom
        drawSixPrayerRow(ctx, canvas, b, h * 0.72f, h * 0.86f, cfg, pal, prayer, boldTp, regTp)
    }

    fun paintPrayerRamadanDepth(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        prayer: PrayerDayInfo,
        cal: Calendar
    ) {
        val w = b.width()
        val h = b.height()
        val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)

        val dayScale = WidgetDrawHelper.dayScaleFactor(cfg)
        val dxDay = cfg.dayOffsetX * w
        val dyDay = cfg.dayOffsetY * h
        val dxClock = cfg.clockOffsetX * w
        val dyClock = cfg.clockOffsetY * h
        val dxDate = cfg.dateOffsetX * w
        val dyDate = cfg.dateOffsetY * h

        // Top: Ramadan countdown (moves with Date layer)
        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.085f
            textAlign = Paint.Align.CENTER
            color = WidgetDrawHelper.withAlpha(pal.text, 0.90f)
        }
        WidgetDrawHelper.applyFontShadow(topPaint, cfg, 6f)
        val ramadanText = if (prayer.daysToRamadan == 0) {
            "رمضان مبارك — ${prayer.hijriDay} رمضان"
        } else {
            PrayerEngine.toArabicDigits("باقي على رمضان ${prayer.daysToRamadan} يوماً", cfg.arabicNumerals)
        }
        canvas.drawText(ramadanText, b.centerX() + dxDate, b.top + h * 0.16f + dyDate, topPaint)

        val drawClockLayer = {
            val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = if (cfg.useCustomFontForClock) WidgetDrawHelper.resolveDayTypeface(ctx, cfg.dayStyle) else WidgetFonts.plexBold(ctx)
                textSize = h * 0.34f
                textAlign = Paint.Align.CENTER
                shader = LinearGradient(
                    0f, b.top + h * 0.16f + dyClock, 0f, b.top + h * 0.56f + dyClock,
                    WidgetDrawHelper.withAlpha(pal.clock, 0.95f),
                    WidgetDrawHelper.withAlpha(pal.clock, 0.22f),
                    Shader.TileMode.CLAMP
                )
            }
            WidgetDrawHelper.applyFontShadow(clockPaint, cfg, 8f)
            canvas.drawText("$hh:$mm", b.centerX() + dxClock, b.top + h * 0.48f + dyClock, clockPaint)
        }

        val drawDayLayer = {
            val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = WidgetDrawHelper.resolveDayTypeface(ctx, cfg.dayStyle)
                textSize = h * 0.25f * dayScale
                textAlign = Paint.Align.CENTER
                color = pal.text
            }
            WidgetDrawHelper.applyFontShadow(dayPaint, cfg, 10f)
            WidgetDrawHelper.drawTextWithStroke(
                canvas,
                WidgetDrawHelper.formatDayTitle(cal, cfg),
                b.centerX() + dxDay,
                b.top + h * 0.57f + dyDay,
                w * 0.90f,
                dayPaint,
                cfg.fontStrokeEnabled,
                cfg.fontStrokeWidth,
                cfg.fontStrokeColorHex.toInt(),
                h * 0.11f
            )
        }

        // Respect user-selected Z-order (Day in front of Clock OR Clock in front of Day)
        if (cfg.dayInFrontOfClock) {
            drawClockLayer()
            drawDayLayer()
        } else {
            drawDayLayer()
            drawClockLayer()
        }

        // 2x3 Prayer dot grid at bottom
        val pPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.072f
        }
        val rows = listOf(0..2, 3..5)
        rows.forEachIndexed { rIdx, range ->
            val y = b.top + h * (0.76f + rIdx * 0.13f)
            range.toList().forEachIndexed { cIdx, pIdx ->
                val p = prayer.prayers[pIdx]
                val timeStr = PrayerEngine.toArabicDigits(if (cfg.use24Hour) p.time24 else p.time12, cfg.arabicNumerals)
                val x = b.right - w * (0.18f + cIdx * 0.31f)
                val isNext = pIdx == prayer.nextPrayerIndex
                pPaint.color = if (isNext) pal.accent else pal.text
                pPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("${p.nameAr} $timeStr", x, y, pPaint)
                val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isNext) pal.accent else WidgetDrawHelper.withAlpha(pal.text, 0.35f)
                }
                canvas.drawCircle(x + w * 0.11f, y - h * 0.022f, h * 0.018f, dotP)
            }
        }
    }

    fun paintPrayerClassicKashida(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        prayer: PrayerDayInfo,
        settings: AppGlobalSettings,
        cal: Calendar,
        isMonthMode: Boolean
    ) {
        val w = b.width()
        val h = b.height()
        val dayScale = WidgetDrawHelper.dayScaleFactor(cfg)
        val dxDay = cfg.dayOffsetX * w
        val dyDay = cfg.dayOffsetY * h
        val dxDate = cfg.dateOffsetX * w
        val dyDate = cfg.dateOffsetY * h
        WidgetDrawHelper.drawCornerFlourish(canvas, b, pal.text)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.082f
            textAlign = Paint.Align.CENTER
        }
        WidgetDrawHelper.applyFontShadow(headPaint, cfg, 5f)

        if (isMonthMode) {
            headPaint.color = WidgetDrawHelper.withAlpha(pal.text, 0.55f)
            headPaint.textSize = h * 0.12f
            canvas.drawText(
                PrayerEngine.toArabicDigits("${prayer.hijriDay}", cfg.arabicNumerals),
                b.centerX() + dxDate, b.top + h * 0.19f + dyDate, headPaint
            )
        } else {
            // Roofa 5 style: country highlighted in accent color next to the date
            val countryStr = settings.countryNameAr
            val dateStr = PrayerEngine.toArabicDigits(
                "${cal.get(Calendar.DAY_OF_MONTH)} ${PrayerEngine.monthNameAr(cal)}",
                cfg.arabicNumerals
            )
            val gap = w * 0.025f
            val cWidth = headPaint.measureText(countryStr)
            val dWidth = headPaint.measureText(dateStr)
            val totalW = cWidth + gap + dWidth
            val startX = b.centerX() - totalW / 2f + dxDate
            headPaint.textAlign = Paint.Align.LEFT
            headPaint.color = pal.text
            canvas.drawText(dateStr, startX, b.top + h * 0.18f + dyDate, headPaint)
            headPaint.color = pal.accent
            canvas.drawText(countryStr, startX + dWidth + gap, b.top + h * 0.18f + dyDate, headPaint)
        }

        // Giant Kashida-stretched Day or Hijri Month (auto-fitted cleanly to card width)
        val mainWord = if (isMonthMode) {
            PrayerEngine.applyKashida(prayer.hijriMonthAr, cfg.kashidaLength.coerceAtLeast(2))
        } else {
            WidgetDrawHelper.formatDayTitle(cal, cfg)
        }
        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetDrawHelper.resolveDayTypeface(ctx, cfg.dayStyle)
            textSize = h * 0.24f * dayScale
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        WidgetDrawHelper.applyFontShadow(mainPaint, cfg, 9f)
        WidgetDrawHelper.drawTextWithStroke(
            canvas,
            mainWord,
            b.centerX() + dxDay,
            b.top + h * 0.44f + dyDay,
            w * 0.90f,
            mainPaint,
            cfg.fontStrokeEnabled,
            cfg.fontStrokeWidth,
            cfg.fontStrokeColorHex.toInt(),
            h * 0.11f
        )

        // Countdown row
        val nextP = prayer.prayers[prayer.nextPrayerIndex]
        val remStr = PrayerEngine.toArabicDigits(prayer.remainingFormatted, cfg.arabicNumerals)
        val nextTimeStr = PrayerEngine.toArabicDigits(if (cfg.use24Hour) nextP.time24 else nextP.time12, cfg.arabicNumerals)
        val cdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (cfg.useCustomFontForClock) WidgetDrawHelper.resolveDayTypeface(ctx, cfg.dayStyle) else WidgetFonts.plexBold(ctx)
            textSize = h * 0.105f
            color = pal.accent
        }
        cdPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(remStr, b.left + w * 0.14f, b.top + h * 0.61f, cdPaint)
        cdPaint.textAlign = Paint.Align.RIGHT
        cdPaint.color = if (isMonthMode) pal.accent else pal.text
        val rightLabel = if (isMonthMode) "باقي على الأذان" else "${nextP.nameAr} $nextTimeStr"
        canvas.drawText(rightLabel, b.right - w * 0.14f, b.top + h * 0.61f, cdPaint)

        if (isMonthMode) {
            drawSixPrayerRow(ctx, canvas, b, h * 0.76f, h * 0.89f, cfg, pal, prayer, WidgetFonts.plexBold(ctx), WidgetFonts.plexMedium(ctx))
        }
    }

    fun paintPrayerNextRing(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        prayer: PrayerDayInfo
    ) {
        val h = b.height()
        val cx = b.centerX()
        val cy = b.centerY()
        val radius = minOf(b.width(), h) * 0.39f
        val fraction = (1f - (prayer.remainingMillis / (5f * 3_600_000f))).coerceIn(0.12f, 0.96f)
        WidgetDrawHelper.drawDottedGauge(canvas, cx, cy, radius, fraction, pal.accent, pal.text)

        val nextP = prayer.prayers[prayer.nextPrayerIndex]
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.amiriBold(ctx)
            textSize = radius * 0.42f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText(nextP.nameAr, cx, cy - radius * 0.08f, titleP)

        val timeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = radius * 0.23f
            textAlign = Paint.Align.CENTER
            color = pal.accent
        }
        val tStr = PrayerEngine.toArabicDigits(if (cfg.use24Hour) nextP.time24 else nextP.time12, cfg.arabicNumerals)
        canvas.drawText(tStr, cx, cy + radius * 0.22f, timeP)

        val remP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexMedium(ctx)
            textSize = radius * 0.16f
            textAlign = Paint.Align.CENTER
            color = WidgetDrawHelper.withAlpha(pal.text, 0.72f)
        }
        canvas.drawText(PrayerEngine.toArabicDigits(prayer.remainingFormatted, cfg.arabicNumerals), cx, cy + radius * 0.44f, remP)
    }

    fun paintHijriBadge(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        prayer: PrayerDayInfo
    ) {
        val w = b.width()
        val h = b.height()
        val cx = b.centerX()

        // Red/Accent inverted triangle at top with Hijri day
        val triPath = Path().apply {
            moveTo(cx - w * 0.14f, b.top + h * 0.12f)
            lineTo(cx + w * 0.14f, b.top + h * 0.12f)
            lineTo(cx, b.top + h * 0.34f)
            close()
        }
        val triPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
        canvas.drawPath(triPath, triPaint)

        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.11f
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
        }
        canvas.drawText(PrayerEngine.toArabicDigits("${prayer.hijriDay}", cfg.arabicNumerals), cx, b.top + h * 0.23f, numPaint)

        val monthArP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.ruqaaBold(ctx)
            textSize = h * 0.26f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText(prayer.hijriMonthAr, cx, b.top + h * 0.65f, monthArP)

        val monthEnP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.09f
            textAlign = Paint.Align.CENTER
            color = WidgetDrawHelper.withAlpha(pal.text, 0.85f)
        }
        canvas.drawText(prayer.hijriMonthEn, cx, b.top + h * 0.82f, monthEnP)
    }

    fun paintDayCalligraphy(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        prayer: PrayerDayInfo,
        cal: Calendar
    ) {
        val h = b.height()
        val dayP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetDrawHelper.resolveDayTypeface(ctx, cfg.dayStyle)
            textSize = h * 0.32f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText(WidgetDrawHelper.formatDayTitle(cal, cfg), b.centerX(), b.centerY() + h * 0.05f, dayP)

        val dateP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.072f
            textAlign = Paint.Align.CENTER
            color = WidgetDrawHelper.withAlpha(pal.text, 0.85f)
        }
        val combined = PrayerEngine.toArabicDigits(
            "${cal.get(Calendar.DAY_OF_MONTH)} ${PrayerEngine.monthNameAr(cal)} ${cal.get(Calendar.YEAR)}  |  ${prayer.hijriDay} ${prayer.hijriMonthAr} ${prayer.hijriYear}",
            cfg.arabicNumerals
        )
        canvas.drawText(combined, b.centerX(), b.bottom - h * 0.14f, dateP)
    }

    fun paintGeometricClock2x2(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        cal: Calendar
    ) {
        val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)
        val h = b.height()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.reemKufi(ctx)
            textSize = h * 0.44f
            textAlign = Paint.Align.CENTER
            color = pal.clock
        }
        canvas.drawText(hh, b.centerX(), b.top + h * 0.46f, p)
        p.color = WidgetDrawHelper.withAlpha(pal.clock, 0.55f)
        canvas.drawText(mm, b.centerX(), b.top + h * 0.86f, p)
    }

    fun paintTallCondensedClock(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        cal: Calendar
    ) {
        val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = b.height() * 0.52f
            textScaleX = 0.62f
            textAlign = Paint.Align.CENTER
            color = pal.clock
        }
        canvas.drawText("$hh:$mm", b.centerX(), b.centerY() + b.height() * 0.18f, p)
    }

    fun paintPlayfulClockBadge(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        cal: Calendar
    ) {
        val w = b.width()
        val h = b.height()
        val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)

        canvas.save()
        canvas.rotate(-12f, b.centerX(), b.centerY())
        val clkP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.30f
            textAlign = Paint.Align.CENTER
            color = pal.clock
        }
        canvas.drawText("$hh:$mm", b.centerX() + w * 0.04f, b.centerY() + h * 0.08f, clkP)
        canvas.restore()

        val monthP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.085f
            textAlign = Paint.Align.RIGHT
            color = pal.text
        }
        canvas.drawText(PrayerEngine.monthNameEn(cal), b.right - w * 0.10f, b.top + h * 0.18f, monthP)

        // Day number circle
        val badgeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val bx = b.right - w * 0.16f
        val by = b.top + h * 0.31f
        canvas.drawCircle(bx, by, h * 0.085f, badgeP)
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.085f
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#0F172A")
        }
        canvas.drawText("${cal.get(Calendar.DAY_OF_MONTH)}", bx, by + h * 0.03f, numP)

        // Bottom pill with day name
        val pillRect = RectF(b.left + w * 0.08f, b.bottom - h * 0.25f, b.left + w * 0.56f, b.bottom - h * 0.11f)
        canvas.drawRoundRect(pillRect, h * 0.07f, h * 0.07f, badgeP)
        val dayTxtP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.075f
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#0F172A")
        }
        val dayStr = if (cfg.dayStyle == com.abuhaiba.widgets.data.DayCalligraphyStyle.ENGLISH_BADGE) {
            PrayerEngine.dayNameEn(cal)
        } else {
            WidgetDrawHelper.formatDayTitle(cal, cfg)
        }
        canvas.drawText(dayStr, pillRect.centerX(), pillRect.centerY() + h * 0.025f, dayTxtP)
    }

    fun paintAnalogHybridWeather(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        weather: WeatherSnapshot,
        cal: Calendar
    ) {
        val w = b.width()
        val h = b.height()
        val cx = b.centerX()
        val cy = b.centerY()

        // Radial tick marks around border
        val tickP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.5f
            color = WidgetDrawHelper.withAlpha(pal.text, 0.5f)
        }
        val rx = w * 0.44f
        val ry = h * 0.42f
        for (i in 0 until 36) {
            val ang = Math.toRadians(i * 10.0)
            val inner = if (i % 3 == 0) 0.85f else 0.91f
            canvas.drawLine(
                cx + (rx * inner * cos(ang)).toFloat(),
                cy + (ry * inner * sin(ang)).toFloat(),
                cx + (rx * cos(ang)).toFloat(),
                cy + (ry * sin(ang)).toFloat(),
                tickP
            )
        }

        // Digital clock
        val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)
        val clkP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.30f
            textAlign = Paint.Align.CENTER
            color = pal.clock
        }
        canvas.drawText("$hh   $mm", cx, cy + h * 0.11f, clkP)

        // Date top & Weather bottom
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexMedium(ctx)
            textSize = h * 0.085f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        val dateStr = PrayerEngine.toArabicDigits(
            "${PrayerEngine.dayNameAr(cal)} ${cal.get(Calendar.DAY_OF_MONTH)} ${PrayerEngine.monthNameAr(cal)}",
            cfg.arabicNumerals
        )
        canvas.drawText(dateStr, cx, b.top + h * 0.28f, subP)
        canvas.drawText("${weather.summaryEn} ${weather.tempC}°", cx, b.bottom - h * 0.18f, subP)

        // Analog hands overlay
        val hour = (cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) * 30f - 90f
        val min = cal.get(Calendar.MINUTE) * 6f - 90f
        val handP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 6f
            color = Color.WHITE
        }
        canvas.drawLine(cx, cy, cx + (h * 0.22f * cos(Math.toRadians(hour.toDouble()))).toFloat(), cy + (h * 0.22f * sin(Math.toRadians(hour.toDouble()))).toFloat(), handP)
        handP.strokeWidth = 4f
        canvas.drawLine(cx, cy, cx + (h * 0.32f * cos(Math.toRadians(min.toDouble()))).toFloat(), cy + (h * 0.32f * sin(Math.toRadians(min.toDouble()))).toFloat(), handP)
        handP.color = Color.parseColor("#EF4444")
        canvas.drawCircle(cx, cy, 7f, handP)
    }

    fun paintHelloCalendar(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        cal: Calendar
    ) {
        val w = b.width()
        val h = b.height()
        val helloP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.ruqaaBold(ctx)
            textSize = h * 0.18f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText("hello", b.centerX(), b.top + h * 0.25f, helloP)

        val today = cal.get(Calendar.DAY_OF_MONTH)
        val prevCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        val nextCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val nums = listOf(prevCal.get(Calendar.DAY_OF_MONTH), today, nextCal.get(Calendar.DAY_OF_MONTH))

        val pillP = Paint(Paint.ANTI_ALIAS_FLAG)
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.14f
            textAlign = Paint.Align.CENTER
        }
        nums.forEachIndexed { idx, num ->
            val x = b.centerX() + (idx - 1) * (w * 0.26f)
            val cy = b.centerY() + h * 0.02f
            if (idx == 1) {
                pillP.color = Color.parseColor("#F87171")
                val r = RectF(x - w * 0.11f, cy - h * 0.16f, x + w * 0.11f, cy + h * 0.16f)
                canvas.drawRoundRect(r, w * 0.11f, w * 0.11f, pillP)
                numP.color = Color.WHITE
            } else {
                pillP.color = WidgetDrawHelper.withAlpha(pal.text, 0.14f)
                canvas.drawCircle(x, cy, h * 0.12f, pillP)
                numP.color = WidgetDrawHelper.withAlpha(pal.text, 0.85f)
            }
            canvas.drawText(PrayerEngine.toArabicDigits("$num", cfg.arabicNumerals), x, cy + h * 0.05f, numP)
        }

        val monthP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.11f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText(PrayerEngine.monthNameAr(cal), b.centerX(), b.bottom - h * 0.12f, monthP)
    }

    fun paintWeatherTimeline(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        weather: WeatherSnapshot,
        cal: Calendar
    ) {
        val w = b.width()
        val h = b.height()
        val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)

        val clkP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.24f
            textAlign = Paint.Align.CENTER
            color = pal.clock
        }
        canvas.drawText("$hh:$mm", b.centerX(), b.top + h * 0.26f, clkP)

        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexMedium(ctx)
            textSize = h * 0.068f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText("Today's weather is ${weather.summaryEn} ${weather.tempC}°C", b.centerX(), b.top + h * 0.36f, subP)

        // Dark timeline card + right vertical temp slider
        val card = RectF(b.left + w * 0.06f, b.top + h * 0.43f, b.right - w * 0.20f, b.bottom - h * 0.09f)
        val cardP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 20, 22, 28) }
        canvas.drawRoundRect(card, 26f, 26f, cardP)

        val hdrP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.072f
        }
        hdrP.color = pal.text
        hdrP.textAlign = Paint.Align.LEFT
        canvas.drawText(WidgetDrawHelper.formatDayTitle(cal, cfg), card.left + 24f, card.top + card.height() * 0.24f, hdrP)
        hdrP.color = Color.parseColor("#EF4444")
        hdrP.textAlign = Paint.Align.RIGHT
        canvas.drawText(
            PrayerEngine.toArabicDigits("${cal.get(Calendar.DAY_OF_MONTH)} ${PrayerEngine.monthNameAr(cal)}", cfg.arabicNumerals),
            card.right - 24f, card.top + card.height() * 0.24f, hdrP
        )

        // Ruler ticks + day numbers
        val days = weather.daily.take(7)
        val tickP = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f; color = Color.argb(90, 255, 255, 255) }
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.062f
            textAlign = Paint.Align.CENTER
        }
        val span = card.width() - 48f
        for (i in 0..24) {
            val x = card.left + 24f + span * (i / 24f)
            val isMid = i == 12
            tickP.color = if (isMid) Color.WHITE else Color.argb(75, 255, 255, 255)
            tickP.strokeWidth = if (isMid) 5f else 2f
            val topY = card.top + card.height() * (if (isMid) 0.34f else 0.42f)
            val botY = card.top + card.height() * (if (isMid) 0.76f else 0.68f)
            canvas.drawLine(x, topY, x, botY, tickP)
        }
        days.forEachIndexed { idx, item ->
            val x = card.left + 32f + (span - 16f) * (idx / (days.size - 1).coerceAtLeast(1).toFloat())
            numP.color = if (idx == 0) Color.WHITE else Color.parseColor("#EF4444")
            canvas.drawText(item.dayNumber, x, card.bottom - 14f, numP)
        }

        // Right vertical temp bar
        val bar = RectF(b.right - w * 0.17f, card.top - 8f, b.right - w * 0.05f, card.bottom + 8f)
        canvas.drawRoundRect(bar, 24f, 24f, cardP)
        val tP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexMedium(ctx)
            textSize = h * 0.062f
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
        }
        canvas.drawText("${weather.maxTempC}°", bar.centerX(), bar.top + 28f, tP)
        canvas.drawText("${weather.minTempC}°", bar.centerX(), bar.bottom - 12f, tP)
        val thumb = RectF(bar.left + 8f, bar.centerY() - 10f, bar.right - 8f, bar.centerY() + 10f)
        val thumbP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(thumb, 8f, 8f, thumbP)
    }

    fun paintWeather5DayClock(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        weather: WeatherSnapshot,
        cal: Calendar
    ) {
        val w = b.width()
        val h = b.height()
        val (hh, mm, amPm) = WidgetDrawHelper.formatClockParts(cal, cfg.use24Hour, cfg.arabicNumerals)

        val amP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.075f
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#EF4444")
        }
        canvas.drawText(amPm, b.centerX(), b.top + h * 0.16f, amP)

        val clkP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.30f
            textAlign = Paint.Align.CENTER
            color = pal.clock
        }
        canvas.drawText("$hh:$mm", b.centerX(), b.top + h * 0.48f, clkP)

        val list = weather.daily.take(5)
        val dP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.07f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        list.forEachIndexed { idx, item ->
            val x = b.left + w * (0.14f + idx * 0.18f)
            val iconColor = if (item.weatherCode == 0) Color.parseColor("#FBBF24") else Color.parseColor("#60A5FA")
            val iconP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = iconColor }
            canvas.drawCircle(x, b.top + h * 0.68f, h * 0.055f, iconP)
            canvas.drawText("${item.maxTemp}°", x, b.top + h * 0.80f, dP)
            canvas.drawText(item.dayNumber, x, b.top + h * 0.90f, dP)
        }
    }

    private fun drawSixPrayerRow(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        labelY: Float,
        timeY: Float,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        prayer: PrayerDayInfo,
        boldTp: android.graphics.Typeface,
        regTp: android.graphics.Typeface
    ) {
        val w = b.width()
        val labelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regTp
            textSize = b.height() * 0.072f
            textAlign = Paint.Align.CENTER
        }
        val timeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTp
            textSize = b.height() * 0.068f
            textAlign = Paint.Align.CENTER
        }
        prayer.prayers.forEachIndexed { idx, p ->
            val x = b.right - w * (0.11f + idx * 0.156f)
            val isNext = idx == prayer.nextPrayerIndex
            labelP.color = if (isNext) pal.accent else WidgetDrawHelper.withAlpha(pal.text, 0.82f)
            canvas.drawText(p.nameAr, x, b.top + labelY, labelP)
            val tStr = PrayerEngine.toArabicDigits(if (cfg.use24Hour) p.time24 else p.time12, cfg.arabicNumerals)
            if (isNext) {
                val tw = timeP.measureText(tStr)
                val pillPadX = w * 0.018f
                val pillTop = b.top + timeY - timeP.textSize * 0.92f
                val pillBottom = b.top + timeY + timeP.textSize * 0.28f
                val pillRect = RectF(x - tw / 2f - pillPadX, pillTop, x + tw / 2f + pillPadX, pillBottom)
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetDrawHelper.withAlpha(pal.accent, 0.24f)
                }
                canvas.drawRoundRect(pillRect, pillRect.height() / 2f, pillRect.height() / 2f, pillPaint)
                timeP.color = pal.accent
            } else {
                timeP.color = pal.text
            }
            canvas.drawText(tStr, x, b.top + timeY, timeP)
        }
    }
}
