package com.abuhaiba.widgets.engine

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import com.abuhaiba.widgets.data.DayCalligraphyStyle
import com.abuhaiba.widgets.renderer.WidgetDrawHelper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.coroutines.resume
import kotlin.math.max

data class DepthWallpaperState(
    val sourceBitmap: Bitmap? = null,
    val foregroundCutout: Bitmap? = null,
    val clockBehindSubject: Boolean = true,
    val clockX: Float = 0.5f,          // 0..1
    val clockY: Float = 0.25f,         // 0..1
    val clockScale: Float = 1.0f,      // 0.5..2.2
    val fontStyle: DayCalligraphyStyle = DayCalligraphyStyle.MODERN_PLEX,
    val clockColorHex: Long = 0xFFFFFFFF,
    val strokeEnabled: Boolean = false,
    val showDate: Boolean = true
)

object DepthWallpaperEngine {

    /**
     * Loads the user's selected portrait scaled cleanly for phone lock/home screen (max 1080x2400).
     */
    suspend fun loadScaledPortrait(context: Context, uri: Uri, targetW: Int = 1080, targetH: Int = 2400): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: return@runCatching null

                // Center-crop scale to exact target aspect ratio for crisp wallpaper output
                val srcW = raw.width.toFloat()
                val srcH = raw.height.toFloat()
                val scale = max(targetW / srcW, targetH / srcH)
                val drawnW = srcW * scale
                val drawnH = srcH * scale
                val dx = (targetW - drawnW) / 2f
                val dy = (targetH - drawnH) / 2f

                val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.save()
                canvas.translate(dx, dy)
                canvas.scale(scale, scale)
                canvas.drawBitmap(raw, 0f, 0f, paint)
                canvas.restore()
                if (raw != out) raw.recycle()
                out
            }.getOrNull()
        }

    /**
     * Runs on-device Google ML Kit Selfie Segmentation to extract a smooth transparent cutout
     * of the person in the photo so the clock can sit naturally BEHIND their head & shoulders.
     */
    suspend fun extractPersonCutout(source: Bitmap): Bitmap? = withContext(Dispatchers.Default) {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        val segmenter = Segmentation.getClient(options)
        val inputImage = InputImage.fromBitmap(source, 0)

        val mask = suspendCancellableCoroutine<com.google.mlkit.vision.segmentation.SegmentationMask?> { cont ->
            segmenter.process(inputImage)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        } ?: return@withContext null

        val maskW = mask.width
        val maskH = mask.height
        val buffer = mask.buffer
        buffer.rewind()

        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val confidences = FloatArray(maskW * maskH)
        for (i in confidences.indices) {
            confidences[i] = buffer.float
        }

        val outPixels = IntArray(w * h)
        for (y in 0 until h) {
            val my = (y * maskH / h).coerceIn(0, maskH - 1)
            val rowOff = my * maskW
            val outOff = y * w
            for (x in 0 until w) {
                val mx = (x * maskW / w).coerceIn(0, maskW - 1)
                val conf = confidences[rowOff + mx]
                // Smooth soft edge feathering between 0.35..0.75 confidence
                val alphaFactor = ((conf - 0.35f) / 0.40f).coerceIn(0f, 1f)
                val px = srcPixels[outOff + x]
                val a = (alphaFactor * 255f).toInt().coerceIn(0, 255)
                outPixels[outOff + x] = Color.argb(a, Color.red(px), Color.green(px), Color.blue(px))
            }
        }

        val cutout = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        cutout.setPixels(outPixels, 0, w, 0, 0, w, h)
        runCatching { segmenter.close() }
        cutout
    }

    /**
     * Composes the 3-layer Depth Wallpaper bitmap:
     * Layer 1 (Back): Full portrait photo
     * Layer 2 (Middle): Stylized Clock & Date (24 fonts, Stroke, Shadow, draggable X/Y)
     * Layer 3 (Front): Segmented person cutout (when clockBehindSubject = true)
     */
    fun composeDepthBitmap(
        context: Context,
        state: DepthWallpaperState,
        cal: Calendar = Calendar.getInstance(),
        targetW: Int = 1080,
        targetH: Int = 2400
    ): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val src = state.sourceBitmap ?: return out

        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, null, android.graphics.Rect(0, 0, targetW, targetH), bmpPaint)

        val drawClockAndDate = {
            val (hh, mm, _) = WidgetDrawHelper.formatClockParts(cal, use24h = false, arabicDigits = false)
            val clockText = "$hh:$mm"
            val cx = state.clockX.coerceIn(0.1f, 0.9f) * targetW
            val cy = state.clockY.coerceIn(0.08f, 0.88f) * targetH

            val tp = WidgetDrawHelper.resolveDayTypeface(context, state.fontStyle)
            val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tp
                textSize = targetW * 0.30f * state.clockScale.coerceIn(0.5f, 2.2f)
                textAlign = Paint.Align.CENTER
                color = state.clockColorHex.toInt()
                setShadowLayer(18f, 0f, 6f, Color.argb(140, 0, 0, 0))
            }
            WidgetDrawHelper.drawTextWithStroke(
                canvas = canvas,
                text = clockText,
                x = cx,
                y = cy,
                maxWidth = targetW * 0.94f,
                paint = clockPaint,
                strokeEnabled = state.strokeEnabled,
                strokeWidth = 4f,
                strokeColor = Color.argb(200, 0, 0, 0),
                minTextSize = 60f
            )

            if (state.showDate) {
                val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = WidgetDrawHelper.resolveDayTypeface(context, state.fontStyle)
                    textSize = targetW * 0.062f * state.clockScale.coerceIn(0.6f, 1.5f)
                    textAlign = Paint.Align.CENTER
                    color = WidgetDrawHelper.withAlpha(state.clockColorHex.toInt(), 0.92f)
                    setShadowLayer(10f, 0f, 3f, Color.argb(150, 0, 0, 0))
                }
                val dateLine = "${PrayerEngine.dayNameAr(cal, tashkeel = true)} • ${cal.get(Calendar.DAY_OF_MONTH)} ${PrayerEngine.monthNameAr(cal)}"
                WidgetDrawHelper.drawTextAutoFit(
                    canvas = canvas,
                    text = dateLine,
                    x = cx,
                    y = cy - clockPaint.textSize * 0.82f,
                    maxWidth = targetW * 0.90f,
                    paint = datePaint,
                    minTextSize = 28f
                )
            }
        }

        if (state.clockBehindSubject && state.foregroundCutout != null) {
            drawClockAndDate()
            canvas.drawBitmap(state.foregroundCutout, null, android.graphics.Rect(0, 0, targetW, targetH), bmpPaint)
        } else {
            drawClockAndDate()
        }

        return out
    }

    suspend fun applyWallpaper(context: Context, bitmap: Bitmap, which: Int): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val mgr = WallpaperManager.getInstance(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    mgr.setBitmap(bitmap, null, true, which)
                } else {
                    mgr.setBitmap(bitmap)
                }
                true
            }.getOrDefault(false)
        }
}
