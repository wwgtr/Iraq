package com.quran.techcsl.prayer

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/** A supported city for prayer-time calculation — ported verbatim from the Flutter app. */
data class PrayerCity(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** Fixed UTC offset in hours (e.g. 3 for Iraq, 3.5 for Iran). */
    val timezone: Double,
)

val prayerCities = listOf(
    PrayerCity("النجف الأشرف", 31.9884, 44.3153, 3.0),
    PrayerCity("كربلاء المقدسة", 32.616, 44.0249, 3.0),
    PrayerCity("بغداد", 33.3152, 44.3661, 3.0),
    PrayerCity("البصرة", 30.5081, 47.7835, 3.0),
    PrayerCity("قم المقدسة", 34.6416, 50.8746, 3.5),
    PrayerCity("مشهد المقدسة", 36.2605, 59.6168, 3.5),
    PrayerCity("بيروت", 33.8938, 35.5018, 3.0),
    PrayerCity("دمشق", 33.5138, 36.2765, 3.0),
    PrayerCity("صنعاء", 15.3694, 44.191, 3.0),
    PrayerCity("المنامة", 26.2285, 50.586, 3.0),
    PrayerCity("القطيف", 26.5196, 50.0115, 3.0),
    PrayerCity("الكويت", 29.3759, 47.9774, 3.0),
    PrayerCity("مسقط", 23.588, 58.3829, 4.0),
)

/** A calculation convention. [isha]/[maghrib] are either a degree angle or a "N min" string. */
data class PrayerMethod(
    val name: String,
    val label: String,
    val fajrAngle: Double,
    val isha: Any,
    val maghrib: Any,
    val midnightIsJafari: Boolean,
)

val prayerMethods = listOf(
    PrayerMethod("Jafari", "الجعفري (معهد لوفا، قم)", 16.0, 14.0, 4.0, true),
    PrayerMethod("Tehran", "معهد الجيوفيزياء، طهران", 17.7, 14.0, 4.5, true),
    PrayerMethod("MWL", "رابطة العالم الإسلامي", 18.0, 17.0, "0 min", false),
    PrayerMethod("Karachi", "جامعة العلوم الإسلامية، كراتشي", 18.0, 18.0, "0 min", false),
    PrayerMethod("Egypt", "الهيئة المصرية العامة للمساحة", 19.5, 17.5, "0 min", false),
    PrayerMethod("Makkah", "جامعة أم القرى، مكة المكرمة", 18.5, "90 min", "0 min", false),
    PrayerMethod("ISNA", "الجمعية الإسلامية لأمريكا الشمالية", 15.0, 15.0, "0 min", false),
)

val prayerKeys = listOf("imsak", "fajr", "sunrise", "dhuhr", "asr", "sunset", "maghrib", "isha", "midnight")
val mainPrayerKeys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
val prayerLabels = mapOf(
    "imsak" to "الإمساك",
    "fajr" to "الفجر",
    "sunrise" to "الشروق",
    "dhuhr" to "الظهر",
    "asr" to "العصر",
    "sunset" to "الغروب",
    "maghrib" to "المغرب",
    "isha" to "العشاء",
    "midnight" to "منتصف الليل",
)

/** Epoch-millis (UTC) prayer times for one day at one city, keyed by [prayerKeys]. */
data class PrayerTimesResult(val dayEpochMillis: Long, val city: PrayerCity, val times: Map<String, Long>)

/**
 * Offline port of the PrayTimes-style calculation engine the Flutter app used (same formulas,
 * same default "Jafari" method) — no network call, pure astronomy, works anywhere/anytime.
 */
object PrayerMath {
    private fun sinD(d: Double) = sin(d * PI / 180)
    private fun cosD(d: Double) = cos(d * PI / 180)
    private fun tanD(d: Double) = tan(d * PI / 180)
    private fun arcsinD(v: Double) = asin(v) * 180 / PI
    private fun arccosD(v: Double) = acos(v) * 180 / PI
    private fun arctan2D(y: Double, x: Double) = atan2(y, x) * 180 / PI
    private fun arccotD(v: Double) = atan(1 / v) * 180 / PI

    private fun fix(value: Double, range: Double): Double {
        val result = value - range * floor(value / range)
        return if (result < 0) result + range else result
    }
    private fun fixAngle(v: Double) = fix(v, 360.0)
    private fun fixHour(v: Double) = fix(v, 24.0)
    private fun timeDiff(t1: Double, t2: Double) = fix(t2 - t1, 24.0)

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + (2 - a + floor(a / 4)) - 1524.5
    }

    private fun evaluate(value: Any): Double = when (value) {
        is Number -> value.toDouble()
        is String -> Regex("-?\\d+(\\.\\d+)?").find(value)?.value?.toDouble() ?: Double.NaN
        else -> Double.NaN
    }
    private fun isMinutes(value: Any): Boolean = value is String && value.contains("min")

    private data class SunPosition(val declination: Double, val equation: Double)

    /** [year]/[month]/[day] are the Gregorian calendar date to compute for, in the city's own civil day. */
    fun calculate(year: Int, month: Int, day: Int, city: PrayerCity, method: PrayerMethod): PrayerTimesResult {
        val imsakSetting: Any = "10 min"
        val dhuhrSetting: Any = "0 min"

        val latitude = city.latitude
        val longitude = city.longitude
        val timezone = city.timezone
        val jDate = julianDate(year, month, day) - longitude / (15 * 24)

        fun sunPosition(julian: Double): SunPosition {
            val d = julian - 2451545.0
            val g = fixAngle(357.529 + 0.98560028 * d)
            val q = fixAngle(280.459 + 0.98564736 * d)
            val l = fixAngle(q + 1.915 * sinD(g) + 0.02 * sinD(2 * g))
            val e = 23.439 - 0.00000036 * d
            val rightAscension = arctan2D(cosD(e) * sinD(l), cosD(l)) / 15
            return SunPosition(
                declination = arcsinD(sinD(e) * sinD(l)),
                equation = q / 15 - fixHour(rightAscension),
            )
        }

        fun midDay(time: Double) = fixHour(12 - sunPosition(jDate + time).equation)

        fun sunAngleTime(angle: Double, time: Double, ccw: Boolean = false): Double {
            val declination = sunPosition(jDate + time).declination
            val noon = midDay(time)
            val hours = (1.0 / 15.0) * arccosD(
                (-sinD(angle) - sinD(declination) * sinD(latitude)) / (cosD(declination) * cosD(latitude)),
            )
            return noon + if (ccw) -hours else hours
        }

        fun asrTime(factor: Double, time: Double): Double {
            val declination = sunPosition(jDate + time).declination
            val angle = -arccotD(factor + tanD(abs(latitude - declination)))
            return sunAngleTime(angle, time)
        }

        fun compute(times: Map<String, Double>): MutableMap<String, Double> {
            val t = times.mapValues { it.value / 24 }
            val riseSetAngle = 0.833
            return mutableMapOf(
                "imsak" to sunAngleTime(evaluate(imsakSetting), t.getValue("imsak"), ccw = true),
                "fajr" to sunAngleTime(method.fajrAngle, t.getValue("fajr"), ccw = true),
                "sunrise" to sunAngleTime(riseSetAngle, t.getValue("sunrise"), ccw = true),
                "dhuhr" to midDay(t.getValue("dhuhr")),
                "asr" to asrTime(1.0, t.getValue("asr")),
                "sunset" to sunAngleTime(riseSetAngle, t.getValue("sunset")),
                "maghrib" to sunAngleTime(evaluate(method.maghrib), t.getValue("maghrib")),
                "isha" to sunAngleTime(evaluate(method.isha), t.getValue("isha")),
            )
        }

        fun nightPortion(night: Double) = night / 2 // "NightMiddle" high-latitude rule, same default as the Flutter app

        fun adjust(time: Double, base: Double, night: Double, ccw: Boolean = false): Double {
            val portion = nightPortion(night)
            val difference = if (ccw) timeDiff(time, base) else timeDiff(base, time)
            if (!time.isFinite() || difference > portion) {
                return base + if (ccw) -portion else portion
            }
            return time
        }

        fun adjustHighLatitudes(times: MutableMap<String, Double>): MutableMap<String, Double> {
            val night = timeDiff(times.getValue("sunset"), times.getValue("sunrise"))
            times["imsak"] = adjust(times.getValue("imsak"), times.getValue("sunrise"), night, ccw = true)
            times["fajr"] = adjust(times.getValue("fajr"), times.getValue("sunrise"), night, ccw = true)
            times["isha"] = adjust(times.getValue("isha"), times.getValue("sunset"), night)
            times["maghrib"] = adjust(times.getValue("maghrib"), times.getValue("sunset"), night)
            return times
        }

        var times = mutableMapOf(
            "imsak" to 5.0, "fajr" to 5.0, "sunrise" to 6.0, "dhuhr" to 12.0,
            "asr" to 13.0, "sunset" to 18.0, "maghrib" to 18.0, "isha" to 18.0,
        )
        times = compute(times)
        times = times.mapValues { it.value + timezone - longitude / 15 }.toMutableMap()
        times = adjustHighLatitudes(times)

        if (isMinutes(imsakSetting)) times["imsak"] = times.getValue("fajr") - evaluate(imsakSetting) / 60
        if (isMinutes(method.maghrib)) times["maghrib"] = times.getValue("sunset") + evaluate(method.maghrib) / 60
        if (isMinutes(method.isha)) times["isha"] = times.getValue("maghrib") + evaluate(method.isha) / 60
        times["dhuhr"] = times.getValue("dhuhr") + evaluate(dhuhrSetting) / 60
        times["midnight"] = if (method.midnightIsJafari) {
            times.getValue("sunset") + timeDiff(times.getValue("sunset"), times.getValue("fajr")) / 2
        } else {
            times.getValue("sunset") + timeDiff(times.getValue("sunset"), times.getValue("sunrise")) / 2
        }

        // `times` are already in the city's own civil wall-clock hours (the formula above added
        // `city.timezone` as a fixed UTC offset) — so epoch conversion must use that same fixed
        // offset, not the device's local time zone, which may be a different city entirely.
        val offsetMinutes = (timezone * 60).toInt()
        val sign = if (offsetMinutes >= 0) "+" else "-"
        val absMinutes = abs(offsetMinutes)
        val offsetId = "GMT$sign${(absMinutes / 60).toString().padStart(2, '0')}:${(absMinutes % 60).toString().padStart(2, '0')}"
        val cityZone = TimeZone.getTimeZone(offsetId)

        fun toEpochMillis(hours: Double): Long {
            val adjusted = fixHour(hours + 0.5 / 60)
            val hour = floor(adjusted).toInt()
            val minute = floor((adjusted - hour) * 60).toInt()
            val cal = Calendar.getInstance(cityZone)
            cal.set(year, month - 1, day, hour, minute, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        val dayCal = Calendar.getInstance(cityZone).apply { set(year, month - 1, day, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
        return PrayerTimesResult(
            dayEpochMillis = dayCal.timeInMillis,
            city = city,
            times = times.mapValues { toEpochMillis(it.value) },
        )
    }
}
