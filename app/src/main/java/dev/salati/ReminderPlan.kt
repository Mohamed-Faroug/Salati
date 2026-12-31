package dev.salati

import java.time.LocalDate

data class Event(val key: Int, val time: Long, val kind: Int)

fun events(c: Config, times: List<PrayerSchedule>): List<Event> = buildList {
    for (t in times) {
        val slot = Math.floorMod(t.day, 5L).toInt() * 11
        val i = t.prayer.ordinal
        if (c.prefs.enabled(t.prayer)) {
            add(Event(slot + i, t.time, i))
            if (c.prefs.lead > 0) add(Event(slot + i + 5, t.time - c.prefs.lead * 60000L, i + 5))
        }
    }
    if (c.prefs.daily) {
        for (day in times.map { it.day }.distinct()) {
            val slot = Math.floorMod(day, 5L).toInt() * 11
            val at = LocalDate.ofEpochDay(day).atTime(21, 0).atZone(c.zone())
            add(Event(slot + 10, at.toInstant().toEpochMilli(), 10))
        }
    }
}
