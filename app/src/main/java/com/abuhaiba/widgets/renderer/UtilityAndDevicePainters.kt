package com.abuhaiba.widgets.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import com.abuhaiba.widgets.data.AppGlobalSettings
import com.abuhaiba.widgets.data.WidgetInstanceConfig
import com.abuhaiba.widgets.data.WidgetTemplateId
import com.abuhaiba.widgets.engine.DeviceStats
import com.abuhaiba.widgets.engine.DeviceStatsProvider
import com.abuhaiba.widgets.engine.PrayerEngine
import com.abuhaiba.widgets.engine.WeatherEngine
import com.abuhaiba.widgets.engine.WeatherSnapshot
import com.abuhaiba.widgets.media.WidgetsMediaListener
import java.util.Calendar

object AzkarBank {
    val list = listOf(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
        "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
        "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
        "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
        "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
        "رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ"
    )
}

object WidgetRenderer {

    fun renderBitmap(
        context: Context,
        cfg: WidgetInstanceConfig,
        settings: AppGlobalSettings,
        widthPx: Int,
        heightPx: Int,
        weatherOverride: WeatherSnapshot? = null
    ): Bitmap {
        val w = widthPx.coerceIn(160, 1080)
        val h = heightPx.coerceIn(120, 1080)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val scale = (cfg.scalePercent.coerceIn(65, 100) / 100f)
        val padW = w * (1f - scale) / 2f
        val padH = h * (1f - scale) / 2f
        val bounds = RectF(padW, padH, w - padW, h - padH)
        val radiusPx = (cfg.cornerRadiusDp * (minOf(w, h) / 220f)).coerceAtMost(minOf(bounds.width(), bounds.height()) / 2f)

        val pal = WidgetDrawHelper.resolvePalette(context, cfg)
        val cal = Calendar.getInstance()
        val prayer = PrayerEngine.computeToday(settings, cal)
        val weather = weatherOverride ?: WeatherEngine.getCached(context)
        val stats = DeviceStatsProvider.collect(context, settings.lastStepTotal)

        // Custom photo widget clips image directly inside rounded bounds
        if (cfg.templateId == WidgetTemplateId.PHOTO_FRAME) {
            paintPhotoFrame(context, canvas, bounds, radiusPx, cfg, pal)
            return bmp
        }

        WidgetDrawHelper.drawCardBackground(canvas, bounds, radiusPx, cfg, pal)

        when (cfg.templateId) {
            WidgetTemplateId.PRAYER_ARC_CRESCENT ->
                PrayerAndClockPainters.paintPrayerArcCrescent(context, canvas, bounds, cfg, pal, prayer, cal)
            WidgetTemplateId.PRAYER_RAMADAN_DEPTH ->
                PrayerAndClockPainters.paintPrayerRamadanDepth(context, canvas, bounds, cfg, pal, prayer, cal)
            WidgetTemplateId.PRAYER_CLASSIC_KASHIDA ->
                PrayerAndClockPainters.paintPrayerClassicKashida(context, canvas, bounds, cfg, pal, prayer, settings, cal, isMonthMode = false)
            WidgetTemplateId.PRAYER_MONTH_KASHIDA ->
                PrayerAndClockPainters.paintPrayerClassicKashida(context, canvas, bounds, cfg, pal, prayer, settings, cal, isMonthMode = true)
            WidgetTemplateId.PRAYER_NEXT_RING ->
                PrayerAndClockPainters.paintPrayerNextRing(context, canvas, bounds, cfg, pal, prayer)
            WidgetTemplateId.PRAYER_HIJRI_BADGE ->
                PrayerAndClockPainters.paintHijriBadge(context, canvas, bounds, cfg, pal, prayer)
            WidgetTemplateId.PRAYER_DAY_CALLIGRAPHY ->
                PrayerAndClockPainters.paintDayCalligraphy(context, canvas, bounds, cfg, pal, prayer, cal)

            WidgetTemplateId.CLOCK_GEOMETRIC_2X2 ->
                PrayerAndClockPainters.paintGeometricClock2x2(context, canvas, bounds, cfg, pal, cal)
            WidgetTemplateId.CLOCK_TALL_CONDENSED ->
                PrayerAndClockPainters.paintTallCondensedClock(context, canvas, bounds, cfg, pal, cal)
            WidgetTemplateId.CLOCK_PLAYFUL_BADGE ->
                PrayerAndClockPainters.paintPlayfulClockBadge(context, canvas, bounds, cfg, pal, cal)
            WidgetTemplateId.CLOCK_ANALOG_HYBRID ->
                PrayerAndClockPainters.paintAnalogHybridWeather(context, canvas, bounds, cfg, pal, weather, cal)
            WidgetTemplateId.CLOCK_HELLO_CALENDAR ->
                PrayerAndClockPainters.paintHelloCalendar(context, canvas, bounds, cfg, pal, cal)

            WidgetTemplateId.WEATHER_TIMELINE ->
                PrayerAndClockPainters.paintWeatherTimeline(context, canvas, bounds, cfg, pal, weather, cal)
            WidgetTemplateId.WEATHER_5DAY_CLOCK ->
                PrayerAndClockPainters.paintWeather5DayClock(context, canvas, bounds, cfg, pal, weather, cal)

            WidgetTemplateId.ISLAMIC_TASBIH ->
                paintTasbih(context, canvas, bounds, cfg, pal, settings.tasbihCount)
            WidgetTemplateId.ISLAMIC_AZKAR ->
                paintAzkar(context, canvas, bounds, pal, settings.zikrIndex)

            WidgetTemplateId.DEVICE_STORAGE_RING ->
                paintDeviceRing(context, canvas, bounds, cfg, pal, stats.storageUsedPercent / 100f, "${stats.storageUsedPercent}%", "${stats.storageFreeGb} GB حر", "التخزين")
            WidgetTemplateId.DEVICE_BATTERY_RING ->
                paintDeviceRing(context, canvas, bounds, cfg, pal, stats.batteryPercent / 100f, "${stats.batteryPercent}%", if (stats.isCharging) "يشحن ⚡" else "لا يشحن", "البطارية")
            WidgetTemplateId.DEVICE_RAM_RING ->
                paintDeviceRing(context, canvas, bounds, cfg, pal, stats.ramUsedPercent / 100f, "${stats.ramUsedPercent}%", "${stats.ramFreeGb} GB", "RAM")
            WidgetTemplateId.DEVICE_BLUETOOTH_RING ->
                paintBluetoothRing(context, canvas, bounds, pal, stats)
            WidgetTemplateId.DEVICE_STEPS_RING ->
                paintDeviceRing(context, canvas, bounds, cfg, pal, (stats.stepsToday / 6000f).coerceIn(0f, 1f), "${(stats.stepsToday * 100 / 6000)}%", "${stats.stepsToday} خطوة", "الخطوات")

            WidgetTemplateId.MEDIA_NOW_PLAYING ->
                paintNowPlaying(context, canvas, bounds, pal)
            WidgetTemplateId.FAMILY_LAUNCHER ->
                paintFamilyLauncher(context, canvas, bounds, pal)
            WidgetTemplateId.PHOTO_FRAME -> Unit
            WidgetTemplateId.CUSTOM_STUDIO ->
                CustomStudioPainter.paint(context, canvas, bounds, cfg, prayer, weather, stats, cal)
        }
        return bmp
    }

    private fun paintTasbih(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        count: Int
    ) {
        val cx = b.centerX()
        val w = b.width()
        val h = b.height()

        // Glossy LCD screen at top
        val lcd = RectF(b.left + w * 0.14f, b.top + h * 0.12f, b.right - w * 0.14f, b.top + h * 0.40f)
        val lcdP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5C0") }
        canvas.drawRoundRect(lcd, 18f, 18f, lcdP)

        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = lcd.height() * 0.62f
            textAlign = Paint.Align.RIGHT
            color = Color.parseColor("#0F172A")
        }
        canvas.drawText(
            PrayerEngine.toArabicDigits("$count", cfg.arabicNumerals),
            lcd.right - 20f, lcd.centerY() + lcd.height() * 0.22f, numP
        )

        // Small Reset button on left, big Count button at center-bottom
        val btnP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
        val resetCx = b.left + w * 0.24f
        val resetCy = b.top + h * 0.54f
        canvas.drawCircle(resetCx, resetCy, h * 0.065f, btnP)
        val rTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.055f
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#0F172A")
        }
        canvas.drawText("↺", resetCx, resetCy + h * 0.02f, rTxt)

        val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 0, 0, 0) }
        val mainCy = b.top + h * 0.72f
        canvas.drawCircle(cx, mainCy, h * 0.19f, ringP)
        canvas.drawCircle(cx, mainCy, h * 0.165f, btnP)

        val tapP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.09f
            textAlign = Paint.Align.CENTER
            color = pal.bgPrimary
        }
        canvas.drawText("+1", cx, mainCy + h * 0.03f, tapP)
    }

    private fun paintAzkar(ctx: Context, canvas: Canvas, b: RectF, pal: ResolvedPalette, zikrIndex: Int) {
        val list = AzkarBank.list
        val zikr = list[(zikrIndex % list.size + list.size) % list.size]
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = b.height() * 0.13f
            textAlign = Paint.Align.RIGHT
            color = pal.accent
        }
        canvas.drawText("ذكر متجدد • اضغط للتالي", b.right - b.width() * 0.07f, b.top + b.height() * 0.28f, titleP)

        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.amiriBold(ctx)
            textSize = b.height() * 0.22f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText(zikr, b.centerX(), b.centerY() + b.height() * 0.16f, bodyP)
    }

    private fun paintDeviceRing(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette,
        fraction: Float,
        pctText: String,
        subText: String,
        titleText: String
    ) {
        val cx = b.centerX()
        val cy = b.centerY()
        val radius = minOf(b.width(), b.height()) * 0.39f
        WidgetDrawHelper.drawDottedGauge(canvas, cx, cy, radius, fraction, pal.accent, pal.text)

        val topP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = radius * 0.19f
            textAlign = Paint.Align.CENTER
            color = pal.accent
        }
        canvas.drawText(titleText, cx, cy - radius * 0.24f, topP)

        val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = radius * 0.34f
            textAlign = Paint.Align.CENTER
            color = pal.text
        }
        canvas.drawText(PrayerEngine.toArabicDigits(pctText, cfg.arabicNumerals), cx, cy + radius * 0.12f, pctP)

        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexMedium(ctx)
            textSize = radius * 0.18f
            textAlign = Paint.Align.CENTER
            color = WidgetDrawHelper.withAlpha(pal.text, 0.78f)
        }
        canvas.drawText(PrayerEngine.toArabicDigits(subText, cfg.arabicNumerals), cx, cy + radius * 0.38f, subP)
    }

    private fun paintBluetoothRing(ctx: Context, canvas: Canvas, b: RectF, pal: ResolvedPalette, stats: DeviceStats) {
        val cx = b.centerX()
        val cy = b.centerY()
        val radius = minOf(b.width(), b.height()) * 0.39f
        val connected = stats.bluetoothConnectedName != null
        WidgetDrawHelper.drawDottedGauge(canvas, cx, cy, radius, if (connected) 1f else 0.05f, pal.accent, pal.text)

        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = radius * 0.22f
            textAlign = Paint.Align.CENTER
            color = if (connected) pal.accent else pal.text
        }
        canvas.drawText(if (connected) "متصل" else "بلوتوث", cx, cy - radius * 0.06f, titleP)

        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexMedium(ctx)
            textSize = radius * 0.16f
            textAlign = Paint.Align.CENTER
            color = WidgetDrawHelper.withAlpha(pal.text, 0.78f)
        }
        val label = when {
            !stats.hasBluetoothPermission -> "اسمح بصلاحية البلوتوث"
            connected -> stats.bluetoothConnectedName!!
            else -> "لا توجد أجهزة متصلة"
        }
        canvas.drawText(label, cx, cy + radius * 0.22f, subP)
    }

    private fun paintPhotoFrame(
        ctx: Context,
        canvas: Canvas,
        b: RectF,
        radiusPx: Float,
        cfg: WidgetInstanceConfig,
        pal: ResolvedPalette
    ) {
        val path = Path().apply { addRoundRect(b, radiusPx, radiusPx, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)

        val loaded = cfg.customPhotoUri?.let { raw ->
            runCatching {
                ctx.contentResolver.openInputStream(Uri.parse(raw))?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull()
        }

        if (loaded != null) {
            val scale = maxOf(b.width() / loaded.width, b.height() / loaded.height)
            val dw = loaded.width * scale
            val dh = loaded.height * scale
            val dst = RectF(b.centerX() - dw / 2f, b.centerY() - dh / 2f, b.centerX() + dw / 2f, b.centerY() + dh / 2f)
            canvas.drawBitmap(loaded, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            loaded.recycle()
        } else {
            WidgetDrawHelper.drawCardBackground(canvas, b, radiusPx, cfg, pal)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = WidgetFonts.plexBold(ctx)
                textSize = b.height() * 0.12f
                textAlign = Paint.Align.CENTER
                color = pal.text
            }
            canvas.drawText("اختر صورة من المحرر", b.centerX(), b.centerY(), p)
        }
        canvas.restore()
    }

    private fun paintNowPlaying(ctx: Context, canvas: Canvas, b: RectF, pal: ResolvedPalette) {
        val media = WidgetsMediaListener.currentMedia
        val w = b.width()
        val h = b.height()
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.22f
            textAlign = Paint.Align.RIGHT
            color = pal.text
        }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexMedium(ctx)
            textSize = h * 0.16f
            textAlign = Paint.Align.RIGHT
            color = pal.accent
        }
        canvas.drawText(media.title.take(26), b.right - w * 0.08f, b.top + h * 0.44f, titleP)
        canvas.drawText(media.artist.take(30), b.right - w * 0.08f, b.top + h * 0.72f, subP)
    }

    private fun paintFamilyLauncher(ctx: Context, canvas: Canvas, b: RectF, pal: ResolvedPalette) {
        val w = b.width()
        val h = b.height()
        val items = listOf("SAVER", "PLAYER", "SENDER")
        val pillP = Paint(Paint.ANTI_ALIAS_FLAG)
        val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFonts.plexBold(ctx)
            textSize = h * 0.19f
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
        }
        items.forEachIndexed { idx, label ->
            val slotW = w * 0.28f
            val x1 = b.left + w * 0.055f + idx * (slotW + w * 0.025f)
            val rect = RectF(x1, b.top + h * 0.22f, x1 + slotW, b.bottom - h * 0.22f)
            pillP.color = WidgetDrawHelper.withAlpha(pal.accent, 0.25f + idx * 0.12f)
            canvas.drawRoundRect(rect, 22f, 22f, pillP)
            canvas.drawText(label, rect.centerX(), rect.centerY() + h * 0.07f, txtP)
        }
    }
}
