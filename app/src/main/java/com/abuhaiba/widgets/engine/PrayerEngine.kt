package com.abuhaiba.widgets.engine

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import com.abuhaiba.widgets.data.AppGlobalSettings
import com.abuhaiba.widgets.data.PrayerCalcMethod
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class PrayerEntry(
    val id: String,
    val nameAr: String,
    val minutesOfDay: Int,
    val time12: String,
    val time24: String
)

data class PrayerDayInfo(
    val prayers: List<PrayerEntry>,
    val nextPrayerIndex: Int,
    val remainingMillis: Long,
    val remainingFormatted: String,
    val hijriDay: Int,
    val hijriMonthAr: String,
    val hijriMonthEn: String,
    val hijriYear: Int,
    val daysToRamadan: Int
)

object PrayerEngine {

    private val hijriMonthsAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val hijriMonthsEn = listOf(
        "MUHARRAM", "SAFAR", "RABI I", "RABI II",
        "JUMADA I", "JUMADA II", "RAJAB", "SHABAN",
        "RAMADAN", "SHAWWAL", "DHU AL-QADAH", "DHU AL-HIJJAH"
    )

    private val arabicDays = mapOf(
        Calendar.SATURDAY to "السبت",
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة"
    )

    private val arabicDaysTashkeel = mapOf(
        Calendar.SATURDAY to "السَّبْت",
        Calendar.SUNDAY to "الأَحَد",
        Calendar.MONDAY to "الإِثْنَين",
        Calendar.TUESDAY to "الثُّلَاثَاء",
        Calendar.WEDNESDAY to "الأَرْبِعَاء",
        Calendar.THURSDAY to "الخَمِيس",
        Calendar.FRIDAY to "الجُمُعَة"
    )

    private val englishDays = mapOf(
        Calendar.SATURDAY to "SATURDAY",
        Calendar.SUNDAY to "SUNDAY",
        Calendar.MONDAY to "MONDAY",
        Calendar.TUESDAY to "TUESDAY",
        Calendar.WEDNESDAY to "WEDNESDAY",
        Calendar.THURSDAY to "THURSDAY",
        Calendar.FRIDAY to "FRIDAY"
    )

    private val gregorianMonthsAr = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val gregorianMonthsEn = listOf(
        "JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE",
        "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER"
    )

    fun dayNameAr(cal: Calendar, tashkeel: Boolean = false): String {
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (tashkeel) arabicDaysTashkeel[dow] ?: "السَّبْت"
        else arabicDays[dow] ?: "السبت"
    }

    fun dayNameEn(cal: Calendar): String = englishDays[cal.get(Calendar.DAY_OF_WEEK)] ?: "SATURDAY"
    fun monthNameAr(cal: Calendar): String = gregorianMonthsAr[cal.get(Calendar.MONTH).coerceIn(0, 11)]
    fun monthNameEn(cal: Calendar): String = gregorianMonthsEn[cal.get(Calendar.MONTH).coerceIn(0, 11)]

    /**
     * Inserts Arabic Kashida (U+0640) at the optimal calligraphic stretch point inside day/month names
     * e.g. "السبت" with kashidaLength=6 -> "الســــــبت"
     */
    fun applyKashida(word: String, count: Int): String {
        if (count <= 0 || word.length < 3) return word
        val tatweel = "ـ".repeat(count.coerceIn(0, 24))
        val nonJoiningAfter = setOf('ا', 'أ', 'إ', 'آ', 'د', 'ذ', 'ر', 'ز', 'و', 'ؤ', 'ة', 'ى', 'ء')
        // Prefer stretching before the last 1-2 letters if the preceding letter connects forward
        for (idx in (word.length - 2) downTo 1) {
            val ch = word[idx - 1]
            if (ch.isLetter() && ch !in nonJoiningAfter && word[idx] != ' ') {
                return word.substring(0, idx) + tatweel + word.substring(idx)
            }
        }
        return word
    }

    fun toArabicDigits(input: String, useArabic: Boolean): String {
        if (!useArabic) return input
        val arabic = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val sb = StringBuilder(input.length)
        for (c in input) {
            if (c in '0'..'9') sb.append(arabic[c - '0']) else sb.append(c)
        }
        return sb.toString()
    }

    fun computeToday(settings: AppGlobalSettings, now: Calendar = Calendar.getInstance()): PrayerDayInfo {
        val tzHours = TimeZone.getDefault().getOffset(now.timeInMillis) / 3_600_000.0
        val y = now.get(Calendar.YEAR)
        val m = now.get(Calendar.MONTH) + 1
        val d = now.get(Calendar.DAY_OF_MONTH)

        val times = calculateSolarPrayers(
            year = y,
            month = m,
            day = d,
            lat = settings.latitude,
            lon = settings.longitude,
            tz = tzHours,
            method = settings.calcMethod
        )

        val entries = listOf(
            buildEntry("fajr", "الفجر", times[0]),
            buildEntry("sunrise", "الشروق", times[1]),
            buildEntry("dhuhr", "الظهر", times[2]),
            buildEntry("asr", "العصر", times[3]),
            buildEntry("maghrib", "المغرب", times[4]),
            buildEntry("isha", "العشاء", times[5])
        )

        val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val nowSecs = now.get(Calendar.SECOND)
        val nextIdxRaw = entries.indexOfFirst { it.minutesOfDay > nowMins }
        val nextIdx = if (nextIdxRaw >= 0) nextIdxRaw else 0
        val targetMins = if (nextIdxRaw >= 0) {
            entries[nextIdx].minutesOfDay - nowMins
        } else {
            (24 * 60 - nowMins) + entries[0].minutesOfDay
        }
        val remMillis = ((targetMins * 60L) - nowSecs).coerceAtLeast(0L) * 1000L
        val remH = (remMillis / 3_600_000L).toInt()
        val remM = ((remMillis % 3_600_000L) / 60_000L).toInt()
        val remFormatted = String.format("%02d:%02d", remH, remM)

        // Hijri date using Android ICU UmmAlQuraCalendar
        val islamic = IslamicCalendar(ULocale("@calendar=islamic-umalqura")).apply {
            timeInMillis = now.timeInMillis
        }
        val hDay = islamic.get(IslamicCalendar.DAY_OF_MONTH)
        val hMonth = islamic.get(IslamicCalendar.MONTH).coerceIn(0, 11)
        val hYear = islamic.get(IslamicCalendar.YEAR)

        // Days until next Ramadan (month index 8 = Ramadan)
        val ramadanTarget = IslamicCalendar(ULocale("@calendar=islamic-umalqura")).apply {
            val targetYear = if (hMonth < 8 || (hMonth == 8 && hDay == 1)) hYear else hYear + 1
            set(targetYear, 8, 1, 0, 0, 0)
        }
        val diffDays = ((ramadanTarget.timeInMillis - now.timeInMillis) / 86_400_000L).toInt().coerceAtLeast(0)

        return PrayerDayInfo(
            prayers = entries,
            nextPrayerIndex = nextIdx,
            remainingMillis = remMillis,
            remainingFormatted = remFormatted,
            hijriDay = hDay,
            hijriMonthAr = hijriMonthsAr[hMonth],
            hijriMonthEn = hijriMonthsEn[hMonth],
            hijriYear = hYear,
            daysToRamadan = if (hMonth == 8) 0 else diffDays
        )
    }

    private fun buildEntry(id: String, nameAr: String, decimalHour: Double): PrayerEntry {
        val totalMins = ((decimalHour * 60.0).toInt() % 1440 + 1440) % 1440
        val h24 = totalMins / 60
        val m = totalMins % 60
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return PrayerEntry(
            id = id,
            nameAr = nameAr,
            minutesOfDay = totalMins,
            time12 = String.format("%02d:%02d", h12, m),
            time24 = String.format("%02d:%02d", h24, m)
        )
    }

    /**
     * Standard astronomical solar calculation (Jean Meeus / PrayTimes).
     * Returns [Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha] in local decimal hours.
     */
    private fun calculateSolarPrayers(
        year: Int,
        month: Int,
        day: Int,
        lat: Double,
        lon: Double,
        tz: Double,
        method: PrayerCalcMethod
    ): List<Double> {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5

        fun sunPos(jdVal: Double): Pair<Double, Double> {
            val d = jdVal - 2451545.0
            val g = fixAngle(357.529 + 0.98560028 * d)
            val q = fixAngle(280.459 + 0.98564736 * d)
            val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
            val e = 23.439 - 0.00000036 * d
            val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
            val eqt = q / 15.0 - fixHour(ra)
            val decl = darcsin(dsin(e) * dsin(l))
            return decl to eqt
        }

        fun midDay(time: Double): Double {
            val (_, eqt) = sunPos(jd + time)
            return fixHour(12.0 - eqt)
        }

        fun sunAngleTime(angle: Double, time: Double, ccw: Boolean): Double {
            val (decl, _) = sunPos(jd + time)
            val noon = midDay(time)
            val num = -dsin(angle) - dsin(decl) * dsin(lat)
            val den = dcos(decl) * dcos(lat)
            val ratio = (num / den).coerceIn(-0.9999, 0.9999)
            val t = darccos(ratio) / 15.0
            return noon + if (ccw) -t else t
        }

        fun asrTime(factor: Double, time: Double): Double {
            val (decl, _) = sunPos(jd + time)
            val angle = -darccot(factor + dtan(abs(lat - decl)))
            return sunAngleTime(angle, time, ccw = false)
        }

        val fajr = sunAngleTime(method.fajrAngle, 5.0 / 24.0, ccw = true)
        val sunrise = sunAngleTime(0.833, 6.0 / 24.0, ccw = true)
        val dhuhr = midDay(12.0 / 24.0)
        val asr = asrTime(1.0, 13.0 / 24.0) // Shafi/Standard
        val maghrib = sunAngleTime(0.833, 18.0 / 24.0, ccw = false)
        val isha = if (method.ishaMinutes > 0) {
            maghrib + method.ishaMinutes / 60.0
        } else {
            sunAngleTime(method.ishaAngle, 18.0 / 24.0, ccw = false)
        }

        val shift = tz - lon / 15.0
        return listOf(fajr, sunrise, dhuhr, asr, maghrib, isha).map { fixHour(it + shift) }
    }

    private fun dtr(d: Double) = d * PI / 180.0
    private fun rtd(r: Double) = r * 180.0 / PI
    private fun dsin(d: Double) = sin(dtr(d))
    private fun dcos(d: Double) = cos(dtr(d))
    private fun dtan(d: Double) = tan(dtr(d))
    private fun darcsin(x: Double) = rtd(asin(x))
    private fun darccos(x: Double) = rtd(acos(x))
    private fun darctan2(y: Double, x: Double) = rtd(atan2(y, x))
    private fun darccot(x: Double) = rtd(atan2(1.0, x))
    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)
}
