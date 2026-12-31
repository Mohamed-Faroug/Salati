package dev.salati

import com.batoulapps.adhan.*
import com.batoulapps.adhan.data.DateComponents
import java.time.LocalDate

val methods =
    listOf(
        CalculationMethod.MUSLIM_WORLD_LEAGUE,
        CalculationMethod.UMM_AL_QURA,
        CalculationMethod.EGYPTIAN,
        CalculationMethod.KARACHI,
        CalculationMethod.NORTH_AMERICA,
    )

fun Config.times(date: LocalDate): List<PrayerSchedule> {
    val l = loc ?: return emptyList()
    val params =
        methods[prefs.method].parameters.apply {
            madhab = if (prefs.hanafi) Madhab.HANAFI else Madhab.SHAFI
        }
    val t =
        PrayerTimes(
            Coordinates(l.lat, l.lon),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params,
        )
    return listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha).mapIndexedNotNull { i, time ->
        time?.let { PrayerSchedule(date.toEpochDay(), Salah.entries[i], it.time) }
    }
}
