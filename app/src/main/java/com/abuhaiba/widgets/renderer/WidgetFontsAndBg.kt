package com.abuhaiba.widgets.renderer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import com.abuhaiba.widgets.R
import com.abuhaiba.widgets.data.DayCalligraphyStyle
import com.abuhaiba.widgets.data.GlassStyle
import com.abuhaiba.widgets.data.WidgetInstanceConfig
import com.abuhaiba.widgets.engine.PrayerEngine
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

object WidgetFonts {
    private val cache = mutableMapOf<Int, Typeface>()

    fun byResId(ctx: Context, resId: Int): Typeface =
        cache[resId] ?: (runCatching { ResourcesCompat.getFont(ctx, resId) }.getOrNull() ?: Typeface.DEFAULT_BOLD)
            .also { cache[resId] = it }

    fun plexRegular(ctx: Context): Typeface = byResId(ctx, R.font.plex_arabic_regular)
    fun plexMedium(ctx: Context): Typeface = byResId(ctx, R.font.plex_arabic_medium)
    fun plexBold(ctx: Context): Typeface = byResId(ctx, R.font.plex_arabic_bold)
    fun amiriBold(ctx: Context): Typeface = byResId(ctx, R.font.amiri_bold)
    fun ruqaaBold(ctx: Context): Typeface = byResId(ctx, R.font.aref_ruqaa_bold)
    fun reemKufi(ctx: Context): Typeface = byResId(ctx, R.font.reem_kufi)
}

data class ResolvedPalette(
    val bgPrimary: Int,
    val bgSecondary: Int,
    val text: Int,
    val clock: Int,
    val accent: Int
)

object WidgetDrawHelper {

    fun resolvePalette(context: Context, cfg: WidgetInstanceConfig): ResolvedPalette {
        if (cfg.dynamicWallpaperColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val bg1 = runCatching { context.getColor(android.R.color.system_neutral1_900) }.getOrDefault(cfg.bgColorHex.toInt())
            val bg2 = runCatching { context.getColor(android.R.color.system_accent2_800) }.getOrDefault(cfg.bgSecondaryHex.toInt())
            val acc = runCatching { context.getColor(android.R.color.system_accent1_300) }.getOrDefault(cfg.accentColorHex.toInt())
            val txt = runCatching { context.getColor(android.R.color.system_neutral1_50) }.getOrDefault(cfg.textColorHex.toInt())
            return ResolvedPalette(bg1, bg2, txt, txt, acc)
        }
        return ResolvedPalette(
            bgPrimary = cfg.bgColorHex.toInt(),
            bgSecondary = cfg.bgSecondaryHex.toInt(),
            text = cfg.textColorHex.toInt(),
            clock = cfg.clockColorHex.toInt(),
            accent = cfg.accentColorHex.toInt()
        )
    }

    fun resolveFontResId(style: DayCalligraphyStyle): Int = when (style) {
        DayCalligraphyStyle.RUQAA -> R.font.aref_ruqaa_bold
        DayCalligraphyStyle.RUQAA_INK -> R.font.aref_ruqaa_ink_bold
        DayCalligraphyStyle.AMIRI_KASHIDA -> R.font.amiri_bold
        DayCalligraphyStyle.SCHEHERAZADE -> R.font.scheherazade_new_bold
        DayCalligraphyStyle.GULZAR -> R.font.gulzar_regular
        DayCalligraphyStyle.RAKKAS -> R.font.rakkas_regular
        DayCalligraphyStyle.LALEZAR -> R.font.lalezar_regular
        DayCalligraphyStyle.KATIBEH -> R.font.katibeh_regular
        DayCalligraphyStyle.VIBES -> R.font.vibes_regular
        DayCalligraphyStyle.ALKALAMI -> R.font.alkalami_regular
        DayCalligraphyStyle.LATEEF -> R.font.lateef_bold
        DayCalligraphyStyle.HARMATTAN -> R.font.harmattan_bold
        DayCalligraphyStyle.REEM_KUFI -> R.font.reem_kufi
        DayCalligraphyStyle.REEM_KUFI_FUN -> R.font.reem_kufi_fun_bold
        DayCalligraphyStyle.QAHIRI -> R.font.qahiri_regular
        DayCalligraphyStyle.JOMHURIA -> R.font.jomhuria_regular
        DayCalligraphyStyle.EL_MESSIRI -> R.font.el_messiri_bold
        DayCalligraphyStyle.CAIRO -> R.font.cairo_bold
        DayCalligraphyStyle.TAJAWAL -> R.font.tajawal_bold
        DayCalligraphyStyle.CHANGA -> R.font.changa_bold
        DayCalligraphyStyle.MARHEY -> R.font.marhey_bold
        DayCalligraphyStyle.LEMONADA -> R.font.lemonada_bold
        DayCalligraphyStyle.MODERN_PLEX -> R.font.plex_arabic_bold
        DayCalligraphyStyle.ENGLISH_BADGE -> R.font.plex_arabic_bold
    }

    fun resolveDayTypeface(context: Context, style: DayCalligraphyStyle): Typeface =
        WidgetFonts.byResId(context, resolveFontResId(style))

    fun applyFontShadow(paint: Paint, cfg: WidgetInstanceConfig, radius: Float = 8f) {
        if (cfg.fontShadowEnabled) {
            val r = if (cfg.shadowRadius > 0f) cfg.shadowRadius else radius
            paint.setShadowLayer(r, cfg.shadowOffsetX, cfg.shadowOffsetY, cfg.shadowColorHex.toInt())
        } else {
            paint.clearShadowLayer()
        }
    }

    fun dayScaleFactor(cfg: WidgetInstanceConfig): Float =
        (cfg.dayFontScale.coerceIn(60, 160) / 100f)

    fun formatDayTitle(cal: Calendar, cfg: WidgetInstanceConfig): String {
        return when (cfg.dayStyle) {
            DayCalligraphyStyle.ENGLISH_BADGE -> PrayerEngine.dayNameEn(cal)
            else -> {
                val base = PrayerEngine.dayNameAr(cal, tashkeel = cfg.showTashkeel)
                if (cfg.kashidaLength > 0) PrayerEngine.applyKashida(base, cfg.kashidaLength) else base
            }
        }
    }

    /**
     * Draws text centered at (x, y) while automatically reducing textSize if it exceeds maxWidth.
     * Ensures dramatic Kashida-stretched titles never clip at widget edges.
     */
    fun drawTextAutoFit(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint,
        minTextSize: Float = 14f
    ) {
        val originalSize = paint.textSize
        val measured = paint.measureText(text)
        if (measured > maxWidth && measured > 0f) {
            val scaled = (originalSize * (maxWidth / measured)).coerceAtLeast(minTextSize)
            paint.textSize = scaled
        }
        canvas.drawText(text, x, y, paint)
        paint.textSize = originalSize
    }

    /**
     * Draws text with optional outer stroke (outline), preserving fill color, shadow, and auto-fit width.
     */
    fun drawTextWithStroke(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint,
        strokeEnabled: Boolean,
        strokeWidth: Float,
        strokeColor: Int,
        minTextSize: Float = 14f
    ) {
        if (!strokeEnabled || strokeWidth <= 0.1f) {
            drawTextAutoFit(canvas, text, x, y, maxWidth, paint, minTextSize)
            return
        }
        val originalSize = paint.textSize
        val measured = paint.measureText(text)
        if (measured > maxWidth && measured > 0f) {
            paint.textSize = (originalSize * (maxWidth / measured)).coerceAtLeast(minTextSize)
        }
        val strokePaint = Paint(paint).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth * 2f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = strokeColor
        }
        canvas.drawText(text, x, y, strokePaint)
        paint.clearShadowLayer()
        canvas.drawText(text, x, y, paint)
        paint.textSize = originalSize
    }

    /**
     * Draws a genuinely transparent crescent moon using Path.Op.DIFFERENCE so it looks crisp
     * on frosted glass and transparent gradient widgets.
     */
    fun drawCrescent(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val outer = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
        val inner = Path().apply {
            addCircle(cx + radius * 0.44f, cy - radius * 0.14f, radius * 0.84f, Path.Direction.CW)
        }
        val crescent = Path().apply { op(outer, inner, Path.Op.DIFFERENCE) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawPath(crescent, paint)
    }

    fun withAlpha(color: Int, alpha01: Float): Int {
        val a = (alpha01.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun drawCardBackground(
        canvas: Canvas,
        bounds: RectF,
        radiusPx: Float,
        cfg: WidgetInstanceConfig,
        palette: ResolvedPalette
    ) {
        val baseAlpha = (cfg.glassOpacityPercent.coerceIn(10, 100) / 100f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (cfg.glassStyle) {
            GlassStyle.SOLID -> {
                fillPaint.color = withAlpha(palette.bgPrimary, baseAlpha)
            }
            GlassStyle.FROSTED_GLASS -> {
                val frostedAlpha = (baseAlpha * 0.72f).coerceIn(0.12f, 0.90f)
                fillPaint.shader = LinearGradient(
                    bounds.left, bounds.top, bounds.right, bounds.bottom,
                    withAlpha(palette.bgPrimary, frostedAlpha),
                    withAlpha(palette.bgSecondary, frostedAlpha * 0.92f),
                    Shader.TileMode.CLAMP
                )
            }
            GlassStyle.GLASS_GRADIENT -> {
                val falloff = (cfg.glassGradientStrength.coerceIn(0, 100) / 100f)
                val topAlpha = (baseAlpha * 0.85f).coerceIn(0.16f, 0.95f)
                val bottomAlpha = (topAlpha * (1f - falloff * 0.78f)).coerceIn(0.06f, topAlpha)
                fillPaint.shader = LinearGradient(
                    bounds.left, bounds.top, bounds.right, bounds.bottom,
                    intArrayOf(
                        withAlpha(palette.bgPrimary, topAlpha),
                        withAlpha(palette.bgSecondary, (topAlpha + bottomAlpha) / 2f),
                        withAlpha(palette.bgPrimary, bottomAlpha)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        }
        canvas.drawRoundRect(bounds, radiusPx, radiusPx, fillPaint)

        // Frosted glass sheen + crisp specular border
        if (cfg.glassStyle != GlassStyle.SOLID) {
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    bounds.left, bounds.top, bounds.left, bounds.top + bounds.height() * 0.45f,
                    Color.argb(42, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(bounds, radiusPx, radiusPx, sheenPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (bounds.width() * 0.0045f).coerceAtLeast(1.8f)
                shader = LinearGradient(
                    bounds.left, bounds.top, bounds.right, bounds.bottom,
                    Color.argb(115, 255, 255, 255),
                    Color.argb(30, 255, 255, 255),
                    Shader.TileMode.CLAMP
                )
            }
            val inset = borderPaint.strokeWidth / 2f
            val borderRect = RectF(
                bounds.left + inset,
                bounds.top + inset,
                bounds.right - inset,
                bounds.bottom - inset
            )
            canvas.drawRoundRect(borderRect, radiusPx, radiusPx, borderPaint)
        }
    }

    /**
     * Draws Roofa-style dotted/solid circular progress gauge (used in Next Prayer, Storage, Battery, RAM, Steps).
     */
    fun drawDottedGauge(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        fraction: Float,
        activeColor: Int,
        trackColor: Int,
        dots: Int = 36
    ) {
        val dotRadius = (radius * 0.042f).coerceAtLeast(2.2f)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(trackColor, 0.42f)
        }
        val activeSteps = (dots * fraction.coerceIn(0f, 1f)).toInt()
        for (i in 0 until dots) {
            val angleRad = Math.toRadians((-90.0 + (360.0 * i / dots)))
            val x = cx + (radius * cos(angleRad)).toFloat()
            val y = cy + (radius * sin(angleRad)).toFloat()
            if (i >= activeSteps) {
                canvas.drawCircle(x, y, dotRadius, dotPaint)
            }
        }

        if (fraction > 0.01f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dotRadius * 2.5f
                strokeCap = Paint.Cap.ROUND
                color = activeColor
            }
            val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(arcRect, -90f, 360f * fraction.coerceIn(0f, 1f), false, arcPaint)
        }
    }

    /**
     * Draws subtle arabesque corner flourishes for classic calligraphy cards (Roofa 5 & 7).
     */
    fun drawCornerFlourish(canvas: Canvas, bounds: RectF, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (bounds.width() * 0.004f).coerceAtLeast(1.5f)
            this.color = withAlpha(color, 0.22f)
        }
        val s = bounds.height() * 0.20f
        // Top-right & bottom-left graceful curves
        val path = Path().apply {
            moveTo(bounds.right - s * 1.4f, bounds.top + s * 0.25f)
            quadTo(bounds.right - s * 0.35f, bounds.top + s * 0.25f, bounds.right - s * 0.25f, bounds.top + s * 1.3f)
            moveTo(bounds.right - s * 0.9f, bounds.top + s * 0.45f)
            quadTo(bounds.right - s * 0.45f, bounds.top + s * 0.45f, bounds.right - s * 0.45f, bounds.top + s * 0.95f)

            moveTo(bounds.left + s * 1.4f, bounds.bottom - s * 0.25f)
            quadTo(bounds.left + s * 0.35f, bounds.bottom - s * 0.25f, bounds.left + s * 0.25f, bounds.bottom - s * 1.3f)
            moveTo(bounds.left + s * 0.9f, bounds.bottom - s * 0.45f)
            quadTo(bounds.left + s * 0.45f, bounds.bottom - s * 0.45f, bounds.left + s * 0.45f, bounds.bottom - s * 0.95f)
        }
        canvas.drawPath(path, p)
    }

    fun formatClockParts(cal: Calendar, use24h: Boolean, arabicDigits: Boolean): Triple<String, String, String> {
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val h = if (use24h) h24 else {
            val v = h24 % 12
            if (v == 0) 12 else v
        }
        val hh = PrayerEngine.toArabicDigits(String.format("%02d", h), arabicDigits)
        val mm = PrayerEngine.toArabicDigits(String.format("%02d", m), arabicDigits)
        val amPm = if (h24 >= 12) "PM" else "AM"
        return Triple(hh, mm, amPm)
    }
}
