package com.londkirs.mazkirut.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/** A place for computing the times of the day. */
data class Place(val name: String, val lat: Double, val lon: Double, val candleMinutes: Int = 20)

/** Israeli cities (coordinates are public geographic facts). Jerusalem lights candles 40 minutes early. */
object Places {
    val all = listOf(
        Place("ירושלים", 31.778, 35.235, 40),
        Place("בני ברק", 32.084, 34.835),
        Place("תל אביב", 32.085, 34.781),
        Place("חיפה", 32.794, 34.989, 30),
        Place("פתח תקווה", 32.087, 34.887),
        Place("בית שמש", 31.745, 34.988, 30),
        Place("מודיעין עילית", 31.933, 35.043),
        Place("ביתר עילית", 31.697, 35.115, 40),
        Place("אלעד", 32.052, 34.951),
        Place("אשדוד", 31.804, 34.655),
        Place("אשקלון", 31.669, 34.571),
        Place("רחובות", 31.894, 34.809),
        Place("ראשון לציון", 31.964, 34.804),
        Place("רמת גן", 32.068, 34.824),
        Place("נתניה", 32.321, 34.853),
        Place("הרצליה", 32.166, 34.844),
        Place("כפר סבא", 32.175, 34.907),
        Place("רעננה", 32.184, 34.871),
        Place("מודיעין", 31.899, 35.008),
        Place("חדרה", 32.434, 34.919),
        Place("קריית גת", 31.610, 34.764),
        Place("נתיבות", 31.421, 34.588),
        Place("אופקים", 31.314, 34.620),
        Place("באר שבע", 31.252, 34.791),
        Place("דימונה", 31.069, 35.033),
        Place("אילת", 29.558, 34.952),
        Place("צפת", 32.966, 35.496, 30),
        Place("טבריה", 32.795, 35.531, 30),
        Place("עפולה", 32.607, 35.289),
        Place("נהריה", 33.006, 35.094),
        Place("כרמיאל", 32.919, 35.296),
        Place("עמנואל", 32.161, 35.135),
    )
    val default = all.first()
    fun byName(name: String?): Place = all.firstOrNull { it.name == name } ?: default
}

/** The halachic times of one day, in local time. Null = the sun does not reach that angle. */
data class DayTimes(
    val alot: LocalTime?,
    val sunrise: LocalTime?,
    val shmaMga: LocalTime?,
    val shmaGra: LocalTime?,
    val tfilaGra: LocalTime?,
    val chatzot: LocalTime?,
    val minchaGedola: LocalTime?,
    val plag: LocalTime?,
    val candles: LocalTime?,
    val sunset: LocalTime?,
    val tzeit: LocalTime?,
    val tzeitRabbeinuTam: LocalTime?,
)

/**
 * Sunrise, sunset and the times of the day, computed offline at sea level with the standard
 * almanac sunrise algorithm (accurate to about a minute or two). Pure Kotlin, unit-tested.
 */
object Zmanim {
    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun norm(v: Double, range: Double): Double { var x = v % range; if (x < 0) x += range; return x }

    /** UTC hours of the moment the sun crosses [zenith] degrees, rising or setting. */
    private fun utcHours(date: LocalDate, lat: Double, lon: Double, zenith: Double, rising: Boolean): Double? {
        val n = date.dayOfYear
        val lngHour = lon / 15.0
        val t = n + ((if (rising) 6.0 else 18.0) - lngHour) / 24.0
        val m = 0.9856 * t - 3.289
        val l = norm(m + 1.916 * sin(rad(m)) + 0.020 * sin(rad(2 * m)) + 282.634, 360.0)
        var ra = norm(deg(atan(0.91764 * tan(rad(l)))), 360.0)
        ra += floor(l / 90.0) * 90.0 - floor(ra / 90.0) * 90.0
        ra /= 15.0
        val sinDec = 0.39782 * sin(rad(l))
        val cosDec = cos(asin(sinDec))
        val cosH = (cos(rad(zenith)) - sinDec * sin(rad(lat))) / (cosDec * cos(rad(lat)))
        if (cosH > 1 || cosH < -1) return null
        val h = (if (rising) 360.0 - deg(acos(cosH)) else deg(acos(cosH))) / 15.0
        val localMean = h + ra - 0.06571 * t - 6.622
        return norm(localMean - lngHour, 24.0)
    }

    private fun at(date: LocalDate, utcHours: Double?, zone: ZoneId): LocalTime? {
        utcHours ?: return null
        val seconds = (utcHours * 3600).toLong()
        val utc = date.atStartOfDay(ZoneId.of("UTC")).plusSeconds(seconds)
        return utc.withZoneSameInstant(zone).toLocalTime()
    }

    fun sunrise(date: LocalDate, place: Place, zone: ZoneId): LocalTime? =
        at(date, utcHours(date, place.lat, place.lon, 90.833, true), zone)

    fun sunset(date: LocalDate, place: Place, zone: ZoneId): LocalTime? =
        at(date, utcHours(date, place.lat, place.lon, 90.833, false), zone)

    private fun plus(t: LocalTime?, minutes: Double): LocalTime? = t?.plusSeconds((minutes * 60).toLong())

    private fun between(a: LocalTime, b: LocalTime): Double = (b.toSecondOfDay() - a.toSecondOfDay()) / 60.0

    fun day(date: LocalDate, place: Place, zone: ZoneId): DayTimes {
        val rise = sunrise(date, place, zone)
        val set = sunset(date, place, zone)
        val alot = at(date, utcHours(date, place.lat, place.lon, 90.0 + 16.1, true), zone)
        val tzeit = at(date, utcHours(date, place.lat, place.lon, 90.0 + 8.5, false), zone)
        // Seasonal hours: GRA from sunrise to sunset; MGA from 72 minutes before sunrise to 72 after sunset.
        val hourGra = if (rise != null && set != null) between(rise, set) / 12.0 else null
        val mgaStart = plus(rise, -72.0)
        val hourMga = if (rise != null && set != null) (between(rise, set) + 144.0) / 12.0 else null
        return DayTimes(
            alot = alot,
            sunrise = rise,
            shmaMga = hourMga?.let { plus(mgaStart, it * 3) },
            shmaGra = hourGra?.let { plus(rise, it * 3) },
            tfilaGra = hourGra?.let { plus(rise, it * 4) },
            chatzot = hourGra?.let { plus(rise, it * 6) },
            minchaGedola = hourGra?.let { plus(rise, it * 6.5) },
            plag = hourGra?.let { plus(rise, it * 10.75) },
            candles = plus(set, -place.candleMinutes.toDouble()),
            sunset = set,
            tzeit = tzeit,
            tzeitRabbeinuTam = plus(set, 72.0),
        )
    }

    /** After sunset the Hebrew date already belongs to the next day ("אור ל..."). */
    fun hebrewDayOf(now: LocalDateTime, place: Place, zone: ZoneId): LocalDate {
        val set = sunset(now.toLocalDate(), place, zone)
        return if (set != null && now.toLocalTime().isAfter(set)) now.toLocalDate().plusDays(1) else now.toLocalDate()
    }

    fun nowIn(zone: ZoneId): LocalDateTime = ZonedDateTime.now(zone).toLocalDateTime()
}

/** The times of the day that can be shown and alerted. */
enum class Zman(val label: String, val pick: (DayTimes) -> LocalTime?) {
    ALOT("עלות השחר", { it.alot }),
    SUNRISE("הנץ החמה", { it.sunrise }),
    SHMA_MGA("סוף זמן ק\"ש מג\"א", { it.shmaMga }),
    SHMA_GRA("סוף זמן ק\"ש גר\"א", { it.shmaGra }),
    TFILA_GRA("סוף זמן תפילה גר\"א", { it.tfilaGra }),
    CHATZOT("חצות היום", { it.chatzot }),
    MINCHA_GEDOLA("מנחה גדולה", { it.minchaGedola }),
    PLAG("פלג המנחה", { it.plag }),
    CANDLES("הדלקת נרות", { it.candles }),
    SUNSET("שקיעה", { it.sunset }),
    TZEIT("צאת הכוכבים", { it.tzeit }),
}

object ZmanAlerts {
    /** The next alert after [now]: [lead] minutes before one of [chosen]. Candle lighting only before Shabbat or a holiday. */
    fun next(now: LocalDateTime, chosen: Set<Zman>, lead: Int, place: Place, zone: ZoneId, abroad: Boolean): Pair<Zman, LocalDateTime>? {
        if (chosen.isEmpty()) return null
        for (i in 0..8) {
            val day = now.toLocalDate().plusDays(i.toLong())
            val times = Zmanim.day(day, place, zone)
            val holy = Holidays.isHoly(day, abroad)
            val erev = Holidays.isHoly(day.plusDays(1), abroad) && !holy
            val candidates = chosen.mapNotNull { z ->
                if (z == Zman.CANDLES && !erev) return@mapNotNull null
                if (holy) return@mapNotNull null // no alerts on Shabbat or a holiday
                z.pick(times)?.let { t -> z to day.atTime(t).minusMinutes(lead.toLong()) }
            }.filter { it.second.isAfter(now) }.sortedBy { it.second }
            candidates.firstOrNull()?.let { return it }
        }
        return null
    }
}
